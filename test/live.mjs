import assert from "node:assert/strict";
import test from "node:test";
import WebSocket from "ws";

// Run against an otherwise idle local Worker after building the frontend.
const origin = "http://localhost:8788";

test("the same Worker serves the frontend and reserves /api/cafe for room requests", async () => {
  const home = await fetch(origin);
  assert.equal(home.status, 200);
  const html = await home.text();
  assert.match(html, /<title>Re:nizar/);
  assert.match(html, /src="\.\/js\/main\.js"/);
  for (const [path, type] of [
    ["/js/main.js", /javascript/],
    ["/styles.css", /text\/css/],
    ["/fonts/nunito.woff2", /font\/woff2/],
    ["/audio/rain.mp3", /audio\/mpeg/]
  ]) {
    const asset = await fetch(origin + path, { method: "HEAD" });
    assert.equal(asset.status, 200, path);
    assert.match(asset.headers.get("content-type"), type, path);
  }
  assert.equal((await fetch(`${origin}/api/missing`)).status, 404);
  const api = `${origin}/api/cafe`;
  assert.equal((await fetch(api, { headers: { Origin: origin } })).status, 426);
  const foreign = await fetch(api, { method: "POST", headers: { Origin: "https://example.org" } });
  assert.equal(foreign.status, 403);
});

test("concurrent public overflow and private invites through the Worker", { timeout: 20000 }, async t => {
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
