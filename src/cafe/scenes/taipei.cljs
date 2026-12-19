(ns cafe.scenes.taipei
  (:require [cafe.interior :as room]
            [cafe.pixel :refer [cream white rect box oval diamond sprite glow line pick]]))

(def night "#19233e")
(def mint "#85ffea")
(def pink "#ff87bd")

(defn taipei-101 [c x]
  ;; The spire, stepped crown and eight flared sections of the glass façade.
  (glow c x 34 32 "#57efe244" "#57efe200")
  (rect c cream x 7 1 11)
  (diamond c "#ff625f" x 7 1)
  (doseq [[y r] [[14 1] [17 3] [20 5] [68 8]]]
    (rect c night (- x r) y (inc (* 2 r)) 5)
    (rect c mint (- x r) y (inc (* 2 r)) 1))
  (doseq [i (range 8)]
    (let [y (+ 22 (* i 6))]
      (doseq [[dy r] [[0 9] [2 8] [4 7]]]
        (rect c night (- x r) (+ y dy) (inc (* 2 r)) 2)
        (rect c "#23777c" (+ x 1 (- r)) (+ y dy) r 2)
        (rect c "#34546b" (inc x) (+ y dy) (dec r) 2))
      (rect c mint (- x 9) y 19 1)
      (rect c "#b5fff0" x (inc y) 1 5)
      (doseq [dx [-6 -4 -2 2 4 6]]
        (rect c (if (zero? (pick (+ (* 13 i) dx) 3)) cream "#75bfc7")
              (+ x dx) (+ y 2) 1 2)))))

(defn skyline [c]
  (doseq [[y color] [[0 "#222754"] [14 "#323770"] [26 "#514888"]
                     [36 "#89609d"] [44 "#d07da5"] [50 "#ffab8c"]]]
    (rect c color 0 y 560 (- 98 y)))
  (doseq [i (range 56)]
    (rect c "#d4edff" (pick (* i 13) 560) (+ 6 (pick i 26)) 1 1))
  (oval c white 307 24 9 9)
  (glow c 307 24 31 "#ffefb89c" "#fff5c000")
  (doseq [x (range 560)]
    (let [ridge (+ 48 (* 7 (js/Math.sin (/ x 26))) (* 3 (js/Math.sin (/ x 7))))]
      (rect c "#534d80" x ridge 1 24)
      (rect c "#38446c" x (+ ridge 6 (pick x 3)) 1 24)))
  (doseq [[offset base color] [[0 39 "#3a3962"] [7 56 "#202c51"]]
          x (range offset 560 14)]
    (let [y (+ base (pick (+ x 1) 17))]
      (rect c color x y 14 (- 96 y))
      (rect c color (+ x 2) (- y 3) 8 3)
      (rect c (if (even? x) pink mint) (+ x 3) (- y 3) 4 1)
      (doseq [px (range (+ x 2) (+ x 13) 3) py (range (+ y 2) 94 4)]
        (rect c (nth [color color "#78afb9" "#ffa866" cream] (pick (+ (* px 19) py) 5))
              px py 2 2))))
  (taipei-101 c 263))

(defn metro [c tick]
  ;; The train passes behind the counter. The preview and reduced-motion
  ;; view use the first frame, with the cars visible in the left window.
  (let [front (- (mod (+ 280 (* tick 4)) 1260) 140)]
    (when (< 0 front 700)
      (.save c)
      (.beginPath c)
      (doseq [x [5 383]] (.rect c x 67 172 16))
      (.clip c)
      (doseq [i (range 3)]
        (let [x (- front 45 (* 46 i))]
          (box c night x 67 46 16)
          (box c "#d9e4e5" (inc x) 68 44 13)
          (rect c "#2877ae" (inc x) 76 44 3)
          (doseq [dx [2 10 18 26 34]]
            (box c night (+ x dx) 69 7 7)
            (rect c "#ffe7a8" (+ x dx 1) 70 5 4)
            (rect c "#ba8584" (+ x dx 3) 72 2 2))
          (doseq [dx [9 33]] (rect c "#627991" (+ x dx) 69 1 12))
          (when (zero? i)
            (rect c night (+ x 41) 69 4 6)
            (rect c white (+ x 41) 77 4 2))))
      (.restore c))))

(defn storefronts [c]
  ;; Vertical 臺北 sign and a bubble-tea shop across the tracks.
  (doseq [[x w color] [[136 26 pink] [400 23 mint]]]
    (box c night x 13 w 50)
    (box c color (inc x) 14 (- w 2) 48)
    (box c night (+ x 2) 15 (- w 4) 46)
    (glow c (+ x (quot w 2)) 38 38 (str color "55") (str color "00")))
  (sprite c 141 18 {\x pink}
          [".......xx......."
           ".xxxxxxxxxxxxxx."
           ".......xx......."
           "...xxxxxxxxxx..."
           "................"
           "...xxxxxxxxxx..."
           "...xx......xx..."
           "...xxxxxxxxxx..."
           "................"
           "xxxxxxxxxxxxxxxx"
           "xx............xx"
           "xx.xxxxxxxxxx.xx"
           ".....xx........."
           "....xx....xx...."
           "..xxxxxxxxxxx..."
           ".......xx...xx.."
           "...xxxxxxxxxx..."
           ".......xx......."
           ".......xx......."
           ".xxxxxxxxxxxxxx."])
  (sprite c 141 42 {\x pink}
          [".....xx..xx....."
           ".....xx..xx....."
           ".....xx..xx...xx"
           ".....xx..xx..xx."
           "xxxxxxx..xx.xx.."
           ".....xx..xxxx..."
           ".....xx..xxx...."
           ".....xx..xx....."
           ".....xx..xx....."
           ".....xx..xx....."
           "....xxx..xx....."
           "..xxxxx..xx....."
           "xxx..xx..xx...xx"
           "x....xx..xx...xx"
           ".....xx..xx...xx"
           ".....xx...xxxxx."])
  (line c pink 411 32 416 23 2)
  (rect c mint 403 31 17 2)
  (doseq [x [405 417]] (rect c mint x 34 1 16))
  (rect c mint 405 50 13 1)
  (rect c mint 406 38 11 1)
  (doseq [[x y] [[408 46] [411 43] [414 47]]] (diamond c pink x y 1)))

(defn windows [c]
  (skyline c)
  (storefronts c)
  (rect c night 0 83 560 5)
  (rect c "#778399" 0 83 560 2)
  (doseq [x [33 119 434 520]] (rect c night x 86 7 12))
  (rect c night 0 0 560 5)
  (rect c night 0 96 560 10)
  (rect c "#819bb2" 0 96 560 2)
  (rect c mint 0 102 560 1)
  (doseq [x [0 177 378 555]]
    (rect c night x 0 5 101)
    (rect c "#566289" (inc x) 5 1 90))
  (doseq [x [213 347]]
    (doseq [dx [-18 18]] (rect c night (+ x dx) 0 1 22))
    (box c night (- x 24) 20 49 5)
    (rect c white (- x 22) 24 45 2)
    (glow c x 29 27 "#ffbf6c66" "#ffbf6c00")))

(defn bubble-tea [c x y]
  (oval c "#28193066" x y 7 2)
  (line c night x (- y 9) (+ x 3) (- y 19) 2)
  (box c night (- x 5) (- y 13) 11 14)
  (rect c "#e59b64" (- x 4) (- y 11) 9 10)
  (rect c cream (- x 4) (- y 11) 9 3)
  (rect c white (- x 6) (- y 13) 13 2)
  (rect c "#ffedc9" (- x 3) (- y 9) 1 6)
  (doseq [[dx dy] [[-3 3] [0 4] [2 6] [3 3]]]
    (rect c night (+ x dx) (- y dy) 2 2)))

(defn floor [c]
  (rect c "#574e68" 0 0 560 360)
  (doseq [x (range 0 560 40) y (range 105 360 25)]
    (rect c (nth ["#847384" "#8a7887" "#807183"] (pick (+ x y) 3)) x y 39 24)
    (rect c "#c0a6a641" x y 39 1)
    (doseq [i (range 15)]
      (rect c (if (even? i) "#ffd9c435" "#342a483d")
            (+ x (pick (+ i y) 38)) (+ y (pick (+ x (* 3 i)) 24)) 2 1)))
  ;; Light from the shop signs spills onto the polished floor.
  (doseq [[x color] [[149 pink] [411 mint]]]
    (glow c x 101 110 (str color "66") (str color "00"))
    (doseq [i (range 60)]
      (let [dx (- (pick i 42) 21)]
        (rect c (str color "41") (+ x dx) (+ 106 (pick (* i 7) 86)) (+ 2 (pick dx 13)) 1))))
  (glow c 280 117 124 "#ffba7877" "#ffba7800"))

(defn counter [c]
  (room/bar c :taipei)
  (rect c night 189 87 182 23)
  (doseq [x (range 190 370 6)]
    (rect c "#205465" x 88 5 20)
    (rect c "#34808b" x 88 1 20))
  (rect c cream 189 87 182 1)
  (rect c mint 190 107 180 1)
  (box c night 263 89 34 16)
  (sprite c 270 90 {\x mint \s pink}
          ["......s..s..s......"
           ".....s..s..s......."
           "......s..s..s......"
           "..................."
           "...xxxxxxxxxxxxx..."
           "...xx.........xxxx."
           "...xx.........xx..x"
           "...xx.........xx..x"
           "....xx.......xxxxx."
           ".....xx.....xx....."
           "......xxxxxxx......"
           "..................."
           ".xxxxxxxxxxxxxxxxx."])
  (glow c 280 99 28 "#5cfff13a" "#5cfff100")
  (doseq [x [317 331]] (bubble-tea c x 81))
  (room/plant c 359 81 :small))

(defn banquette [c x y]
  (box c night x y 160 73)
  (doseq [i (range 8)]
    (let [px (+ x 2 (* i 19.5))]
      (box c "#27506a" px (+ y 2) 19 40)
      (rect c "#53a4a7" (+ px 2) (+ y 3) 15 2)
      (box c "#32657e" px (+ y 43) 19 21)))
  (rect c "#efaf75" x (+ y 67) 160 4)
  (doseq [[dx color] [[13 "#d97570"] [42 "#e9b271"] [119 "#529f94"]]]
    (box c night (+ x dx) (+ y 23) 26 23)
    (box c color (+ x dx 1) (+ y 24) 24 21)))

(defn background [c]
  (floor c)
  (windows c)
  (counter c)
  (doseq [[x y] [[136 148] [184 212]]]
    (room/round-table c x y :taipei)
    (bubble-tea c (+ x 5) (- y 14)))
  (doseq [x [0 510]]
    (box c night x 117 50 109)
    (rect c "#375071" (+ x 2) 119 46 104)
    (doseq [dx [12 36] y [134 172 212]] (room/plant c (+ x dx) y :large)))
  (doseq [x [0 400]] (banquette c x 241))
  (room/sleeping-cat c 109 231)
  (room/books c 412 242)
  (box c night 165 285 230 75)
  (rect c "#e9a364" 167 286 226 8)
  (rect c cream 167 286 226 2)
  (doseq [x [177 230 283 336]] (room/shelf c x 315))
  (room/plant c 186 287 :large)
  (room/books c 337 286)
  (bubble-tea c 309 286)
  (doseq [x (range 0 560 13)]
    (room/leaves c x (+ 339 (pick x 17)) 60 x [night "#183b3d" "#296058" "#6a9669"])))
