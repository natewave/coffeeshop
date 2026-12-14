(ns cafe.scenes.paris
  (:require [cafe.interior :as room]
            [cafe.pixel :refer [ink cream white pine rect box line oval diamond glow pick sprite]]))

(def wine "#762235")
(def brass "#df9c50")

(defn tower [c x]
  (let [iron "#6c5864"]
    (rect c iron x 23 1 30)
    (rect c iron (- x 2) 29 5 3)
    (doseq [s [-1 1]]
      (line c iron x 31 (+ x (* s 4)) 52 2)
      (line c iron (+ x (* s 4)) 52 (+ x (* s 9)) 63 2)
      (line c iron (+ x (* s 8)) 62 (+ x (* s 17)) 75 4)
      (line c iron (+ x (* s 4)) 65 (+ x (* s 13)) 73 2))
    (doseq [i (range 3)]
      (line c iron (- x 3) (+ 41 (* i 6)) (+ x 4) (+ 47 (* i 6)) 1))
    (rect c iron (- x 6) 51 14 3)
    (rect c iron (- x 12) 61 26 5)
    (rect c brass (- x 11) 62 24 1)))

(defn street [c x]
  (rect c "#99c7db" x 9 160 84)
  (rect c "#f7c5aa" x 50 160 44)
  (doseq [dx [12 58 127]]
    (let [y (+ 31 (pick (+ dx x) 13))]
      (box c white (+ x dx) y 26 4)
      (box c white (+ x dx 6) (- y 3) 11 5)))
  (when (< x 200) (tower c (+ x 106)))
  (doseq [i (range 5)]
    (let [px (+ x (* 32 i))
          y (if (and (< x 200) (= i 3)) 86 (+ 56 (pick (+ x i) 18)))]
      (rect c "#b26755" (+ px 6) (- y 16) 4 12)
      (rect c "#87504e" (+ px 5) (- y 17) 6 2)
      (rect c "#f7d699" px y 32 (- 91 y))
      (doseq [dy (range 9)]
        (rect c "#596179" (+ px (quot dy 2)) (- y dy) (- 32 (* 2 (quot dy 2))) 1))
      (rect c "#9a6e66" px y 32 2)
      (doseq [dx [4 14 24] dy [-5 5 17] :when (< (+ y dy) 85)]
        (box c cream (+ px dx -1) (+ y dy -1) 7 9)
        (rect c "#805d5b" (+ px dx) (+ y dy) 5 7)
        (rect c "#edab73" (+ px dx 1) (+ y dy) 2 6))
      (rect c "#765058" px (+ y 11) 32 2)))
  (doseq [dx [0 51 154]]
    (rect c ink (+ x dx) 12 5 86)
    (rect c brass (+ x dx 1) 12 1 86))
  (when (> x 200) (rect c ink (+ x 106) 12 4 86))
  (rect c ink x 76 160 2)
  (doseq [dx (range 0 160 8)]
    (rect c ink (+ x dx) 76 1 17)
    (diamond c ink (+ x dx) 81 2))
  (rect c ink x 91 160 8)
  (rect c brass x 91 160 2)
  ;; Scalloped canvas awning.
  (doseq [i (range 12)]
    (let [px (+ x 2 (* i 13))
          stripe? (even? i)]
      (box c ink px 3 14 18)
      (box c (if stripe? "#bc3342" "#ffdda1") px 2 13 17)
      (rect c (if stripe? "#e85c50" white) px 2 13 10)
      (rect c "#71263466" px 12 13 2))))

(defn roses [c x y]
  (doseq [i (range 7)]
    (let [px (+ x -7 (pick (+ x i) 14))
          py (- y 3 (pick (+ y i) 9))]
      (line c pine x y px py 1)
      (box c (if (even? i) "#45603e" "#a2213b") (- px 2) (- py 2) 5 5)
      (rect c (if (even? i) "#88a54f" "#ff7461") (dec px) (dec py) 3 2))))

(defn globe [c x y]
  (rect c ink (dec x) 0 2 y)
  (box c brass (- x 4) (- y 12) 9 6)
  (oval c ink x y 10 10)
  (oval c "#ffce74" x y 9 9)
  (oval c white (dec x) (- y 2) 7 6)
  (glow c x y 32 "#ffdc7477" "#ffba4800"))

(defn croissant [c x y]
  (oval c ink x y 11 3)
  (oval c white x (dec y) 10 2)
  (sprite c (- x 8) (- y 8) {\# "#854028" \o "#e88732" \y "#ffcd60"}
          [".....######....." "...##oyyyyo##..." "..#yy#oyyo#yy#.."
           ".#oyyo#oo#oyyo#." ".#oo#o####o#oo#." "#yo###....###oy#"
           "#o#..........#o#" ".#............#."]))

(defn background [c]
  (rect c wine 0 0 560 360)
  (doseq [i (range 28) j (range 18)]
    (let [x (* 20 i) y (+ 106 (* 15 j))]
      (rect c (if (even? (+ i j)) "#eac69b" "#c8957a") x y 20 15)
      (rect c "#ffebbc66" x y 20 1)
      (diamond c "#875158" x y 3)))
  (rect c "#63233842" 0 106 560 13)
  (doseq [x [27 79 131 390 442 494] j (range 80)]
    (rect c "#fff3b945" (+ x (quot j 2)) (+ 106 j) 45 1))
  (rect c wine 234 117 92 184)
  (doseq [x [237 241 317 321]]
    (rect c brass x 119 2 178)
    (doseq [y (range 123 291 11)] (diamond c "#e58056" x y 2)))
  (doseq [y (range 128 290 18) x [254 280 306]]
    (diamond c "#973644" x y 5)
    (diamond c "#ce5a4b" x y 1))
  (rect c ink 0 96 560 10)
  (rect c brass 0 100 560 2)
  (doseq [x [18 382]] (street c x))
  (doseq [x [3 179 367 545]]
    (rect c ink x 0 14 103)
    (rect c wine (+ x 2) 0 10 98)
    (rect c brass (+ x 3) 0 1 96)
    (rect c brass x 85 14 3))
  (doseq [x [196 313]]
    (rect c brass x 9 51 57)
    (rect c "#4f2331" (+ x 2) 11 47 53)
    (room/shelf c x 40)
    (room/shelf c x 59))
  (room/chalkboard c)
  (doseq [x [201 359]] (globe c x 28))
  (room/bar c :paris)
  (doseq [x (range 191 370 36)]
    (rect c brass x 89 34 18)
    (rect c wine (inc x) 90 32 16)
    (diamond c brass (+ x 17) 98 4)
    (diamond c wine (+ x 17) 98 2))
  (doseq [x [321 346]] (croissant c x 81))
  (doseq [x [38 50 62 74 151 163 397 409 481 493 505 517]] (roses c x 93))
  (doseq [x [15 43 512 540] y [119 172 207]]
    (room/plant c x y :large)
    (roses c x (- y 24)))
  (doseq [[x y] [[136 148] [184 212]]]
    (room/round-table c x y :paris)
    (roses c (+ x 3) (- y 23))
    (box c pine x (- y 24) 7 9)
    (rect c brass x (- y 22) 7 2))
  ;; Button-tufted banquettes along the street side.
  (doseq [x [0 400]]
    (box c ink x 238 160 95)
    (box c wine (+ x 2) 240 156 91)
    (doseq [dx (range 5 154 15)]
      (box c "#b84148" (+ x dx) 242 14 45)
      (rect c "#e36d59" (+ x dx 2) 244 2 37)
      (diamond c wine (+ x dx 7) 264 2))
    (rect c brass x 287 160 3)
    (room/round-table c (+ x 80) 311 :paris)
    (croissant c (+ x 86) 295))
  (room/sleeping-cat c 116 232)
  (room/books c 422 247)
  (rect c ink 0 318 560 42)
  (doseq [x (range 0 560 12)]
    (room/leaves c x 331 32 x room/foliage)
    (roses c x (+ 326 (pick x 20))))
  (doseq [x [0 560]] (glow c x 180 118 "#42152f66" "#42152f00")))
