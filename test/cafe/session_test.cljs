(ns cafe.session-test
  (:require [cljs.test :refer [deftest is testing]]
            [cafe.mix :as mix]
            [cafe.room :as room]
            [cafe.session :as session]
            [cafe.storage :as storage]
            [cafe.themes :as themes]
            [cafe.render :as render]))

(def now 1818181818181)
(def seated (assoc session/initial :pos [-3 0]))
(def running (session/transition seated :start now))
(defn reload [db t] (storage/restore (pr-str (storage/snapshot db)) t))

(deftest choosing-a-cafe
  (testing "old saves and unknown cafés keep the original interior"
    (is (= :traditional (:theme (storage/restore "{:minutes 50}" now))))
    (is (= :traditional (:theme (storage/restore "{:theme :missing}" now))))
    (is (= running (themes/enter running :missing))))
  (testing "visitors to the former tea house return to Taipei with their timer intact"
    (let [restored (reload (assoc running :theme :jiufen) now)]
      (is (= :taipei (:theme restored)))
      (is (= (:deadline running) (:deadline restored)))
      (is (= :taipei (:theme (reload restored now))))))
  (testing "every selectable room renders and retains the seat, focus session and sound settings"
    (is (= (set (keys themes/titles)) (set (keys render/backgrounds))))
    (let [db (mix/change running :level :steam 32)]
      (doseq [{:keys [id]} themes/choices]
        (let [entered (themes/enter (assoc db :dialog :cafes :pan 42) id)]
          (is (nil? (:dialog entered)))
          (is (nil? (:pan entered)))
          (is (= (assoc (storage/snapshot db) :theme id)
                 (storage/snapshot (reload entered now)))))))))

(deftest focus-lifecycle
  (is (= session/initial (session/transition session/initial :start now)))
  (doseq [minutes session/presets]
    (let [db (session/transition (assoc seated :minutes minutes) :start now)]
      (is (= (* minutes 60000) (session/remaining db now)))))
  (let [later (+ now 10000)
        paused (session/transition running :pause later)
        resumed (session/transition (reload paused (+ now 5000000)) :resume (+ now 6000000))]
    (is (= 1490000 (:paused paused)))
    (is (nil? (:deadline paused)))
    (is (= 1490000 (session/remaining resumed (+ now 6000000))))
    (is (= :leave (:dialog (session/transition paused :stand later))))
    (is (= :leave (:dialog (session/transition running :stand later))))
    (let [left (session/transition paused :leave later)]
      (is (room/walkable? (:pos left)))
      (is (nil? (:paused left)))
      (is (empty? (:history left))))))

(deftest reload-and-suspension
  (let [deadline (:deadline running)
        before (reload running (dec deadline))
        complete (reload running deadline)
        again (reload complete (inc deadline))]
    (is (= deadline (:deadline before)))
    (is (empty? (:history before)))
    (is (= [{:at deadline :minutes 25 :seat [-3 0]}] (:history complete)))
    (is (= (:history complete) (:history again)))
    (is (= complete (session/complete complete (inc deadline))))
    (is (= complete (session/transition running :pause deadline))))
  (testing "invalid storage cannot place the user in furniture or run a timer while standing"
    (is (= session/initial (storage/restore "{invalid" now)))
    (is (= session/initial (storage/restore "{:pos [4 3] :deadline 24680 :minutes -1}" now)))))

(deftest sound-mixer
  (testing "each layer starts silent and can be mixed independently with the café preset"
    (doseq [[id _] mix/layers]
      (let [preset (mix/change running :toggle nil nil)
            adjusted (mix/change preset :level id 34)]
        (is (zero? (get-in session/initial [:mix id])))
        (is (= (assoc mix/cafe-preset id 34) (:mix (reload adjusted now)))))))
  (let [with-rain (mix/change running :level :rain 36)
        combined (mix/change with-rain :layer :brewing nil)
        muted (mix/change combined :toggle nil nil)
        without-rain (mix/change combined :layer :rain nil)]
    (is (:sound? with-rain))
    (is (= (assoc mix/defaults :brewing 50 :rain 36) (:mix combined)))
    (is (false? (:sound? muted)))
    (is (= (:mix combined) (:mix (reload muted now))))
    (is (false? (:sound? (reload muted now))))
    (is (= 0 (get-in without-rain [:mix :rain])))
    (is (= 36 (get-in (mix/change without-rain :layer :rain nil) [:mix :rain])))
    (is (= (:deadline running) (:deadline (reload combined now))))
    (is (= :sounds (:dialog (session/complete (assoc combined :dialog :sounds) (:deadline running)))))
    (is (= mix/defaults (:mix (mix/change combined :reset nil nil)))))
  (testing "existing mixes start with the fireplace off and retain a custom level after reload"
    (let [old (storage/restore "{:sound? true :mix {:rain 36 :brewing 50}}" now)
          updated (reload (mix/change old :level :fireplace 28) now)]
      (is (= 0 (get-in old [:mix :fireplace])))
      (is (= (assoc (:mix old) :fireplace 28) (:mix updated)))
      (is (:sound? updated))))
  (testing "empty mixes stop audio, old or malformed saves load safely"
    (is (false? (:sound? (mix/change (mix/change session/initial :layer :chatter nil)
                                   :layer :chatter nil))))
    (is (= mix/cafe-preset (:mix (mix/change session/initial :toggle nil nil))))
    (is (= (assoc mix/defaults :room 70) (:mix (storage/restore "{:sound? true}" now))))
    (is (= mix/defaults (mix/restore {:rain -1 :room 140 :chatter "50" :unknown 5})))
    (is (false? (:sound? (storage/restore "{:sound? true :mix {:chatter 0}}" now))))))

(deftest mixer-categories
  (let [levels (assoc mix/cafe-preset :birds 25 :piano 30)
        ids (map first mix/layers)]
    (is (= #{:chatter :brewing :steam :grinding :cups :fireplace :room
             :rain :birds :traffic :jazz :lofi :piano}
           (set ids)))
    (is (= (count ids) (count (distinct ids))))
    (is (= 1 (mix/selected-count levels :cafe)))
    (is (= 1 (mix/selected-count levels :barista)))
    (is (= 1 (mix/selected-count levels :outdoors)))
    (is (= 1 (mix/selected-count levels :music)))
    (is (zero? (mix/selected-count mix/defaults :music)))))

(deftest switching-music
  (let [birds (mix/change running :level :birds 33)
        jazz (mix/change birds :level :jazz 24)
        beats (mix/change jazz :layer :lofi nil)
        piano (mix/change beats :level :piano 40)
        back (mix/change piano :layer :jazz nil)]
    (is (= (assoc (:mix birds) :lofi 50) (:mix beats)))
    (is (= (assoc (:mix birds) :piano 40) (:mix (reload piano now))))
    (is (= (:mix jazz) (:mix back)))
    (is (= 1 (count (filter pos? (vals (mix/restore {:jazz 25 :lofi 40 :piano 33}))))))))

(deftest mobile-pan
  (let [width (:w (render/viewport 390 844 [280 178]))]
    (is (= 0 (render/clamp-left width -100)))
    (is (= 560 (+ width (render/clamp-left width 900))))
    (is (= 120 (render/clamp-left width 120.4)))))

(deftest responsive-camera
  (doseq [[w h] [[1440 900] [390 844] [844 390] [320 568] [1024 768]]
          p (conj room/seats room/start [-13 3] [13 3])]
    (let [[x y :as point] (room/point p)
          {width :w height :h left :left} (render/viewport w h point)]
      (is (<= 10 (- x left) (- width 10)))
      (is (<= 46 y (- height 40))))))
