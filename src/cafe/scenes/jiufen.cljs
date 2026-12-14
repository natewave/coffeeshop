(ns cafe.scenes.jiufen
  (:require [cafe.interior :as room]
            [cafe.pixel :refer [ink cream white rect box oval diamond sprite glow pick]]))

(def lacquer "#812738")
(def brass "#f6ae51")
(def jade "#225453")
(def night "#19273e")

(defn hillside [c x]
  ;; The two slopes descend towards the lights reflected in the bay.
  (let [left? (< x 200)]
    (rect c "#20385f" x 0 180 98)
    (rect c "#536795" x 38 180 23)
    (rect c "#be8293" x 55 180 14)
    (doseq [i (range 31)]
      (rect c "#d4edff" (+ x (pick (+ x i) 178)) (+ 9 (pick i 27)) 1 1))
    (when left?
      (oval c white 116 31 10 10)
      (glow c 116 31 29 "#fff5c08c" "#fff5c000"))
    (doseq [i (range 180)]
      (let [px (+ x i)
            ridge (+ 48 (* 9 (js/Math.sin (/ px 26))) (* 3 (js/Math.sin (/ px 7))))]
        (rect c "#384b72" px ridge 1 24)
        (rect c "#243c52" px (+ ridge 9 (pick px 3)) 1 24)))
    (rect c "#32617a" x 67 180 30)
    (doseq [i (range 42)]
      (rect c (if (zero? (mod i 5)) brass "#72a3b2")
            (+ x (pick i 168)) (+ 69 (pick (+ x i) 24)) (+ 2 (pick i 9)) 1))
    (doseq [row (range 3) i (range 5)]
      (let [dx (+ (* i 27) (* row 7))
            px (+ x (if left? dx (- 149 dx)))
            y (+ 35 (* i 7) (* row 12) (pick (+ x i row) 6))]
        (when (< y 87)
          (rect c (if (even? row) "#58344d" "#723844") px y 30 (- 96 y))
          (doseq [j (range 5)]
            (rect c night (- px j) (+ y j) (+ 30 (* j 2)) 2))
          (rect c "#bd5a48" (- px 3) (+ y 5) 36 1)
          (doseq [u (range 3 28 5)]
            (rect c (nth [night "#ff9547" cream] (pick (+ px y u) 3))
                  (+ px u) (+ y 8) 3 5)))))))

(defn lantern [c x y]
  (rect c ink (dec x) 0 2 y)
  (rect c brass x y 1 21)
  (diamond c brass x (+ y 17) 2)
  (rect c "#ff682d" (dec x) (+ y 20) 3 6)
  (oval c ink x y 12 14)
  (doseq [[r color] [[11 "#a5152b"] [8 "#ec2923"] [5 "#ff601f"] [2 "#ffc43f"]]]
    (oval c color x y r 13))
  (doseq [dy (range -8 9 4)] (rect c "#89152f75" (- x 9) (+ y dy) 19 1))
  (doseq [dy [-15 12]]
    (box c ink (- x 6) (+ y dy) 13 4)
    (rect c brass (- x 4) (+ y dy 1) 9 1))
  (glow c x y 39 "#ff822866" "#ff412000"))

(defn lattice [c x y n]
  (rect c ink x y (* n 18) 18)
  (doseq [i (range n)]
    (let [px (+ x (* i 18))]
      (rect c lacquer (inc px) (inc y) 16 16)
      (diamond c brass (+ px 9) (+ y 9) 7)
      (diamond c ink (+ px 9) (+ y 9) 6)
      (diamond c jade (+ px 9) (+ y 9) 4)
      (rect c brass (+ px 8) (+ y 8) 3 3))))

(defn tea-sign [c]
  (box c ink 256 3 48 49)
  (rect c brass 258 5 44 45)
  (rect c jade 260 7 40 41)
  ;; 茶 (tea), drawn on the pixel grid rather than relying on system fonts.
  (.save c)
  (.scale c 2 2)
  (sprite c 133 7 {\x cream}
          ["...xx....xx..."
           "xxxxxx..xxxxxx"
           "...xx....xx..."
           "......xx......"
           "....xx..xx...."
           "..xxx....xxx.."
           "xxx...xx...xxx"
           "......xx......"
           ".xxxxxxxxxxxx."
           "......xx......"
           "...xx.xx.xx..."
           "..xx..xx..xx.."
           ".xx...xx...xx."
           ".....xxx......"])
  (.restore c))

(defn oolong [c x y]
  ;; A clay pot and two tasting cups on a bamboo tray.
  (box c ink (- x 13) (- y 5) 27 7)
  (rect c brass (- x 12) (- y 4) 25 4)
  (sprite c (- x 10) (- y 14) {\# ink \r "#a73c29" \o "#ef7840" \w cream}
          [".......##......" ".....#roor#...." "....########..."
           "##...#oor#..##." "#o#.#ooorr##.##" ".#o#oooworr#..#"
           ".#roooooorr#..#" "..#roooorrr###." "...#rrrrrrr#..."
           "....#######...."])
  (doseq [dx [3 8]]
    (box c white (+ x dx) (- y 6) 5 5)
    (rect c "#a94629" (+ x dx 1) (- y 5) 3 2)))

(defn background [c]
  (rect c ink 0 0 560 360)
  (doseq [j (range 22) i (range 9)]
    (let [x (+ -74 (* i 76) (pick j 75))
          y (+ 104 (* j 12))]
      (rect c (nth ["#754044" "#854344" "#854837" "#6e3840"] (pick (+ x j) 4))
            x y 75 11)
      (rect c "#b35e46" x y 74 1)
      (doseq [k (range 4)]
        (rect c "#ef935438" (+ x (pick (+ k y) 48)) (+ y 2 (pick (+ k x) 8)) 22 1))))
  (doseq [x [2 378]]
    (hillside c x)
    (lattice c x 83 10)
    (rect c brass x 82 180 2))
  (rect c ink 0 0 560 10)
  (rect c "#ad4b34" 0 7 560 2)
  (doseq [x [0 37 172 377 512 548]]
    (rect c ink x 0 12 104)
    (rect c lacquer (+ x 2) 8 8 91)
    (rect c "#da5934" (+ x 3) 9 1 90))
  (rect c jade 192 10 176 61)
  (doseq [x [196 313] y [35 57]] (room/shelf c x y))
  (tea-sign c)
  (doseq [[x y] [[65 31] [153 43] [231 27] [329 27] [407 43] [495 31]]]
    (lantern c x y)
    (glow c x 121 76 "#ff963c66" "#ff532000"))
  (room/bar c :jiufen)
  (lattice c 190 89 10)
  (oolong c 328 82)
  (room/plant c 361 82 :small)
  (doseq [[x y w h] [[111 176 139 52] [324 127 136 97]]]
    (rect c night x y w h)
    (rect c "#b98a54" (+ x 2) (+ y 2) (- w 4) (- h 4))
    (rect c jade (+ x 3) (+ y 3) (- w 6) (- h 6))
    (doseq [dy [6 (- h 7)] dx (range 7 (- w 4) 9)]
      (diamond c "#6da18b" (+ x dx) (+ y dy) 2)))
  (doseq [[x y] [[136 148] [184 212]]]
    (room/round-table c x y :jiufen)
    (oolong c (+ x 4) (- y 15)))
  (doseq [x [10 40 520 550] y [124 177 213]] (room/plant c x y :large))
  (doseq [[x y n] [[0 244 9] [398 244 9] [172 286 12]]]
    (rect c ink x y (* n 18) 117)
    (rect c "#b05034" x y (* n 18) 6)
    (rect c brass x y (* n 18) 1)
    (lattice c x (+ y 8) n)
    (doseq [dx (range 6 (* n 18) 14)] (room/vine c (+ x dx) (+ y 26) (+ 11 (pick dx 42)))))
  (doseq [x [18 61 446 504 539]] (room/plant c x 245 :large))
  (room/sleeping-cat c 111 231)
  (room/books c 408 244)
  (oolong c 281 285)
  (doseq [x (range 0 560 13)]
    (room/leaves c x (+ 339 (pick x 17)) 60 x [night "#183b3d" "#296058" "#6a9669"])))
