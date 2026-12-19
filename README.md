# Re:nizar

A single-player focus café built with ClojureScript, re-frame, Reagent and Canvas.
The room and sprites are drawn locally. Audio uses bundled [CC0 recordings and original
instrumentals](public/audio/credits.txt) with synthesized room tone. No accounts, API
server, analytics or remote assets are required.

## Run

Use Node.js (with npm) and a JDK on `PATH`. The project was tested with Node 26
and OpenJDK 24. If Java isn't on your path, set it in the current terminal:

```sh
export JAVA_HOME="$HOME/Library/Java/JavaVirtualMachines/openjdk-24.0.2/Contents/Home"
export PATH="$JAVA_HOME/bin:$PATH"
```

```sh
npm ci
npm run dev
```

Open [localhost:8080](http://localhost:8080). The first compile downloads JVM dependencies.
Run `npm test` for the ClojureScript tests. Run `npm run build` and serve `public/`
at the site root for production. Stop the development watcher before building.

## Use

- Choose **Traditional**, **Café de Paris**, **Marrakech**, **Kyoto** or
  **Taipei 101** on your first visit. Tap the café name at the top left to switch rooms anytime.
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
