(ns cafe.scenes.marrakech
  (:require [cafe.interior :as room]
            [cafe.pixel :refer [ink cream white pine box rect line oval diamond sprite glow pick]]))

(def indigo "#273758")
(def teal "#117272")
(def gold "#efa940")

(defn zellij [c x y cols rows]
  (rect c cream x y (* cols 18) (* rows 18))
  (doseq [i (range cols) j (range rows)]
    (let [cx (+ x 9 (* i 18)) cy (+ y 9 (* j 18))
          [a b] (if (even? (+ i j)) [indigo teal] [teal indigo])]
      ;; Interlocking eight-pointed stars and little ochre crosses.
      (doseq [dx [-8 7] dy [-8 7]]
        (diamond c b (+ cx dx) (+ cy dy) 2))
      (doseq [[r color] [[8 a] [5 cream] [4 b]]]
        (let [h (quot (* 2 r) 3)]
          (rect c color (- cx h) (- cy h) (inc (* 2 h)) (inc (* 2 h)))
          (diamond c color cx cy r)))
      (diamond c gold cx cy 2))))

(defn palm [c x y h]
  (let [top (- y h)]
    (line c "#803e3e" (- x 4) y x top 3)
    (doseq [s [-1 1] [reach rise] [[17 1] [13 6] [6 10] [10 -4]]]
      (doseq [i (range reach)]
        (let [t (/ i reach)]
          (rect c "#674044" (+ x (* s i)) (+ top (* -1 rise t) (* -18 t (- 1 t))) 2
                (if (even? i) 5 3)))))))

(defn arch [c x]
  ;; A horseshoe arch narrows again just before it meets the columns.
  (doseq [y (range 4 94)]
    (let [r (if (< y 72)
              (js/Math.round (* 59 (js/Math.sqrt (- 1 (js/Math.pow (/ (- y 48) 45) 2)))))
              49)]
      (doseq [[inset color] [[0 ink] [2 gold] [5 cream] [8 "#893f38"]]]
        (when (> r inset) (rect c color (+ (- x r) inset) y (* 2 (- r inset)) 1)))
      (when (> r 11)
        (rect c (cond (< y 33) "#eb7463" (< y 49) "#ff9d60" :else "#ffcf78")
              (+ (- x r) 11) y (* 2 (- r 11)) 1))))
  (when (< x 200)
    (oval c white (+ x 11) 43 13 13)
    (glow c (+ x 11) 43 38 "#fff39a99" "#ffe76200"))
  (doseq [dx (range -37 35 9)]
    (let [px (+ x dx) y (+ 59 (pick px 17))]
      (rect c "#ce5a46" px y 11 (- 92 y))
      (rect c "#a44840" px y 11 2)
      (rect c "#8a4243" (+ px 3) (+ y 5) 3 5)))
  (let [px (+ x (if (< x 200) -23 12))]
    (rect c "#a6463d" px 44 11 38)
    (rect c "#823640" (dec px) 45 13 3)
    (box c "#b24a41" (+ px 2) 37 7 9)
    (rect c "#80353c" (+ px 5) 31 1 7)
    (doseq [dx [2 7]] (rect c "#592f39" (+ px dx) 51 2 5)))
  (palm c (+ x (if (< x 200) 26 -25)) 91 36)
  (palm c x 91 19)
  (doseq [dx [-50 37]]
    (rect c gold (+ x dx) 70 13 24)
    (rect c cream (+ x dx 2) 72 6 20)
    (rect c ink (+ x dx -2) 69 17 4)
    (rect c gold (+ x dx -1) 70 15 2))
  (rect c ink (- x 54) 92 108 5)
  (rect c gold (- x 53) 92 106 2))

(defn lantern [c x y]
  (rect c ink x 0 1 y)
  (diamond c ink x (- y 8) 9)
  (diamond c gold x (- y 8) 7)
  (diamond c ink x (+ y 8) 9)
  (diamond c gold x (+ y 8) 6)
  (box c ink (- x 9) (- y 9) 19 18)
  (doseq [dx [-7 -2 3]]
    (rect c "#ec7d28" (+ x dx) (- y 7) 4 14)
    (rect c white (+ x dx 1) (- y 5) 2 10)
    (doseq [dy [-6 5]] (diamond c ink (+ x dx 2) (+ y dy) 1)))
  (diamond c gold x (+ y 17) 2)
  (glow c x y 34 "#ffd03b99" "#ff7c1600"))

(defn tea [c x y]
  (oval c ink x y 15 3)
  (oval c gold x (dec y) 14 2)
  (sprite c (- x 12) (- y 17) {\# ink \s "#b4c4bc" \w white \g gold}
          ["..........g........" ".........###......." "........#wsw#......"
           ".......#######....." ".......#wwsss#.###." "###.....#wws#.#.w.#"
           ".#w#....#wws##..s.#" "..#s#..#wwwss#..s.#" "..#ws##wwwwsss##s#."
           "...#ws#wwwwsss###.." "....##swwwsssss#..." ".....#swsssssss#..."
           "......#sssssss#...." ".......#######....." ".......#wwsss#....."])
  (doseq [dx [6 11]]
    (rect c cream (+ x dx) (- y 7) 4 7)
    (rect c "#8f462a" (+ x dx 1) (- y 5) 3 4)
    (rect c pine (+ x dx 2) (- y 8) 2 3)))

(defn kilim [c x y w h]
  (doseq [dx (range 1 w 4)]
    (rect c cream (+ x dx) (- y 3) 2 (+ h 6)))
  (rect c ink x y w h)
  (rect c "#a13439" (+ x 2) (+ y 2) (- w 4) (- h 4))
  (doseq [dx [6 (- w 7)] dy (range 7 (- h 3) 8)]
    (diamond c gold (+ x dx) (+ y dy) 3)
    (diamond c indigo (+ x dx) (+ y dy) 1))
  (doseq [dx (range 21 (- w 13) 22) dy (range 13 (- h 6) 22)]
    (doseq [[r color] [[10 "#d55835"] [7 "#842135"] [5 "#d78544"] [3 indigo]]]
      (diamond c color (+ x dx) (+ y dy) r))))

(defn background [c]
  (rect c "#c06546" 0 0 560 360)
  (doseq [i (range 24) j (range 16)]
    (let [x (* i 24) y (+ 104 (* 16 j))]
      (box c (nth ["#da8658" "#ed9c63" "#e6925c" "#e49763"] (pick (+ (* i 43) j) 4))
           x y 23 15)
      (rect c "#ffbd7566" (+ x 2) y 20 1)))
  (doseq [x [66 408] j (range 103)]
    (rect c "#ffdb773b" (+ x (quot j 3)) (+ 105 j) (- 78 (quot j 6)) 1))
  (rect c "#a94134" 0 0 560 5)
  (rect c gold 0 5 560 2)
  (rect c indigo 0 48 560 58)
  (zellij c 1 50 31 3)
  (doseq [x [108 452]] (arch c x))
  (rect c ink 182 0 196 85)
  (rect c teal 186 3 188 80)
  (doseq [x [193 316]]
    (zellij c x 9 3 3)
    (room/shelf c x 55))
  (room/chalkboard c)
  (doseq [x [29 216 344 531]] (lantern c x 30))
  (doseq [x [174 386]] (lantern c x 51))
  (room/bar c :marrakech)
  (zellij c 190 89 10 1)
  (rect c gold 190 107 180 2)
  (tea c 332 82)
  (room/plant c 197 82 :small)
  (kilim c 115 179 130 52)
  (kilim c 324 127 140 98)
  (doseq [[x y] [[136 148] [184 212]]]
    (room/round-table c x y :marrakech)
    (tea c (+ x 4) (- y 15)))
  (doseq [x [0 506]]
    (zellij c x 121 3 5)
    (tea c (+ x 27) 153))
  (doseq [x [14 41 515 541]]
    (room/plant c x 122 :large)
    (room/plant c x 212 :large))
  (doseq [x [0 400]]
    (kilim c x 242 160 113)
    (doseq [dx [6 54 102]]
      (box c ink (+ x dx) 238 48 29)
      (box c teal (+ x dx 2) 240 44 25)
      (doseq [u [10 24 38]]
        (diamond c indigo (+ x dx u) 252 7)
        (diamond c gold (+ x dx u) 252 4)))
    (tea c (+ x 79) 285))
  (room/sleeping-cat c 117 253)
  (room/books c 413 270)
  (zellij c 172 290 12 4)
  (rect c ink 168 288 224 6)
  (rect c gold 168 288 224 2)
  (doseq [x [179 209 352 380]] (room/plant c x 294 :large))
  (tea c 280 289)
  (doseq [x [108 452]] (glow c x 74 95 "#ffb34238" "#ff882200"))
  (doseq [x [0 560]] (glow c x 186 142 "#46103780" "#46103700")))
