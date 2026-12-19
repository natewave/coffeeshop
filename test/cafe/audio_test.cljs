(ns cafe.audio-test
  (:require [cljs.test :refer [async deftest is testing use-fixtures]]
            [cafe.audio :as audio]
            [cafe.mix :as mix]))

(use-fixtures :each {:after audio/dispose!})

(defn fake-context []
  (let [ctx #js {:state "suspended" :currentTime 0 :destination #js {}}]
    (set! (.-createGain ctx)
          (fn [] #js {:gain #js {:value 1} :connect identity}))
    (set! (.-resume ctx)
          (fn [] (set! (.-state ctx) "running") (js/Promise.resolve)))
    (set! (.-suspend ctx)
          (fn [] (set! (.-state ctx) "suspended") (js/Promise.resolve)))
    (set! (.-close ctx)
          (fn [] (set! (.-state ctx) "closed") (js/Promise.resolve)))
    ctx))

(defn fire! [target event]
  (.dispatchEvent target (js/Event. event)))

(deftest tab-recovery
  (let [win (js/EventTarget.)
        doc (js/EventTarget.)
        ctx (fake-context)
        enabled (atom true)
        restores (atom 0)
        stop (audio/listen! win doc #(deref enabled)
                            #(do (swap! restores inc) (audio/play! true {} (fn [_ _]))))]
    (with-redefs [audio/create-context (constantly ctx)]
      (try
        (testing "a saved mix waits for a gesture after reload"
          (fire! win "pageshow")
          (is (nil? @audio/output))
          (fire! win "pointerup")
          (is (audio/running?))
          (fire! win "keydown")
          (is (= 1 @restores)))
        (testing "returning from multiple interruptions uses the same context"
          (set! (.-hidden doc) true)
          (set! (.-state ctx) "interrupted")
          (fire! doc "visibilitychange")
          (fire! win "focus")
          (is (= 1 @restores))
          (set! (.-hidden doc) false)
          (fire! doc "visibilitychange")
          (is (audio/running?))
          (doseq [event ["focus" "pageshow" "keydown" "pointerup"]]
            (set! (.-state ctx) "suspended")
            (fire! win event)
            (is (audio/running?))
            (is (identical? ctx (:ctx @audio/output)))))
        (testing "intentional mute survives focus, visibility and user input"
          (reset! enabled false)
          (audio/play! false {} (fn [_ _]))
          (fire! doc "visibilitychange")
          (doseq [event ["focus" "pageshow" "online" "pointerup" "keydown"]] (fire! win event))
          (is (= "suspended" (.-state ctx)))
          (is (zero? (.. (:master @audio/output) -gain -value))))
        (finally (stop))))
    (reset! enabled true)
    (fire! win "pointerup")
    (is (not (audio/running?)))))

(deftest closed-context-is-replaced
  (let [ctx (fake-context)
        old (fake-context)]
    (set! (.-state old) "closed")
    (reset! audio/output {:ctx old})
    (with-redefs [audio/create-context (constantly ctx)]
      (audio/play! true {} (fn [_ _]))
      (is (identical? ctx (:ctx @audio/output)))
      (is (audio/running?)))))

(deftest frozen-clock-recovery
  (async done
    (let [ctx (fake-context)]
      (set! (.-state ctx) "running")
      (reset! audio/output {:ctx ctx})
      (audio/check-progress! ctx (constantly true)
                             (fn []
                               (is (= "closed" (.-state ctx)))
                               (is (nil? @audio/output))
                               (done))))))

(deftest unmute-before-suspend-finishes
  (async done
    (let [ctx (fake-context)
          report (fn [_ _])
          suspended (.then (js/Promise.resolve) #(set! (.-state ctx) "suspended"))]
      (set! (.-suspend ctx) (constantly suspended))
      (with-redefs [audio/create-context (constantly ctx)]
        (audio/play! true {} report)
        (audio/play! false {} report)
        (audio/play! true {} report))
      (.then suspended
             (fn []
               (is (audio/running?))
               (is (= 1 (.. (:master @audio/output) -gain -value)))
               (done))))))

(deftest blocked-resume-can-be-retried
  (async done
    (let [ctx (fake-context)
          resume (.-resume ctx)
          reports (atom [])
          report (fn [_ status] (swap! reports conj status))]
      (set! (.-resume ctx) #(js/Promise.reject "gesture required"))
      (with-redefs [audio/create-context (constantly ctx)]
        (audio/play! true {} report))
      (-> (js/Promise.resolve)
          (.then (fn []
                   (is (= [:blocked] @reports))
                   (set! (.-resume ctx) resume)
                   (audio/play! true {} report)))
          (.then (fn []
                   (is (= [:blocked :ready] @reports))
                   (is (audio/running?))
                   (done)))))))

(deftest stale-resume-cannot-undo-mute
  (async done
    (let [ctx (fake-context)
          reports (atom [])
          report (fn [_ status] (swap! reports conj status))]
      (with-redefs [audio/create-context (constantly ctx)]
        (audio/play! true {} report)
        (audio/play! false {} report))
      (.then (js/Promise.resolve)
             (fn []
               (is (empty? @reports))
               (is (not (audio/running?)))
               (done))))))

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
