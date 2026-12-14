(ns cafe.pixel)

(def ink "#392127")
(def dark "#59302a")
(def wood "#975034")
(def oak "#d98246")
(def light "#ffbe69")
(def cream "#ffe4a2")
(def white "#fff6d1")
(def pine "#203b37")
(def leaf "#5e893b")

(defn rect [c color x y w h]
  (set! (.-fillStyle c) color)
  (.fillRect c (js/Math.round x) (js/Math.round y) w h))

(defn box [c color x y w h]
  (rect c color x (inc y) w (- h 2))
  (rect c color (inc x) y (- w 2) h))

(defn line [c color x y x2 y2 thickness]
  (let [dx (- x2 x) dy (- y2 y)
        n (max 1 (abs dx) (abs dy))]
    (doseq [i (range (inc n))]
      (rect c color (+ x (* dx (/ i n))) (+ y (* dy (/ i n))) thickness thickness))))

(defn diamond [c color x y radius]
  (doseq [dy (range (- radius) (inc radius))]
    (let [dx (- radius (abs dy))]
      (rect c color (- x dx) (+ y dy) (inc (* 2 dx)) 1))))

(defn oval [c color x y w h]
  (doseq [dy (range (- h) (inc h))]
    (let [dx (js/Math.round (* w (js/Math.sqrt (- 1 (js/Math.pow (/ dy (+ h 0.3)) 2)))))]
      (rect c color (- x dx) (+ y dy) (inc (* dx 2)) 1))))

(defn sprite [c x y palette rows]
  (doseq [[j row] (map-indexed vector rows)
          [i key] (map-indexed vector row)]
    (when-let [color (get palette key)]
      (rect c color (+ x i) (+ y j) 1 1))))

(defn pick [seed n]
  (let [a (* 43758.5453 (js/Math.sin (* seed 12.9898)))]
    (js/Math.floor (* n (- a (js/Math.floor a))))))

(defn glow [c x y radius inner outer]
  (let [g (.createRadialGradient c x y 0 x y radius)]
    (.addColorStop g 0 inner)
    (.addColorStop g 1 outer)
    (rect c g (- x radius) (- y radius) (* 2 radius) (* 2 radius))))
