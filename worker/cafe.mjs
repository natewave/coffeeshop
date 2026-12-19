import plan from "../src/cafe/floorplan.json" with { type: "json" };

const seats = plan.chairs.map(chair => chair.pos);
const same = (a, b) => a[0] === b[0] && a[1] === b[1];
const seated = pos => seats.some(seat => same(seat, pos));
const free = (room, pos) => ![...room.values()].some(guest => same(guest.pos, pos));
const send = (ws, data) => {
  if (ws.readyState === 1) ws.send(JSON.stringify(data));
};

function legalStep(from, pos) {
  if (!Array.isArray(pos) || pos.length !== 2 || !pos.every(Number.isInteger)) return false;
  const [x, y] = pos;
  return Math.abs(x - from[0]) + Math.abs(y - from[1]) === 1 &&
    x >= -13 && x <= 13 && y >= 0 && y <= 6 &&
    !plan.blocked.some(([l, r, t, b]) => l <= x && x <= r && t <= y && y <= b);
}

function elapsed(guest, now) {
  return guest.total + Math.max(0, Math.min(guest.until, now) - guest.started);
}

function broadcast(room, now) {
  const members = [...room.values()].map(guest => ({
    id: guest.id, name: guest.name, avatar: guest.avatar, pos: guest.pos,
    voice: guest.voice, focus: elapsed(guest, now), left: Math.max(0, guest.until - now)
  }));
  for (const ws of room.keys()) send(ws, { type: "roster", members });
}

// Both endpoints must still be in this room and in the same *call attempts*.
// A delayed ICE candidate or offer cannot reopen a connection after leaving.
function signal(room, guest, { from, to, data }) {
  if (!guest.voice || guest.voice !== from || !to || from === to) return;
  if (!["offer", "answer", "candidate"].includes(data?.type)) return;
  for (const [ws, other] of room) {
    if (other.voice === to) send(ws, { type: "signal", from, to, data });
  }
}

// One directory per Pages origin. All admissions and seat claims are synchronous
// in this object. Live WebSockets are the source of truth, including after sleep.
export class Cafe {
  constructor(ctx) {
    this.ctx = ctx;
    this.rooms = new Map();
    this.clients = new Map();
    for (const ws of ctx.getWebSockets()) {
      const guest = ws.deserializeAttachment();
      if (guest) this.register(ws, guest);
    }
  }

  register(ws, guest) {
    this.clients.set(ws, guest);
    if (guest.room) {
      if (!this.rooms.has(guest.room)) {
        this.rooms.set(guest.room, { private: guest.private, members: new Map() });
      }
      this.rooms.get(guest.room).members.set(ws, guest);
    }
  }

  availability(id) {
    const room = this.rooms.get(id);
    if (!room) return "expired";
    return room.members.size >= seats.length ? "full" : "open";
  }

  async fetch(request) {
    if (request.method === "POST") {
      return Response.json({ status: this.availability(request.headers.get("X-Cafe-Invite")) });
    }
    const [client, server] = Object.values(new WebSocketPair());
    this.ctx.acceptWebSocket(server);
    const guest = { seen: Date.now(), messages: 0, window: Date.now() };
    this.register(server, guest);
    server.serializeAttachment(guest);
    if (this.clients.size === 1) await this.ctx.storage.setAlarm(Date.now() + 60_000);
    return new Response(null, { status: 101, webSocket: client });
  }

  join(ws, guest, msg, now) {
    const name = typeof msg.name === "string" && msg.name.trim();
    if (!name || name.length > 16 || /[\p{Cc}\p{Cf}]/u.test(name) ||
        !plan.avatars.includes(msg.avatar) || !["public", "private", "invite"].includes(msg.mode)) {
      return this.reject(ws, "profile");
    }

    let id;
    if (msg.mode === "invite") {
      const status = this.availability(msg.room);
      if (status !== "open") return this.reject(ws, status);
      id = msg.room;
    } else if (msg.mode === "public") {
      for (const [key, room] of this.rooms) {
        if (room.members.size < seats.length && !room.private) {
          id = key;
          break;
        }
      }
    }
    const room = this.rooms.get(id);
    const members = room?.members ?? new Map();
    const preferred = seats.find(p => Array.isArray(msg.pos) && same(p, msg.pos));
    const pos = preferred && free(members, preferred) ? preferred : seats.find(p => free(members, p));
    Object.assign(guest, {
      id: crypto.randomUUID(), room: id ?? crypto.randomUUID(),
      private: room?.private ?? (msg.mode === "private"),
      name, avatar: msg.avatar, pos, total: 0, started: now, until: 0, voice: null
    });
    this.register(ws, guest);
    send(ws, { type: "joined", id: guest.id, room: guest.room, private: guest.private, pos });
    broadcast(this.rooms.get(guest.room).members, now);
  }

  webSocketMessage(ws, text) {
    const guest = this.clients.get(ws);
    if (!guest) return;
    const now = Date.now();
    if (now - guest.window >= 1000) Object.assign(guest, { window: now, messages: 0 });
    if (typeof text !== "string" || text.length > 16384 || ++guest.messages > 120) {
      return this.reject(ws, "limit");
    }
    let msg;
    try { msg = JSON.parse(text); } catch { return this.reject(ws, "invalid"); }
    if (!msg?.type) return this.reject(ws, "invalid");
    guest.seen = now;
    const room = this.rooms.get(guest.room)?.members;
    if (!room) {
      if (msg.type !== "join") return this.reject(ws, "invalid");
      this.join(ws, guest, msg, now);
    } else if (msg.type === "ping") {
      send(ws, { type: "pong" });
    } else if (msg.type === "move") {
      if (!legalStep(guest.pos, msg.pos) || (seated(msg.pos) && !free(room, msg.pos))) {
        send(ws, { type: "blocked", pos: guest.pos });
      } else {
        guest.pos = msg.pos;
        if (guest.until) {
          guest.total = elapsed(guest, now);
          guest.until = 0;
          broadcast(room, now);
        } else {
          for (const other of room.keys()) {
            if (other !== ws) send(other, { type: "moved", id: guest.id, pos: guest.pos });
          }
        }
      }
    } else if (msg.type === "focus" && seated(guest.pos) &&
               Number.isInteger(msg.remaining) && msg.remaining >= 0 && msg.remaining <= 90 * 60000) {
      guest.total = elapsed(guest, now);
      guest.started = now;
      guest.until = msg.remaining ? now + msg.remaining : 0;
      broadcast(room, now);
    } else if (msg.type === "circle" && typeof msg.join === "boolean") {
      guest.voice = msg.join ? (guest.voice ?? crypto.randomUUID()) : null;
      broadcast(room, now);
    } else if (msg.type === "signal") {
      signal(room, guest, msg);
    }
    if (this.clients.has(ws)) ws.serializeAttachment(guest);
  }

  reject(ws, reason) {
    send(ws, { type: "error", reason });
    this.remove(ws);
    ws.serializeAttachment(null);
    ws.close(4000, reason);
  }

  remove(ws) {
    const guest = this.clients.get(ws);
    this.clients.delete(ws);
    const room = this.rooms.get(guest?.room)?.members;
    if (!room) return;
    room.delete(ws);
    if (room.size) broadcast(room, Date.now());
    else this.rooms.delete(guest.room);
  }

  webSocketClose(ws) {
    this.remove(ws);
    ws.close(1000);
  }
  webSocketError(ws) { this.remove(ws); }

  async alarm() {
    const now = Date.now();
    for (const [ws, guest] of this.clients) {
      if (now - guest.seen > (guest.room ? 150_000 : 30_000)) this.reject(ws, "timeout");
    }
    if (this.clients.size) await this.ctx.storage.setAlarm(now + 60_000);
  }
}

export default { fetch: () => new Response("Use the Pages binding", { status: 404 }) };
