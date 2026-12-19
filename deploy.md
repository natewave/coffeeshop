# Deploy Re:nizar to Cloudflare Workers

The `coffeeshop` Worker serves the frontend from `public/` and handles
`/api/cafe` on the same hostname. The root `wrangler.toml` defines both the
static assets and the `CAFE` binding to the SQLite-backed `CafeSessions` Durable
Object. One deployment updates both. No Pages project or second Worker is needed.

## GitHub-connected deployment

In **Workers & Pages → coffeeshop → Settings → Build**, use a **Worker**
connected to GitHub with these settings:

- Repository: `natewave/coffeeshop`
- Worker name: `coffeeshop`
- Production branch: `multiplayer`
- Root directory: `/` (repository root)
- Production builds: enabled
- Non-production branch builds: disabled
- Build variable: `NODE_VERSION` = `24.22.1`

**Build command** (one line; the Linux build image needs Java for shadow-cljs):

```sh
curl -fsSL https://corretto.aws/downloads/latest/amazon-corretto-21-x64-linux-jdk.tar.gz -o /tmp/jdk.tar.gz && mkdir -p /tmp/jdk && tar -xzf /tmp/jdk.tar.gz -C /tmp/jdk --strip-components=1 && export JAVA_HOME=/tmp/jdk && export PATH="$JAVA_HOME/bin:$PATH" && npm run build
```

**Deploy command**:

```sh
npx wrangler deploy
```

Cloudflare installs npm dependencies automatically. Leave the non-production
deploy command unused. Do not set the production deploy command to
`wrangler preview` or `wrangler pages deploy`.

Push to `multiplayer` or retry the latest build. After the **deploy** step
succeeds, open [coffeeshop.nisehl.workers.dev](https://coffeeshop.nisehl.workers.dev/).
The `workers.dev` route is enabled in `wrangler.toml`; preview URLs are off.
Check **Settings → Domains & Routes** for the actual URL if using another account.

### Switching from the two-project setup

The first deployment creates `coffeeshop_CafeSessions` without modifying
the old `coffeeshop_Cafe` namespace. No manual namespace deletion is needed.

Disable the Git build trigger for `coffeeshop-rooms`. Its old `deploy:rooms`
script is no longer used. Leave the old deployment in place until the new site
passes the smoke test below. Then retire the old Worker and any unused Pages
project. Existing rooms and invite links do not transfer between Workers or
hostnames. Have guests rejoin on the new URL and share fresh links.

## Staying on Workers Free

Keep the account on **Workers Free**. Matching static files are served directly
without a Worker invocation. Requests to `/api/cafe`, unmatched paths and
Durable Object activity are subject to [Workers](https://developers.cloudflare.com/workers/platform/pricing/)
and [Durable Objects](https://developers.cloudflare.com/durable-objects/platform/pricing/)
limits. [Workers Builds](https://developers.cloudflare.com/workers/ci-cd/builds/limits-and-pricing/)
also has a build allowance. Check usage in the dashboard. Free limits can stop
builds or multiplayer until the quota resets; the repository cannot enforce
an account's billing plan.

Coffee Circle uses direct WebRTC and Cloudflare’s public STUN service.
The Worker exchanges signaling messages, not audio. No SFU, TURN relay
or media subscription is configured.

## Build and test locally

Use Node.js 24 or 26, npm and a JDK (tested with OpenJDK 24). Run commands from
the repository root. Stop `npm run dev` before a release build.

```sh
npm ci
npm test
npm run build
npx wrangler deploy --dry-run
npm run dev:worker
```

Open **http://localhost:8788**. The shadow-cljs server on port 8080 alone
does not run the Worker. No Cloudflare login is required for local testing.
With the Worker running and no local guests, run `npm run test:live` in a
second terminal to check assets, routing, concurrent matchmaking, full
invites and seat release.

## Optional manual deployment

If not using Workers Builds, run the local build and tests above, then:

```sh
npx wrangler login
npx wrangler whoami
npm run deploy
```

Alternatively, GitHub Actions runs tests, builds and a Wrangler dry run on
pushes. It only deploys when manually triggered on `multiplayer`. For that
option, set the repository secrets `CLOUDFLARE_ACCOUNT_ID` and
`CLOUDFLARE_API_TOKEN` (account-scoped **Workers Scripts: Edit**). Once the
workflow is on the default branch, select **Actions → Check café and deploy
to Cloudflare → Run workflow** and choose `multiplayer`.

Updates can disconnect live WebSockets. Guests can rejoin, but room membership
and focus totals reset on disconnect. Personal timers and history remain in
the browser on the same origin.

## Smoke test

- Create a private session, copy the link and open it in two other browser
  profiles. Verify the three labels and hover totals. Start, pause and restart
  a focus timer; the room total should exclude the pause.
- With headphones, join Coffee Circle in two profiles. Only those two should
  request microphone access and hear each other. The third profile must
  hear no voice chat. Check both mute buttons,
  then leave the Circle and confirm that the mic stops and the seat remains.
- If voice fails, check HTTPS and microphone permission first. Each caller
  uploads one stream per other caller (at most nine). Direct peers can see
  each other’s public IPs. Restrictive NATs, VPNs and firewalls may prevent a
  connection because there is no paid relay fallback.
- If joining fails, check the `coffeeshop` deployment for `CAFE` bound to
  `CafeSessions` in the same Worker. A successful `/api/cafe` WebSocket returns 101.
