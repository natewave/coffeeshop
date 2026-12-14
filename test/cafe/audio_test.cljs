(ns cafe.audio-test
  (:require [cljs.test :refer [deftest is testing]]
            [cafe.audio :as audio]
            [cafe.mix :as mix]))

(deftest barista-clips
  (let [ids (map first (:barista mix/groups))
        clips (zipmap ids ids)
        levels (zipmap ids (repeat 40))
        started (atom [])
        stopped (atom [])
        ctx #js {:currentTime 0
                 :createBufferSource
                 (fn []
                   (let [source #js {:connect identity :disconnect (fn [])}]
                     (set! (.-start source) #(swap! started conj (.-buffer source)))
                     (set! (.-stop source) #(swap! stopped conj (.-buffer source)))
                     source))}
        state (atom {:ctx ctx :channels clips :clips clips :levels levels})]
    (is (= (set ids) (set (keys audio/intervals))))
    (is (apply distinct? (vals audio/intervals)))
    (doseq [[lo hi] (vals audio/intervals)]
      (is (< 0 lo hi)))
    (with-redefs [audio/output state audio/between first]
      (try
        (testing "simultaneous selections wait; dragging does not restart the wait"
          (audio/schedule!)
          (is (empty? @started))
          (set! (.-currentTime ctx) 0.5)
          (swap! state assoc-in [:levels :cups] 80)
          (audio/schedule!)
          (is (= (zipmap ids (repeat 0.6)) (:due @state))))
        (testing "even overdue clips wait for the actual end and a quiet gap"
          (set! (.-currentTime ctx) 10)
          (audio/schedule!)
          (let [{:keys [id source]} (:playing @state)]
            (is (false? (.-loop source)))
            (set! (.-currentTime ctx) 20)
            (audio/schedule!)
            (is (= [id] @started))
            ((.-onended source))
            (is (= (+ 20 (first (audio/intervals id))) (get-in @state [:due id])))
            (is (= [id] @started))
            (set! (.-currentTime ctx) 25)
            (audio/schedule!)
            (is (= 2 (count (distinct @started))))))
        (testing "muting stops a clip and cancels pending plays"
          (swap! state assoc :levels {})
          (audio/schedule!)
          (is (= [(last @started)] @stopped))
          (is (nil? (:timer @state)))
          (is (empty? (:due @state)))
          (set! (.-currentTime ctx) 300)
          (audio/schedule!)
          (is (= 2 (count @started))))
        (testing "a decode that finishes after deselection stays silent until re-enabled"
          (swap! state assoc :clips {} :levels {:steam 65})
          (audio/schedule!)
          (is (nil? (:timer @state)))
          (swap! state assoc :clips {:steam :steam} :levels {:steam 0})
          (audio/schedule!)
          (is (nil? (:timer @state)))
          (swap! state assoc :levels {:steam 65})
          (audio/schedule!)
          (is (= {:steam 300.6} (:due @state)))
          (set! (.-currentTime ctx) 301)
          (audio/schedule!)
          (is (= :steam (last @started)))
          (is (= 3 (count @started))))
        (finally (js/clearTimeout (:timer @state)))))))
