(ns cafe.storage
  (:require [cljs.reader :as reader]
            [cafe.mix :as mix]
            [cafe.room :as room]
            [cafe.session :as session]
            [cafe.themes :as themes]))

(def storage-key "slowbrew.v1")
(defn snapshot [db]
  (select-keys db [:theme :pos :previous :minutes :sound? :mix :history :deadline :paused]))

(defn valid-duration? [n] (some #{n} session/presets))
(defn valid-time? [t] (and (pos-int? t) (< t 8640000000000000)))
(defn valid-position? [p] (and (vector? p) (= 2 (count p)) (or (room/seats p) (room/walkable? p))))

(defn restore [text now]
  (try
    (let [{:keys [pos previous minutes sound? history deadline paused] :as saved} (reader/read-string text)
          theme (case (:theme saved) :jiufen :taipei (:theme saved))
          levels (if (and (true? sound?) (not (contains? saved :mix)))
                   (assoc mix/defaults :room 70)
                   (mix/restore (:mix saved)))
          seated? (room/seats pos)
          db (cond-> (assoc session/initial :mix levels)
               (contains? themes/titles theme) (assoc :theme theme)
               (valid-position? pos) (assoc :pos pos)
               (valid-position? previous) (assoc :previous previous)
               (and (true? sound?) (mix/audible? levels)) (assoc :sound? true)
               (valid-duration? minutes) (assoc :minutes minutes)
               (vector? history)
               (assoc :history (->> history
                                    (filter #(and (valid-duration? (:minutes %))
                                                  (valid-time? (:at %))
                                                  (room/seats (:seat %))))
                                    (take 50) vec)))]
      (session/complete
       (cond
         (and seated? (valid-time? deadline)) (assoc db :deadline deadline)
         (and seated? (pos-int? paused) (<= paused (* 60000 (:minutes db)))) (assoc db :paused paused)
         :else db)
       now))
    (catch :default _ session/initial)))

(defn load-state [now]
  (let [welcome (assoc session/initial :dialog :cafes)]
    (try
      (if-let [text (.getItem js/localStorage storage-key)]
        (restore text now)
        welcome)
      (catch :default _ (assoc welcome :volatile? true)))))

(defn save! [data]
  (try
    (.setItem js/localStorage storage-key (pr-str data))
    true
    (catch :default _ false)))
