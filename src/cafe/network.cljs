(ns cafe.network
  (:require [re-frame.core :as rf]
            [cafe.voice :as voice]))

(defonce connection (atom nil))

(defn invite []
  (.get (js/URLSearchParams. (subs (.-hash js/location) 1)) "room"))

(defn link [id]
  (str (.-origin js/location) (.-pathname js/location) "#room=" id))

(defn clear-invite! []
  (when (invite)
    (.replaceState js/history nil "" (str (.-pathname js/location) (.-search js/location)))))

(defn check-invite! [id]
  (if (re-matches #"[a-f0-9-]{36}" id)
    (-> (js/fetch "/api/cafe" #js {:method "POST" :headers #js {"X-Cafe-Invite" id}})
        (.then #(.json %))
        (.then #(rf/dispatch [:availability id (aget % "status")]))
        ;; A failed preview never bypasses the atomic check on actual join.
        (.catch #(rf/dispatch [:availability id "open"])))
    (rf/dispatch [:availability id "expired"])))

(defn send! [msg]
  (when-let [ws (:ws @connection)]
    (when (= js/WebSocket.OPEN (.-readyState ws))
      (.send ws (js/JSON.stringify (clj->js msg))))))

(defn disconnect! []
  (voice/stop!)
  (when-let [{:keys [ws heartbeat timeout]} @connection]
    (reset! connection nil)
    (js/clearInterval heartbeat)
    (js/clearTimeout timeout)
    (.close ws)))

(defn lost! [reason]
  (disconnect!)
  (rf/dispatch [:disconnected reason]))

(defn connect! [profile]
  (disconnect!)
  (let [scheme (if (= "https:" (.-protocol js/location)) "wss" "ws")
        ws (js/WebSocket. (str scheme "://" (.-host js/location) "/api/cafe"))
        active? #(identical? ws (:ws @connection))
        last-seen (atom (js/Date.now))
        timeout (js/setTimeout #(when (active?) (lost! "timeout")) 15000)
        heartbeat (js/setInterval
                   #(when (active?)
                      (if (> (- (js/Date.now) @last-seen) 120000)
                        (lost! "timeout")
                        (send! {:type "ping"}))) 30000)]
    (reset! connection {:ws ws :heartbeat heartbeat :timeout timeout})
    (set! (.-onopen ws) #(when (active?) (send! (assoc profile :type "join"))))
    (set! (.-onclose ws) #(when (active?) (lost! "offline")))
    (set! (.-onmessage ws)
          (fn [event]
            (when (active?)
              (reset! last-seen (js/Date.now))
              (let [{:keys [type reason] :as msg}
                    (js->clj (js/JSON.parse (.-data event)) :keywordize-keys true)]
                (case type
                  "pong" nil
                  "error" (lost! reason)
                  "signal" (voice/receive! msg)
                  "joined" (do (js/clearTimeout timeout)
                               (clear-invite!)
                               (rf/dispatch-sync [:joined msg (:mode profile)]))
                  "roster" (rf/dispatch-sync [:roster (:members msg)])
                  "moved" (rf/dispatch-sync [:moved (:id msg) (:pos msg)])
                  "blocked" (rf/dispatch-sync [:blocked (:pos msg)])
                  nil)))))))
