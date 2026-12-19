(ns cafe.multiplayer-test
  (:require [cljs.test :refer [deftest is testing use-fixtures]]
            [cafe.multiplayer :as multi]
            [cafe.people :as people]
            [cafe.render :as render]
            [cafe.room :as room]
            [cafe.voice :as voice]))

(use-fixtures :each {:after voice/stop!})

(def alice {:id "a" :name "Alice" :avatar "reader" :pos [-7 1]})
(def bob {:id "b" :name "Bob" :avatar "writer" :pos [-3 0]})

(deftest shared-room
  (let [before {:pos room/start :avatar :reader :deadline 5000 :invite "link"}
        joined (multi/joined before (assoc alice :room "link" :private true) "invite")
        db (assoc joined :members [alice bob])]
    (is (= (set room/avatars) (set (keys people/costumes))))
    (is (= ["Bob" "You"] (mapv :name (room/players db))))
    (is (= #{[-3 0]} (room/occupied db)))
    (is (nil? (:invite db)))
    (is (= [{:type "focus" :remaining 4000}] (multi/updates before db 1000)))
    (is (empty? (multi/updates db (assoc db :now 2200) 2200)))
    (is (= [{:type "focus" :remaining 0} {:type "move" :pos [-7 2]}]
           (multi/updates db (-> db (dissoc :deadline) (assoc :pos [-7 2])) 3000)))
    (testing "leaving clears membership and mic state but keeps the personal timer"
      (let [solo (multi/disconnected (assoc db :voice-state :live :muted #{:mic}))]
        (is (= 5000 (:deadline solo)))
        (is (not-any? #(contains? solo %) [:members :self :muted :voice-state :room-id]))
        (is (empty? (multi/updates db solo 3500)))))))

(deftest accumulated-focus
  (let [member {:focus 60000 :left 10000}]
    (is (= 65000 (room/focused member 1000 6000)))
    (is (= 70000 (room/focused member 1000 20000)))
    (is (= 60000 (room/focused (assoc member :left 0) 1000 20000)))))

(deftest avatar-nameplates
  (let [db {:self "a" :pos (:pos alice) :received 1000
            :members [(assoc alice :focus 2000 :left 0)
                      (assoc bob :focus 60000 :left 10000)]}
        players (render/placed-players db [180 136])
        camera {:left 80 :w 200 :h 250}
        labels (fn [view point] (render/nameplates db players view {:point point} 6000))
        [guest me] (labels camera [232 115])]
    (testing "the label follows the animated sprite, not the destination tile"
      (is (= ["You" true 50 60] ((juxt :name :me? :x :bottom) me))))
    (testing "only the hovered avatar shows a live focus total"
      (is (= ["Bob" "Focused 1m 5s"] ((juxt :name :focus) guest)))
      (is (nil? (:focus me)))
      (is (= "Focused 0m 2s" (:focus (last (labels camera [180 125]))))))
    (testing "panning past a guest removes their label"
      (is (= ["Bob"] (mapv :name (labels (assoc camera :left 200) nil)))))))

(deftest opt-in-only
  (let [other (assoc bob :voice "call-b")]
    (with-redefs [voice/create-peer! (fn [& _] (is false "Must not connect a bystander"))]
      (voice/sync! nil [other] #{})
      (voice/receive! {:from "call-b" :to "call-a" :data {:type "offer"}})
      (is (nil? @voice/call))
      (reset! voice/call {:stream #js {:getTracks (fn [] #js [])} :peers {}})
      (voice/sync! nil [other] #{})
      (is (empty? (:peers @voice/call))))))

(deftest local-playback-and-mic-are-independent
  (let [stopped (atom false)
        closed (atom 0)
        track #js {:enabled true :stop #(reset! stopped true)}
        tracks (fn [] #js [track])
        peer (fn [id] {:id id :pc #js {:close #(swap! closed inc)}
                       :audio #js {:muted false :srcObject #js {} :pause (fn [])}})
        b (peer "b")
        c (peer "c")]
    (reset! voice/call {:stream #js {:getTracks tracks :getAudioTracks tracks}
                        :peers {"call-b" b "call-c" c}})
    (voice/mute! "b" true)
    (is (.-muted (:audio b)))
    (is (not (.-muted (:audio c))))
    (is (.-enabled track))
    (voice/mute! :mic true)
    (is (not (.-enabled track)))
    (voice/mute! "b" false)
    (is (not (.-muted (:audio b))))
    (is (not (.-enabled track)))
    (voice/sync! "call-a" [(assoc bob :voice "call-b")] #{})
    (is (= 1 @closed))
    (is (nil? (.-srcObject (:audio c))))
    (voice/stop!)
    (is @stopped)
    (is (= 2 @closed))
    (is (nil? (.-srcObject (:audio b))))))
