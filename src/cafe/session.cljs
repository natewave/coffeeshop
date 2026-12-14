(ns cafe.session
  (:require [cafe.mix :as mix]
            [cafe.room :as room]))

(def presets [25 50 90])
(def initial {:theme :traditional :pos room/start :minutes 25 :history []
              :sound? false :mix mix/defaults :path []})

(defn remaining [{:keys [deadline paused]} now]
  (if deadline (max 0 (- deadline now)) paused))

(defn complete [{:keys [deadline minutes pos] :as db} now]
  (if (and deadline (>= now deadline))
    (-> db
        (dissoc :deadline)
        (cond-> (#{:end :leave} (:dialog db)) (dissoc :dialog))
        (assoc :finished? true)
        (update :history #(vec (take 50 (cons {:at deadline :minutes minutes :seat pos} %)))))
    db))

(defn transition [db action now]
  (let [db (complete db now)
        {:keys [pos minutes paused deadline]} db]
    (case action
      :start (if (and (room/seats pos) (not (or paused deadline)))
               (assoc db :deadline (+ now (* minutes 60000)) :finished? false) db)
      :pause (if deadline (-> db (assoc :paused (- deadline now)) (dissoc :deadline)) db)
      :resume (if paused (-> db (assoc :deadline (+ now paused)) (dissoc :paused)) db)
      :end (dissoc db :deadline :paused :dialog :finished?)
      :stand (if (or paused deadline)
               (assoc db :dialog :leave)
               (room/stand (dissoc db :finished?)))
      :leave (room/stand (dissoc db :deadline :paused :dialog :finished?))
      db)))
