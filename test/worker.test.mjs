import assert from "node:assert/strict";
import test from "node:test";
import { CafeSessions } from "../worker/index.mjs";

// Only simulate the Cloudflare socket/attachment boundary. All messages go
// through the same admission and dispatch handlers as real connections.
function directory() {
  const clients = [];
  const ctx = {
    getWebSockets: () => clients.filter(ws => ws.readyState === 1),
    storage: { setAlarm: async () => {} }
  };
  let cafe = new CafeSessions(ctx);
  function connect(profile = {}) {
    const ws = {
      readyState: 1,
      inbox: [],
      serializeAttachment(value) { this.saved = structuredClone(value); },
      deserializeAttachment() { return structuredClone(this.saved); },
      send(data) { this.inbox.push(JSON.parse(data)); },
      close() { this.readyState = 3; },
      leave() { cafe.webSocketClose(this); },
      write(data) { cafe.webSocketMessage(this, JSON.stringify(data)); },
      latest(type) { return this.inbox.findLast(message => message.type === type); }
    };
    clients.push(ws);
    cafe.register(ws, { seen: Date.now(), messages: 0, window: Date.now() });
    ws.write({ type: "join", name: "Ada", avatar: "reader", mode: "public", ...profile });
    return ws;
  }
  return {
    connect,
    wake: () => { cafe = new CafeSessions(ctx); },
    expire: () => cafe.alarm()
  };
}

test("seat claims are exclusive, including after hibernation", () => {
  const { connect, wake } = directory();
  const a = connect({ pos: [-3, 0] });
  a.write({ type: "move", pos: [-3, 1] });
  const b = connect({ pos: [-3, 0] });
  wake();
  a.write({ type: "move", pos: [-3, 0] });
  assert.deepEqual(a.latest("blocked").pos, [-3, 1]);
  b.leave();
  a.write({ type: "move", pos: [-3, 0] });
  assert.deepEqual(a.saved.pos, [-3, 0]);
  assert.equal(connect({ name: " " }).latest("error").reason, "profile");
  assert.equal(connect({ avatar: "missing" }).latest("error").reason, "profile");
});

test("focus counts active intervals across timers, capped even if the tab sleeps", t => {
  t.mock.timers.enable({ apis: ["Date"], now: 10000 });
  const { connect, wake } = directory();
  const a = connect({ focus: 9999 });
  const focus = remaining => a.write({ type: "focus", remaining });
  focus(1000);
  t.mock.timers.tick(500);
  focus(0);
  t.mock.timers.tick(5000);
  focus(500);
  wake();
  t.mock.timers.tick(5000);
  focus(2000);
  t.mock.timers.tick(300);
  const [first, second] = connect().latest("roster").members;
  assert.equal(first.focus, 1300);
  assert.equal(first.left, 1700);
  assert.equal(second.focus, 0);
});

test("only current Coffee Circle members can send or receive signaling, within one room", () => {
  const { connect, wake } = directory();
  const [a, b, bystander] = [connect(), connect(), connect()];
  const privateGuest = connect({ mode: "private" });
  const join = { type: "circle", join: true };
  for (const member of [a, b, privateGuest]) member.write(join);
  wake();
  const offer = { type: "signal", from: a.saved.voice, to: b.saved.voice,
                  data: { type: "offer", sdp: "example" } };
  bystander.write(offer);
  a.write({ ...offer, to: bystander.saved.id });
  a.write({ ...offer, to: privateGuest.saved.voice });
  for (const ws of [b, bystander, privateGuest]) assert.equal(ws.latest("signal"), undefined);
  a.write(offer);
  assert.deepEqual(b.latest("signal"), offer);
  assert.equal(bystander.latest("signal"), undefined);
  b.write({ type: "circle", join: false });
  a.write(offer);
  b.write(join);
  assert.notEqual(b.saved.voice, offer.to);
  a.write(offer);
  assert.equal(b.inbox.filter(m => m.type === "signal").length, 1);
});

test("stale sockets free seats and empty invite-only sessions expire", async t => {
  t.mock.timers.enable({ apis: ["Date"], now: 10000 });
  const { connect, expire } = directory();
  const a = connect({ mode: "private" });
  const invite = { mode: "invite", room: a.saved.room };
  const b = connect(invite);
  t.mock.timers.tick(100000);
  b.write({ type: "ping" });
  t.mock.timers.tick(60000);
  await expire();
  assert.equal(b.latest("roster").members.length, 1);
  b.leave();
  assert.equal(connect(invite).latest("error").reason, "expired");
});
