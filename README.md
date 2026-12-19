# Re:nizar

A solo or multiplayer focus café built with ClojureScript, re-frame, Reagent
and Canvas. One Cloudflare Worker serves the site and connects guests to a
Durable Object for live sessions.
Optional Coffee Circle voice chat uses direct WebRTC. The room and sprites
are drawn locally. The sound mixer uses bundled [CC0 recordings and original
instrumentals](public/audio/credits.txt) with synthesized room tone.

## Run

Use Node.js (with npm) and a JDK on `PATH`. The project was tested with Node 26
and OpenJDK 24. If Java isn't on your path, set it in the current terminal:

```sh
export JAVA_HOME="$HOME/Library/Java/JavaVirtualMachines/openjdk-24.0.2/Contents/Home"
export PATH="$JAVA_HOME/bin:$PATH"
```

```sh
npm ci
npm run build
npm run dev:worker
```

Open [localhost:8788](http://localhost:8788) for the site and multiplayer API.
Run `npm test` for client and Worker tests. The first compile downloads JVM dependencies.
For solo UI development, `npm run dev` serves [localhost:8080](http://localhost:8080).
Stop the watcher before a release build. See [deploy.md](deploy.md) for the live
integration test and Cloudflare deployment.

## Use

- Choose a name and avatar. **Join random public session** finds a public café
  with space or starts the next one. Each fits ten people, including guests walking around.
  **Focus solo** works without a server.
- **Create private session** gives you an invite link. Open the guest count to
  copy it again or leave. Anyone with the link can join until all seats are
  taken; the link expires when the last guest leaves.
- Hover over an avatar to see active focus time across timers since that guest
  joined. Pauses don't count. Leaving the café resets that total.
- **Coffee Circle** lists voice participants. Only people who join can talk or
  listen. Mute your own mic for everyone or another guest just for yourself.
  Leaving the Circle keeps your seat. Direct calls can reveal your public IP
  to other callers and may not work on restrictive networks.
- Tap the café name to choose **Traditional**, **Café de Paris**, **Marrakech**,
  **Kyoto** or **Taipei 101**. This changes only your view.
  Your seat, timer and sound mix stay with you. The last café you entered
  opens automatically on your next visit.
- Walk with WASD, arrow keys, or a tap on the floor. Tap a plus, press E beside a chair,
  or use **Find a seat**. Press E or tap the exit icon to stand.
- On narrow screens, swipe sideways to explore, and tap **Center** to return to your avatar.
- Pick 25, 50, or 90 minutes. Only completed sessions go into history.
- Open **Sounds** (speaker icon) and tap a layer or drag its slider. Switching
  categories keeps your selections playing. Each badge counts selected sounds.
  - **Café:** continuous chatter, fireplace and room tone.
  - **Barista:** coffee brewing, steaming milk, grinding beans and cups on
    saucers. These short sounds play one at a time with quiet gaps. Each has
    its own randomized timing; the sliders only change volume.
  - **Outdoors:** soft rain, forest birds and distant city traffic.
  - **Music:** soft instrumental jazz, lo-fi beats or ambient piano, one track at a time.
- **Mute all** keeps your settings; **Reset** clears the mix. Sound starts muted.
- If playback is interrupted, the café tries to resume your mix when you return
  to the tab. If your browser requires a tap, choose **Resume sound**. After a
  reload, an enabled mix starts on your first interaction. Use **Retry** if an
  individual sound fails to load.
- `localStorage` key `slowbrew.v1` holds your position, preferences, active timer and
  last 50 completed sessions for this origin. Clearing site data resets the café.
