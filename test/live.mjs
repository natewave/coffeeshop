import assert from "node:assert/strict";
import test from "node:test";
import WebSocket from "ws";

// Run against an otherwise idle local Pages + Durable Object dev pair.
const origin = "http://localhost:8788";

test("concurrent public overflow and private invites through Pages", { timeout: 20000 }, async t => {
  const clients = new Set();
  t.after(() => { for (const ws of clients) ws.terminate(); });
  const join = (mode, room) => new Promise((resolve, reject) => {
    const ws = new WebSocket("ws://localhost:8788/api/cafe", { origin });
    clients.add(ws);
    ws.once("error", reject);
    ws.once("open", () => ws.send(JSON.stringify({
      type: "join", mode, room, name: "Visitor", avatar: "writer"
    })));
    ws.once("message", text => resolve({ ws, ...JSON.parse(text) }));
  });
  async function status(id) {
    const response = await fetch(`${origin}/api/cafe`, {
      method: "POST", headers: { Origin: origin, "X-Cafe-Invite": id }
    });
    assert.equal(response.status, 200);
    return (await response.json()).status;
  }

  const host = await join("private");
  assert.equal(host.private, true);
  assert.equal(await status(host.room), "open");
  const guests = await Promise.all(Array.from({ length: 21 }, () => join("public")));
  const rooms = Object.groupBy(guests, g => g.room);
  assert.deepEqual(Object.values(rooms).map(r => r.length).sort((a, b) => a - b), [1, 10, 10]);
  assert.ok(!rooms[host.room]);
  for (const group of Object.values(rooms)) {
    assert.equal(new Set(group.map(g => g.pos.join())).size, group.length);
  }
  const invitations = await Promise.all(Array.from({ length: 10 }, () => join("invite", host.room)));
  assert.equal(invitations.filter(g => g.room === host.room && g.private).length, 9);
  assert.equal(invitations.filter(g => g.reason === "full").length, 1);
  assert.equal(await status(host.room), "full");
  const leaving = invitations.find(g => g.id);
  const vacancy = new Promise(resolve => {
    host.ws.on("message", text => {
      const { members } = JSON.parse(text);
      if (members?.length === 9 && members.every(m => m.id !== leaving.id)) resolve();
    });
  });
  leaving.ws.close();
  await vacancy;
  assert.equal(await status(host.room), "open");
  assert.deepEqual((await join("invite", host.room)).pos, leaving.pos);
});
