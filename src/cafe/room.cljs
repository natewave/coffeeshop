(ns cafe.room
  (:require [shadow.resource :as resource]))

(def start [0 3])
(def directions [[0 -1] [1 0] [0 1] [-1 0]])
(def layout (js->clj (js/JSON.parse (resource/inline "cafe/floorplan.json")) :keywordize-keys true))
(def chairs (:chairs layout))
(def avatars (mapv keyword (:avatars layout)))
(def seats (set (map :pos chairs)))

(defn point [[x y]] [(+ 280 (* 16 x)) (+ 130 (* 16 y))])
(defn tile [x y] [(js/Math.round (/ (- x 280) 16)) (js/Math.round (/ (- y 130) 16))])

;; Positions are anchored at the character's feet. The tile behind each
;; tabletop is blocked too, so a short sprite cannot disappear behind it.
(def furniture
  (set (for [[left right top bottom] (:blocked layout)
             x (range left (inc right)) y (range top (inc bottom))]
         [x y])))

(defn walkable? [[x y :as p]]
  (and (integer? x) (integer? y) (<= -13 x 13) (<= 0 y 6)
       (not (or (furniture p) (seats p)))))

(defn neighbors [p] (mapv #(mapv + p %) directions))
(defn nearby
  ([p] (nearby p #{}))
  ([p occupied] (first (filter #(and (seats %) (not (occupied %))) (neighbors p)))))

(defn players [{:keys [self members pos avatar]}]
  (let [me (some #(when (= self (:id %)) %) members)]
    (conj (filterv #(not= self (:id %)) members)
          (assoc me :id self :pos pos :name "You" :avatar (or avatar :you)))))

(defn occupied [{:keys [self members]}]
  (into #{} (keep #(when (not= self (:id %)) (seats (:pos %)))) members))

;; Snapshots carry elapsed and remaining durations, never server wall-clock times.
(defn focused [{:keys [focus left]} received now]
  (+ focus (min left (max 0 (- now received)))))

(defn route [start goal]
  ;; Breadth-first search; a seat can only be the last step, never a shortcut.
  (when (or (walkable? goal) (seats goal))
    (loop [queue (conj #queue [] [start []]) visited #{start}]
      (when-let [[p path] (peek queue)]
        (if (= p goal)
          path
          (let [nexts (filter #(and (not (visited %)) (or (= % goal) (walkable? %)))
                              (neighbors p))]
            (recur (into (pop queue) (map #(vector % (conj path %)) nexts))
                   (into visited nexts))))))))

(defn step [db p]
  (assoc db :pos p :facing (mapv - p (:pos db))
         :previous (:pos db) :path (vec (rest (:path db)))))

(defn stand [db]
  (if (seats (:pos db))
    (let [exit (if (and (walkable? (:previous db))
                        (some #{(:previous db)} (neighbors (:pos db))))
                 (:previous db)
                 (first (filter walkable? (neighbors (:pos db)))))]
      (assoc db :pos exit :facing [0 1] :path []))
    db))
