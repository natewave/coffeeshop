(ns cafe.room)

(def start [0 3])
(def directions [[0 -1] [1 0] [0 1] [-1 0]])
(def chairs [{:pos [-7 1] :name "Window table"}
             {:pos [-3 0] :name "Espresso bar"}
             {:pos [3 0] :name "Pour-over bar"}
             {:pos [-8 5] :name "Reading nook"}
             {:pos [9 1] :name "Sunlit corner"}
             {:pos [5 5] :name "Communal table"}])
(def regulars {[-11 1] :reader [-4 5] :sipper [5 1] :writer [9 5] :student})
(def seats (set (map :pos chairs)))

(defn point [[x y]] [(+ 280 (* 16 x)) (+ 130 (* 16 y))])
(defn tile [x y] [(js/Math.round (/ (- x 280) 16)) (js/Math.round (/ (- y 130) 16))])

;; Positions are anchored at the character's feet. The tile behind each
;; tabletop is blocked too, so a short sprite cannot disappear behind it.
(def furniture
  (into #{[-12 0] [-13 0] [12 0] [13 0] [-13 1] [13 1]
          [-13 5] [-13 6] [-12 6] [13 5] [13 6] [12 6]}
        (for [[left right top bottom] [[-10 -8 0 1] [-7 -5 4 5] [4 10 2 4]]
              x (range left (inc right)) y (range top (inc bottom))]
          [x y])))

(defn walkable? [[x y :as p]]
  (and (integer? x) (integer? y) (<= -13 x 13) (<= 0 y 6)
       (not (or (furniture p) (seats p) (regulars p)))))

(defn neighbors [p] (mapv #(mapv + p %) directions))
(defn nearby [p] (first (filter seats (neighbors p))))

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
