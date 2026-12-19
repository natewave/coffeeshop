(ns cafe.voice)

;; Audio is separate from the ambience mixer. A peer exists only while both
;; participants have an active, server-issued Coffee Circle membership.
(defonce call (atom nil))

(defn stop-stream! [stream]
  (when stream
    (doseq [track (.getTracks stream)] (.stop track))))

(defn close-peer! [{:keys [pc audio]}]
  (set! (.-ontrack pc) nil)
  (set! (.-onicecandidate pc) nil)
  (set! (.-onconnectionstatechange pc) nil)
  (.close pc)
  (.pause audio)
  (set! (.-srcObject audio) nil))

(defn stop! []
  (let [{:keys [stream peers]} @call]
    (reset! call nil)
    (stop-stream! stream)
    (run! close-peer! (vals peers))))

(defn start! [send! notify!]
  (let [attempt (random-uuid)
        current? #(= attempt (:attempt @call))
        fail! (fn [message]
                (when (current?)
                  (stop!)
                  (send! {:type "circle" :join false})
                  (notify! :error message)))]
    (reset! call {:attempt attempt :send! send! :notify! notify! :peers {}})
    (if-not (and (exists? js/RTCPeerConnection) (some? (.-mediaDevices js/navigator)))
      (fail! "Voice requires a WebRTC browser on HTTPS or localhost.")
      (-> (.getUserMedia js/navigator.mediaDevices #js {:audio true :video false})
          (.then (fn [stream]
                   (if-not (current?)
                     (stop-stream! stream)
                     (do
                       (swap! call assoc :stream stream)
                       (doseq [track (.getAudioTracks stream)]
                         (set! (.-onended track) #(fail! "Your microphone disconnected.")))
                       (send! {:type "circle" :join true})))))
          (.catch #(fail! "Couldn’t access your microphone. Check permission and try again."))))))

(defn mute! [id muted?]
  (if (= id :mic)
    (when-let [stream (:stream @call)]
      (doseq [track (.getAudioTracks stream)] (set! (.-enabled track) (not muted?))))
    (doseq [peer (vals (:peers @call)) :when (= id (:id peer))]
      (set! (.-muted (:audio peer)) muted?))))

(defn play! [{:keys [audio active?]}]
  (when (and (active?) (.-srcObject audio))
    (-> (.play audio)
        (.catch #(when (active?) ((:notify! @call) :blocked nil))))))

(defn resume! [] (run! play! (vals (:peers @call))))

(defn failure! [{:keys [active?]}]
  (when (active?)
    ((:notify! @call) :warning "A direct connection failed. Try another network or rejoin the Circle.")))

(defn describe! [{:keys [pc active? signal!] :as peer} offer?]
  (-> (if offer? (.createOffer pc) (.createAnswer pc))
      (.then #(when (active?) (.setLocalDescription pc %)))
      (.then #(when (active?)
                (let [local (.-localDescription pc)]
                  (signal! {:type (.-type local) :sdp (.-sdp local)}))))
      (.catch #(failure! peer))))

(defn create-peer! [mine {:keys [id voice]} muted?]
  (let [{:keys [stream send!]} @call
        pc (js/RTCPeerConnection. #js {:iceServers #js [#js {:urls "stun:stun.cloudflare.com:3478"}]})
        audio (js/Audio.)
        active? #(identical? pc (get-in @call [:peers voice :pc]))
        signal! #(when (active?) (send! {:type "signal" :from mine :to voice :data %}))
        peer {:id id :pc pc :audio audio :active? active? :signal! signal! :pending (atom [])}]
    (swap! call assoc-in [:peers voice] peer)
    (set! (.-muted audio) muted?)
    (set! (.-ontrack pc)
          (fn [event]
            (when (and (active?) (= "audio" (.. event -track -kind)))
              (set! (.-srcObject audio) (js/MediaStream. #js [(.-track event)]))
              (play! peer))))
    (set! (.-onicecandidate pc)
          (fn [event]
            (when-let [candidate (.-candidate event)]
              (signal! {:type "candidate" :candidate (.toJSON candidate)}))))
    (set! (.-onconnectionstatechange pc)
          #(when (= "failed" (.-connectionState pc)) (failure! peer)))
    (doseq [track (.getAudioTracks stream)] (.addTrack pc track stream))
    ;; Exactly one side offers, even if both users joined at the same time.
    (when (neg? (compare mine voice)) (describe! peer true))))

(defn sync! [mine others muted]
  (when (:stream @call)
    (let [wanted (when mine (set (map :voice others)))]
      (doseq [[token peer] (:peers @call) :when (not (contains? wanted token))]
        (swap! call update :peers dissoc token)
        (close-peer! peer))
      (swap! call assoc :mine mine)
      (when mine
        (doseq [{:keys [voice id] :as other} others
                :when (not (get-in @call [:peers voice]))]
          (create-peer! mine other (contains? muted id)))))))

(defn add-candidate! [{:keys [pc] :as peer} candidate]
  (-> (.addIceCandidate pc (clj->js candidate))
      (.catch #(failure! peer))))

(defn receive! [{:keys [from to data]}]
  (when (and to (= to (:mine @call)))
    (when-let [{:keys [pc active? pending] :as peer} (get-in @call [:peers from])]
      (let [{:keys [type candidate sdp]} data]
        (cond
          (= type "candidate")
          (if (.-remoteDescription pc)
            (add-candidate! peer candidate)
            (when (< (count @pending) 64) (swap! pending conj candidate)))

          (and (string? sdp)
               (= type (if (neg? (compare from to)) "offer" "answer")))
          (-> (.setRemoteDescription pc #js {:type type :sdp sdp})
              (.then #(when (active?)
                        (doseq [item @pending] (add-candidate! peer item))
                        (reset! pending [])
                        (when (= "offer" type) (describe! peer false))))
              (.catch #(failure! peer))))))))
