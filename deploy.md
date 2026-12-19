# Deploy Re:nizar to Cloudflare Pages

Use one Cloudflare account with **Pages and Workers Free**. The site and
`/api/cafe` run on the same `pages.dev` origin. A Pages Function forwards
WebSocket upgrades and invite checks to a SQLite-backed Durable Object.
[Pages can bind to a Durable Object but cannot define one](https://developers.cloudflare.com/pages/functions/bindings/#durable-objects),
so deploy the room Worker first. It has no public `workers.dev` endpoint.

Coffee Circle uses direct browser WebRTC and Cloudflare’s public STUN service.
There is **no SFU, TURN relay, media subscription or application secret**.
Static files are free; [Pages Functions](https://developers.cloudflare.com/pages/functions/pricing/)
and [Durable Objects](https://developers.cloudflare.com/durable-objects/platform/pricing/)
have daily limits. On Workers Free, exceeding a limit can interrupt multiplayer
until the quota resets. Use the Cloudflare dashboard to monitor usage.

## Build and test locally

Use Node.js 24 or 26, npm and a JDK (tested with OpenJDK 24). Run commands from
the repository root. Stop `npm run dev` before a release build.

```sh
npm ci
npm test
npm run build
```

For local multiplayer, start `npm run dev:rooms` in one terminal. Once ready,
run `npm run dev:pages` in a second. Look for `CAFE` with status `connected`.
Open **http://localhost:8788**. The shadow-cljs server on port 8080 alone
does not run Pages Functions. No Cloudflare login is required for local testing.

With both servers running and no other local guests, `npm run test:live` checks
concurrent matchmaking, full invites and seat release against the actual binding.

## First deployment

1. Pick an available Pages project name. Set `PROJECT` below to that name and
   match `name` in the root `wrangler.toml`. If renaming `coffeeshop-rooms`,
   change both `name` in `worker/wrangler.toml` and `script_name` in the root
   config. Keep the `CAFE` binding and the `new_sqlite_classes` migration.
2. Sign in and verify the target account. If you belong to several, set
   `CLOUDFLARE_ACCOUNT_ID` to the intended account ID.

```sh
export PROJECT="your-unique-cafe-name"
npx wrangler login
npx wrangler whoami
npm run deploy:rooms
```

3. Create a Direct Upload Pages project once. Here `multiplayer` is the
   production branch. For an existing project skip creation and use its
   production branch name in the deploy command.

```sh
npx wrangler pages project create "$PROJECT" --production-branch multiplayer
npm run deploy:pages -- --project-name "$PROJECT" --branch multiplayer
```

4. Open the HTTPS URL printed by Wrangler. Use the same origin for everyone.
   Each preview, alias and production hostname has a separate room directory.
   Uploading just `public/` via drag-and-drop or GitHub Pages omits the Function.

For later releases, repeat the build, tests and both deploy commands. A Worker
update can disconnect live WebSockets; deploy during a quiet period. Guests
can rejoin, but session membership and focus totals are not saved across
disconnects. Their personal timers and history remain in the browser.

## Optional GitHub Actions deployment

After creating the Pages project, add repository secrets `CLOUDFLARE_ACCOUNT_ID`
and `CLOUDFLARE_API_TOKEN` (account-scoped **Workers Scripts: Edit** and
**Cloudflare Pages: Edit**) and a repository variable `CLOUDFLARE_PAGES_PROJECT`
matching `PROJECT`. Never commit tokens. Once the workflow is on the default
branch, select **Actions → Check café and deploy to Cloudflare → Run workflow**
and choose the production branch. Pushes only test and build. A manual run
also updates the shared Worker, even when the Pages branch is a preview.

## Smoke test

- Create a private session, copy the link and open it in two other browser
  profiles. Verify the three labels and hover totals. Start, pause and restart
  a focus timer; the room total should exclude the pause.
- With headphones, join Coffee Circle in two profiles. Only those two should
  request microphone access and hear each other. Check both mute buttons,
  then leave the Circle and confirm that the mic stops and the seat remains.
- If voice fails, check HTTPS and microphone permission first. Each caller
  uploads one stream per other caller (at most nine). Direct peers can see
  each other’s public IPs. Restrictive NATs, VPNs and firewalls may prevent a
  connection because there is no paid relay fallback.
- If joining fails, check **Workers & Pages → your Pages project → Settings →
  Bindings** for `CAFE` pointing at `Cafe` in `coffeeshop-rooms`. Redeploy
  Pages after changing bindings. A successful `/api/cafe` WebSocket returns 101.
