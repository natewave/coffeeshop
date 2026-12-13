(ns cafe.audio)

;; One shared context. Recordings are decoded only when first selected.
(defonce output (atom nil))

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

(defn clink! [ctx destination]
  (let [pitch (+ 650 (rand 480))]
    (doseq [offset [0 0.16] harmonic [1 2.7]]
      (let [tone (.createOscillator ctx)
            gain (.createGain ctx)
            t (+ (.-currentTime ctx) offset)]
        (set! (.. tone -frequency -value) (* pitch harmonic))
        (.setValueAtTime (.-gain gain) (/ 0.025 harmonic) t)
        (.exponentialRampToValueAtTime (.-gain gain) 0.0001 (+ t 0.35))
        (-> tone (.connect gain) (.connect destination))
        (.start tone t)
        (.stop tone (+ t 0.36))))))

(defn room-tone! [ctx channel]
  (doseq [[hz volume rate] [[195 0.67 0.18] [365 0.29 0.37] [730 0.13 0.69] [2200 0.035 0.08]]]
    (noise! ctx channel hz volume rate))
  (js/setInterval #(when (and (= "running" (.-state ctx))
                              (> (.. channel -gain -value) 0.001) (< (rand) 0.52))
                     (clink! ctx channel)) 7400))

(defn recording! [ctx id channel report]
  (report id :loading)
  (-> (js/fetch (str "./audio/" (name id) ".mp3"))
      (.then #(if (.-ok %) (.arrayBuffer %) (js/Promise.reject (.-status %))))
      (.then #(.decodeAudioData ctx %))
      (.then (fn [buffer]
               (let [source (.createBufferSource ctx)]
                 (set! (.-buffer source) buffer)
                 (set! (.-loop source) true)
                 (.connect source channel)
                 (.start source)
                 (report id :ready))))
      (.catch (fn [_]
                (.disconnect channel)
                (swap! output update :channels dissoc id)
                (report id :failed)))))

(defn channel! [ctx id report]
  (let [channel (.createGain ctx)]
    (set! (.. channel -gain -value) 0)
    (.connect channel (.-destination ctx))
    (swap! output assoc-in [:channels id] channel)
    (if (= id :room)
      (room-tone! ctx channel)
      (recording! ctx id channel report))
    channel))

(defn play! [enabled? levels report]
  (try
    (when (and enabled? (not @output))
      (reset! output {:ctx (js/AudioContext.) :channels {}}))
    (when-let [ctx (:ctx @output)]
      (if enabled?
        (do
          ;; Resume synchronously in the input gesture, before any fetch on iOS.
          (when-not (= "running" (.-state ctx))
            (.catch (.resume ctx) #(report :master :failed)))
          (doseq [[id level] levels]
            (when-let [channel (or (get-in @output [:channels id])
                                   (when (pos? level) (channel! ctx id report)))]
              (.setTargetAtTime (.-gain channel) (* 0.005 level) (.-currentTime ctx) 0.035))))
        (.catch (.suspend ctx) #(report :master :failed))))
    (catch :default _ (report :master :failed))))
