(ns cafe.audio)

;; One shared context. Recordings are decoded only when first selected.
(defonce output (atom nil))

(defn running? []
  (when-let [ctx (:ctx @output)] (= "running" (.-state ctx))))

(defn dispose! []
  (when-let [{:keys [ctx timer playing timeout]} @output]
    (reset! output nil)
    (js/clearTimeout timer)
    (when-let [source (:source playing)]
      (set! (.-onended source) nil))
    (js/clearTimeout timeout)
    (set! (.-onstatechange ctx) nil)
    (when-not (= "closed" (.-state ctx))
      (.catch (.close ctx) (fn [_] nil)))))

(defn noise! [ctx destination frequency level rate]
  (let [length (* 8 (.-sampleRate ctx))
        buffer (.createBuffer ctx 1 length (.-sampleRate ctx))
        samples (.getChannelData buffer 0)
        source (.createBufferSource ctx)
        filter-node (.createBiquadFilter ctx)
        lfo (.createOscillator ctx)
        depth (.createGain ctx)
        volume (.createGain ctx)]
    (dotimes [i length] (aset samples i (dec (* 2 (js/Math.random)))))
    (set! (.-buffer source) buffer)
    (set! (.-loop source) true)
    (set! (.-type filter-node) "bandpass")
    (set! (.. filter-node -frequency -value) frequency)
    (set! (.. filter-node -Q -value) 1.8)
    (set! (.. lfo -frequency -value) rate)
    (set! (.. depth -gain -value) (* 0.38 frequency))
    (set! (.. volume -gain -value) level)
    (-> lfo (.connect depth) (.connect (.-frequency filter-node)))
    (-> source (.connect filter-node) (.connect volume) (.connect destination))
    (.start lfo)
    (.start source)))

(defn room-tone! [ctx channel]
  (doseq [[hz volume rate] [[195 0.67 0.18] [365 0.29 0.37] [730 0.13 0.69] [2200 0.035 0.08]]]
    (noise! ctx channel hz volume rate)))

;; Seconds after the previous clip of this kind ends. First plays have a
;; shorter lead-in so a new selection is audible without waiting a minute.
(def intervals {:brewing [32 64] :steam [45 88] :grinding [65 120] :cups [18 46]})

(defn between [[lo hi]] (+ lo (rand (- hi lo))))

(defn source! [ctx channel buffer loop?]
  (let [source (.createBufferSource ctx)]
    (set! (.-buffer source) buffer)
    (set! (.-loop source) loop?)
    (.connect source channel)
    source))

(declare schedule!)

(defn play-clip! [id]
  (let [{:keys [ctx channels clips]} @output
        source (source! ctx (channels id) (clips id) false)]
    (swap! output assoc :playing {:id id :source source})
    (set! (.-onended source)
          (fn []
            (.disconnect source)
            (let [now (.-currentTime ctx)]
              (swap! output assoc :playing nil :after (+ now (between [5 12])))
              (when (get-in @output [:due id])
                (swap! output assoc-in [:due id] (+ now (between (intervals id)))))
              (schedule!))))
    (.start source)))

;; A single wake-up and a single in-flight source for the whole bar.
;; Keep deadlines on the audio clock, including across suspended tabs.
(defn schedule! []
  (let [{:keys [ctx clips levels playing timer due after]} @output
        now (.-currentTime ctx)
        pending (into {} (for [id (keys clips) :when (pos? (get levels id 0))]
                           [id (or (get due id) (+ now (between [0.6 3.5])))]))]
    (js/clearTimeout timer)
    (swap! output assoc :due pending :timer nil)
    (when (and playing (not (pending (:id playing))))
      ;; A suspended context may defer onended until after the next unmute.
      (let [source (:source playing)]
        (set! (.-onended source) nil)
        (.stop source)
        (.disconnect source)
        (swap! output assoc :playing nil)))
    (when (and (seq pending) (not (:playing @output)))
      (let [id (apply min-key pending (keys pending))
            wait (- (max (or after 0) (pending id)) now)]
        (if (pos? wait)
          (swap! output assoc :timer (js/setTimeout schedule! (max 50 (* 1000 wait))))
          (play-clip! id))))))

(defn recording! [ctx id channel report]
  (report id :loading)
  (-> (js/fetch (str "./audio/" (name id) ".mp3"))
      (.then #(if (.-ok %) (.arrayBuffer %) (js/Promise.reject (.-status %))))
      (.then #(.decodeAudioData ctx %))
      (.then (fn [buffer]
               (when (identical? channel (get-in @output [:channels id]))
                 (if (intervals id)
                   (do (swap! output assoc-in [:clips id] buffer)
                       (schedule!))
                   (.start (source! ctx channel buffer true)))
                 (report id :ready))))
      (.catch (fn [_]
                ;; A fetch from a discarded context must not remove its replacement.
                (when (identical? channel (get-in @output [:channels id]))
                  (.disconnect channel)
                  (swap! output update :channels dissoc id)
                  (report id :failed))))))

(defn channel! [ctx id report]
  (let [channel (.createGain ctx)]
    (set! (.. channel -gain -value) 0)
    (.connect channel (:master @output))
    (swap! output assoc-in [:channels id] channel)
    (if (= id :room)
      (room-tone! ctx channel)
      (recording! ctx id channel report))
    channel))

(defn create-context [] (js/AudioContext.))

(defn open! [report]
  (let [ctx (create-context)
        master (.createGain ctx)]
    (.connect master (.-destination ctx))
    (reset! output {:ctx ctx :master master :channels {}})
    (set! (.-onstatechange ctx)
          (fn []
            (when (and (identical? ctx (:ctx @output)) (:enabled? @output))
              (report :master (if (running?) :ready :blocked)))))))

(defn resume! [ctx report]
  ;; Some browsers leave resume() pending until another user gesture.
  ;; A later attempt or a deliberate mute supersedes this promise.
  (let [attempt (js-obj)
        current? #(identical? attempt (:attempt @output))
        blocked #(when (and (current?) (not (running?))) (report :master :blocked))
        done (fn [_]
               (when (current?)
                 (js/clearTimeout (:timeout @output))
                 (swap! output dissoc :attempt :timeout)
                 (report :master (if (running?) :ready :blocked))))]
    (js/clearTimeout (:timeout @output))
    (swap! output assoc :attempt attempt :timeout (js/setTimeout blocked 1000))
    (.then (.resume ctx) done done)))

(defn mute! [ctx master report]
  ;; Silence immediately, even if a pending resume wins the race with suspend.
  (set! (.. master -gain -value) 0)
  (js/clearTimeout (:timeout @output))
  (swap! output #(-> % (assoc :enabled? false) (dissoc :attempt :timeout)))
  (-> (.suspend ctx)
      (.then (fn []
               ;; Play can be pressed while the context still reports "running".
               (when (and (identical? ctx (:ctx @output)) (:enabled? @output)
                          (= "suspended" (.-state ctx)))
                 (resume! ctx report))))
      (.catch (fn [_] nil))))

(defn play! [enabled? levels report]
  (try
    (when-let [ctx (:ctx @output)]
      (when (= "closed" (.-state ctx)) (dispose!)))
    (when (and enabled? (not @output)) (open! report))
    (when-let [{:keys [ctx master]} @output]
      (swap! output assoc :levels (if enabled? levels {}))
      (if enabled?
        (let [unmuting? (not (:enabled? @output))]
          (swap! output assoc :enabled? true)
          ;; Resume synchronously in the input gesture, before any fetch on iOS.
          (when-not (running?) (resume! ctx report))
          (doseq [[id level] levels]
            (when-let [channel (or (get-in @output [:channels id])
                                   (when (pos? level) (channel! ctx id report)))]
              (let [gain (.-gain channel)
                    now (.-currentTime ctx)]
                (when unmuting?
                  (.cancelScheduledValues gain now)
                  (.setValueAtTime gain 0 now))
                (.setTargetAtTime gain (* 0.005 level) now 0.035))))
          (set! (.. master -gain -value) 1))
        (mute! ctx master report))
      (schedule!))
    (catch :default _
      (dispose!)
      (when enabled? (report :master :blocked)))))

(defn check-progress! [ctx active? restore!]
  ;; WebKit can report "running" with a frozen audio clock after sleep.
  (let [start (.-currentTime ctx)]
    (js/setTimeout
     (fn []
       (when (and (active?) (identical? ctx (:ctx @output))
                  (running?) (= start (.-currentTime ctx)))
         (dispose!)
         (restore!)))
     1200)))

(defn listen! [win doc enabled? restore!]
  (let [probe (atom nil)
        active? #(and (not (.-hidden doc)) (enabled?))
        gesture (fn [_]
                  (when (and (active?) (not (running?))) (restore!)))
        foreground
        (fn [_]
          (js/clearTimeout @probe)
          ;; On a fresh load wait for input before creating a context.
          (when (and (active?) @output)
            (restore!)
            (when-let [ctx (:ctx @output)]
              (reset! probe (check-progress! ctx active? restore!)))))
        listeners [[doc "visibilitychange" foreground] [win "focus" foreground]
                   [win "pageshow" foreground] [win "online" foreground]
                   [win "pointerup" gesture] [win "keydown" gesture]]]
    (doseq [[target event f] listeners] (.addEventListener target event f))
    (fn []
      (js/clearTimeout @probe)
      (doseq [[target event f] listeners] (.removeEventListener target event f)))))
