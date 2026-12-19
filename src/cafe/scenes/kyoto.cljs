(ns cafe.scenes.kyoto
  (:require [cafe.interior :as room]
            [cafe.pixel :refer [ink white pine box rect oval line glow pick]]))

(def ash "#d6a676")
(def cedar "#9c6246")
(def washi "#fff1cf")
(def indigo "#364662")

(defn shoji [c x y cols rows]
  (let [w (+ 5 (* cols 12)) h (+ 5 (* rows 16))]
    (rect c cedar x y w h)
    (rect c ash (+ x 2) (+ y 2) (- w 4) (- h 4))
    (doseq [i (range cols) j (range rows)]
      (rect c (if (even? (+ i j)) washi "#f6e7c7")
            (+ x 3 (* i 12)) (+ y 3 (* j 16)) 11 15))))

(defn bonsai [c x y]
  (oval c "#4d364549" x y 17 3)
  (line c ink x (- y 4) (- x 4) (- y 14) 4)
  (line c ink (- x 4) (- y 14) (+ x 3) (- y 22) 3)
  (doseq [[dx dy r] [[-12 17 9] [12 14 8] [3 24 12]]]
    (let [px (+ x dx) py (- y dy)]
      (line c ink x (- y 11) px py 2)
      (oval c pine px py r 4)
      (oval c "#648367" px (- py 2) (dec r) 4)
      (oval c "#a6ae6e" (- px 2) (- py 4) (- r 4) 2)))
  (box c indigo (- x 11) (- y 6) 23 6)
  (rect c ink (- x 13) (- y 7) 27 2)
  (rect c "#84919a" (- x 9) (- y 5) 14 1))

(defn garden [c x]
  (oval c ink x 54 51 49)
  (oval c ash x 54 49 47)
  (oval c cedar x 54 46 44)
  (.save c)
  ;; Clip the garden to the same stepped circle as the timber frame.
  (.beginPath c)
  (doseq [dy (range -41 42)]
    (let [r (js/Math.round (js/Math.sqrt (- (* 42 42) (* dy dy))))]
      (.rect c (- x r) (+ 54 dy) (inc (* 2 r)) 1)))
  (.clip c)
  (rect c "#c6e0df" (- x 44) 10 89 90)
  (rect c "#e6e8db" (- x 44) 46 89 50)
  (oval c "#ffa17a" (+ x 13) 38 10 10)
  (doseq [i (range 31)]
    (let [r (+ 4 (js/Math.round (* 1.4 i)))]
      (rect c "#849cad" (- x r 10) (+ 41 i) (* 2 r) 1)
      (when (< i 9) (rect c white (- x r 10) (+ 41 i) (* 2 r) 1))))
  (doseq [i (range 5)]
    (line c white (+ x -24 (* i 5)) 48 (+ x -20 (* i 5)) (+ 50 (pick i 6)) 2))
  (doseq [i (range 10)]
    (oval c "#99b2a1" (+ x -43 (* 10 i)) (+ 69 (pick i 9)) 13 10))
  (rect c "#accdca" (- x 44) 75 89 22)
  (doseq [i (range 13)]
    (rect c "#dae4d6" (+ x -36 (pick i 60)) (+ 76 (pick (* i 11) 10)) 11 1))
  (let [s (if (< x 200) -1 1)]
    (line c ink (+ x (* s 41)) 85 (+ x (* s 29)) 39 4)
    (line c ink (+ x (* s 29)) 39 (+ x (* s 5)) 23 2)
    (doseq [i (range 12)]
      (let [px (+ x (* s (+ 5 (pick (+ i x) 36))))
            py (+ 16 (pick i 20))]
        (line c ink (+ x (* s 30)) 37 px py 1)
        (room/leaves c px py 22 i ["#b8696b" "#de8a88" "#ffbaac" "#ffe5d2"]))))
  (.restore c))

(defn paper-light [c x]
  (rect c ink x 0 1 35)
  (rect c cedar (- x 5) 18 11 32)
  (oval c "#e39c54" x 34 11 14)
  (oval c white x 34 10 13)
  (doseq [y (range 24 47 3)] (rect c "#edbe80" (- x 8) y 17 1))
  (glow c x 34 27 "#ffdd8966" "#ffda8600"))

(defn matcha [c x y]
  (oval c cedar x y 9 2)
  (box c indigo (- x 6) (- y 7) 13 7)
  (oval c white x (- y 7) 6 2)
  (oval c "#829544" x (- y 7) 5 1))

(defn rock-garden [c x]
  (rect c cedar x 110 50 124)
  (rect c "#e3d4b4" (+ x 2) 112 46 119)
  (doseq [y (range 114 230 4)]
    (rect c "#cdbb9b" (+ x 3) y 44 1))
  (doseq [[dx y] [[18 158] [33 193]]]
    (doseq [r [15 12 9]]
      (oval c "#bfae93" (+ x dx) y r (- r 3))
      (oval c "#e3d4b4" (+ x dx) y (dec r) (- r 4)))
    (oval c "#657064" (+ x dx) (- y 2) 8 6)
    (oval c "#8a9580" (+ x dx -2) (- y 5) 5 3))
  (bonsai c (+ x 25) 128))

(defn background [c]
  (rect c "#c4966d" 0 0 560 360)
  (doseq [i (range 17) j (range 7)]
    (let [x (- (* j 102) (if (even? i) 38 89)) y (+ 105 (* i 16))]
      (rect c (nth ["#e4bf8f" "#ebc99b" "#e7c392"] (pick (+ j (* i 7)) 3)) x y 101 15)
      (rect c "#ffdea4" x y 100 1)
      (doseq [k (range 3)]
        (rect c "#c191655c" (+ x (pick (+ i j k) 73)) (+ y 2 (pick (+ k x) 11)) 24 1))))
  (doseq [x [33 121 365 454] j (range 120)]
    (rect c "#fff7c749" (+ x (quot j 2)) (+ 105 j) 76 1))
  (rect c "#efe1c2" 0 0 560 105)
  (doseq [x [-9 400]] (shoji c x 0 14 6))
  (doseq [x [108 452]]
    (rect c washi (- x 58) 0 116 104)
    (garden c x))
  (rect c cedar 0 0 560 7)
  (rect c ash 0 7 560 3)
  (rect c cedar 0 98 560 7)
  (rect c ash 0 98 560 3)
  (doseq [x [44 164 389 509]]
    (rect c cedar x 0 7 105)
    (rect c ash (inc x) 0 4 102))
  ;; Indigo noren with a white sun crest and split hems.
  (rect c ink 232 10 96 3)
  (doseq [x [236 266 296]]
    (rect c indigo x 11 28 38)
    (rect c "#52637d" (+ x 2) 11 2 36)
    (rect c "#25334d" (+ x 25) 11 3 38))
  (oval c washi 280 29 10 10)
  (oval c indigo 282 27 8 8)
  (doseq [x [191 335]]
    (rect c cedar x 57 34 3)
    (matcha c (+ x 7) 56)
    (matcha c (+ x 25) 56))
  (doseq [x [180 380]] (paper-light c x))
  (room/bar c :kyoto)
  (doseq [x (range 190 368 6)]
    (rect c ash x 88 5 20)
    (rect c "#edcb98" x 88 1 20))
  (matcha c 314 82)
  (bonsai c 350 81)
  (doseq [[x y w h] [[113 177 138 51] [324 128 136 95]]]
    (rect c "#67785e" x y w h)
    (rect c "#beb578" (+ x 4) (+ y 2) (- w 8) (- h 4))
    (doseq [dy (range 3 (- h 3) 3)]
      (rect c "#d9cf91" (+ x 4) (+ y dy) (- w 8) 2)))
  (doseq [[x y] [[136 148] [184 212]]]
    (room/round-table c x y :kyoto)
    (matcha c (+ x 6) (- y 16)))
  (doseq [x [0 510]] (rock-garden c x))
  (doseq [x [-2 402]]
    (shoji c x 244 13 7)
    (rect c cedar x 240 161 6)
    (bonsai c (+ x 61) 241))
  (room/sleeping-cat c 111 230)
  (room/books c 418 241)
  (shoji c 169 290 18 5)
  (rect c cedar 166 285 228 7)
  (rect c ash 166 285 228 3)
  (bonsai c 211 285)
  (matcha c 323 285))
