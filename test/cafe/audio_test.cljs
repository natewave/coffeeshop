(ns cafe.audio-test
  (:require [cljs.test :refer [async deftest is testing use-fixtures]]
            [cafe.audio :as audio]))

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
