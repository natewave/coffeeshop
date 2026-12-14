(ns cafe.interior
  (:require [cafe.pixel :refer [ink dark wood oak light cream white pine leaf
                               rect oval box sprite pick glow]]
            [cafe.people :as people]))

(defn boards [c]
  (rect c dark 0 0 560 360)
  (doseq [row (range 25) i (range 10)]
    (let [n (+ i (* 10 row))
          x (+ -80 (* 75 i) (pick (+ 200 row) 74))
          y (+ 92 (* 11 row))
          tone (nth ["#bd673b" "#c77140" "#cc7842" "#b96138" "#d8834b"] (pick n 5))]
      (rect c "#8e4833" x y 75 11)
      (rect c tone x (inc y) 74 10)
      (rect c "#f9ac5b88" (inc x) (inc y) 72 1)
      (rect c "#7d382654" (inc x) (+ y 10) 72 1)
      (doseq [j (range 8)]
        (let [s (+ (* n 13) j)]
          (rect c (if (even? j) "#fcb75e66" "#953f2966")
                (+ x 2 (pick s 53)) (+ y 2 (pick (* 17 s) 8))
                (+ 2 (pick (+ s 21) 18)) 1)))
      (when (zero? (mod n 3))
        (rect c wood (+ x 2) (+ y 5) 1 2)
        (rect c wood (+ x 71) (+ y 5) 1 2))))
  (rect c "#57202d70" 0 90 560 27)
  (rect c "#58273233" 0 117 560 6)
  (doseq [x [63 93 123 153 383 413 443 473] y (range 104)]
    (when (or (< y 65) (< 68 y))
      (rect c (if (< y 65) "#ffdc7260" "#ffdc723d")
            (+ x (quot y 2)) (+ 107 y) 26 1))))

(defn leaves [c x y size seed palette]
  (doseq [i (range size)]
    (let [k (+ seed (* i 13))
          dx (- (pick k 21) 10)
          dy (- (pick (* k 11) 11) 5)
          color (nth palette (min 3 (+ (pick (inc k) 2) (quot (- 5 dy) 4))))]
      (box c color (+ x dx -2) (+ y dy) (+ 3 (pick k 4)) 4))))

(def foliage [pine "#315b3a" "#61913c" "#a2ba47"])

(defn plant [c x y size]
  (let [u (if (= size :small) 4 9)
        h (if (= size :small) 6 14)]
    (oval c "#45212a66" x y (+ 2 u) (quot u 2))
    (box c ink (- x u) (- y h) (* 2 u) h)
    (box c "#aa5034" (- x u -1) (inc (- y h)) (- (* 2 u) 2) (- h 2))
    (rect c "#ee8950" (- x u -2) (inc (- y h)) (- u 1) (- h 2))
    (rect c ink (dec (- x u)) (- y h) (+ 2 (* u 2)) 3)
    (rect c light (- x u) (inc (- y h)) (* u 2) 1)
    (when (= size :large)
      (doseq [i (range 18)]
        (let [dx (- (pick (+ x i) 27) 13)
              len (+ 8 (pick (+ i y) 20))]
          (doseq [j (range len)]
            (rect c pine (+ x (* dx (/ j len))) (- y h j) 2 2))
          (leaves c (+ x dx) (- y h len) 12 (+ x i) foliage))))
    (doseq [i (range 13)]
      (let [dx (- (pick (+ i x) 12) 6)
            dy (+ 2 (pick (+ i y) 6))]
        (box c (nth foliage (mod i 4)) (+ x dx -1) (- y h dy) 4 5)))))

(defn vine [c x y len]
  (doseq [j (range len)]
    (rect c pine (+ x (quot j 9)) (+ y j) 1 2)
    (when (zero? (mod j 3))
      (let [s (+ x (quot j 9) (if (even? j) -4 0))]
        (box c pine s (+ y j) 5 5)
        (rect c (if (even? j) leaf "#7ca53b") (inc s) (+ y j) 3 3)))))

(defn window [c x]
  (box c ink (- x 6) 12 140 87)
  (rect c wood (- x 4) 13 136 81)
  (rect c "#ffcf76" (- x 2) 15 132 78)
  (rect c "#9ed9d5" x 16 128 73)
  (rect c "#ffecac" x 46 128 43)
  (doseq [i (range 11)]
    (let [px (+ x (pick (+ i x) 106))
          py (+ 28 (pick (+ x (* i 2)) 15))]
      (box c white px py 18 4)
      (box c white (+ px 4) (- py 3) 8 5)))
  (doseq [i (range 6)]
    (let [px (+ x (* i 21))
          py (+ 48 (pick (+ x i) 15))]
      (rect c "#ffc480" px py 20 (- 87 py))
      (rect c "#dc8855" px py 21 3)
      (doseq [dx [3 12]]
        (rect c "#b77c58" (+ px dx) (+ py 6) 5 9)
        (rect c "#ffdd85" (+ px dx) (+ py 6) 2 8))))
  (doseq [i (range 16)]
    (let [px (+ x 7 (* 8 i))
          py (+ 69 (pick (+ i x) 12) (if (or (< i 3) (> i 12)) -17 0))]
      (leaves c px py 50 px ["#739c47" "#9bb54c" "#c1cb57" "#fff486"])
      (leaves c px 81 35 i ["#567d45" "#84a541" "#b3c249" "#e4db52"])))
  (doseq [i [0 31 63 95 125]]
    (rect c dark (+ x i) 16 4 74)
    (rect c oak (+ x i 2) 16 1 74))
  (rect c dark x 39 128 4)
  (rect c oak x 42 128 1)
  (rect c ink (- x 5) 88 139 10)
  (rect c light (- x 5) 88 139 3)
  (rect c wood (- x 5) 91 139 4)
  (glow c (+ x 55) 63 77 "#fff29d66" "#ffe69900")
  (doseq [dx [3 11 18 105 117 122]]
    (vine c (+ x dx) 12 (+ 10 (pick (+ x dx) 31))))
  (doseq [dx [6 23 105 120]] (leaves c (+ x dx) 13 40 dx foliage)))

(defn cup [c x y]
  (oval c dark x y 6 2)
  (oval c cream x (dec y) 5 1)
  (box c white (+ x 2) (- y 6) 4 4)
  (rect c wood (+ x 3) (- y 5) 2 2)
  (box c dark (- x 4) (- y 7) 8 7)
  (box c white (- x 3) (- y 7) 6 6)
  (rect c "#da9a6a" (+ x 1) (- y 5) 2 4)
  (rect c "#894325" (- x 2) (- y 6) 4 1))

(defn pendant [c x y]
  (rect c ink (dec x) 0 2 y)
  (glow c x y 32 "#ffbc4c99" "#ff802200")
  (box c ink (- x 3) (- y 10) 6 7)
  (rect c oak (dec x) (- y 9) 2 4)
  (oval c white x (inc y) 4 4)
  (doseq [i (range 8)]
    (let [w (+ 4 i)]
      (rect c ink (- x w) (+ y -7 i) (inc (* w 2)) 1)
      (rect c "#376054" (- x w -2) (+ y -7 i) (dec w) 1)
      (rect c "#718248" (- x w -2) (+ y -7 i) 2 1)))
  (rect c ink (- x 12) y 25 3)
  (rect c light (- x 10) (+ y 2) 21 1)
  (glow c x (+ y 5) 17 "#ffdb4988" "#ffab1900"))

(defn shelf [c x y]
  (rect c "#351e27aa" x y 51 6)
  (rect c oak x y 51 2)
  (doseq [i (range 5)]
    (let [px (+ x 2 (* 10 i))
          h (+ 8 (pick (+ i y) 6))]
      (box c ink px (- y h) 8 h)
      (rect c (nth [wood "#985339" "#457064" "#d5813e" "#985339"] i)
            (inc px) (inc (- y h)) 6 (- h 2))
      (rect c cream (+ px 1) (- y 7) 5 4)
      (rect c dark (+ px 2) (- y 6) 3 1)
      (rect c light (+ px 1) (- y h) 6 1))))

(defn chalkboard [c]
  (box c ink 249 4 62 51)
  (rect c oak 251 6 58 47)
  (rect c "#263c37" 252 7 56 45)
  (rect c "#406052" 252 7 56 13)
  (rect c oak 252 20 56 1)
  (doseq [x [255 304]]
    (rect c light (dec x) 13 3 1)
    (rect c light x 12 1 3))
  ;; Re:nizar
  (sprite c 260 10 {\x cream}
          ["xxxx. ..... . ..... .x. ..... ..... ...."
           "x...x ..... . ..... ... ..... ..... ...."
           "x...x .xxx. x x.xx. xx. xxxxx .xxx. x.xx"
           "xxxx. x...x . xx..x .x. ...x. ....x xx.."
           "x.x.. xxxxx . x...x .x. ..x.. .xxxx x..."
           "x..x. x.... x x...x .x. .x... x...x x..."
           "x...x .xxxx . x...x xxx xxxxx .xxxx x..."])
  ;; COFFEE
  (sprite c 263 24 {\x cream}
          ["xxx..xxx..xxxx.xxxx.xxxx.xxxx"
           "x....x.x..x....x....x....x..."
           "x....x.x..xxx..xxx..xxx..xxx."
           "x....x.x..x....x....x....x..."
           "xxx..xxx..x....x....xxxx.xxxx"])
  (doseq [i (range 4)]
    (let [py (+ 33 (* i 5))]
      (doseq [j (range (+ 4 (pick i 5)))]
        (rect c "#e9c990" (+ 257 (* j 3)) py 2 (inc (pick (+ i j) 2))))
      (doseq [x (range 282 296 3)] (rect c "#adab77" x (inc py) 1 1))
      (rect c white 299 py 2 2)
      (rect c cream 302 py 2 2))))

(defn machine [c x]
  (doseq [i (range 4)] (cup c (+ x 5 (* i 9)) 61))
  (box c ink x 60 40 23)
  (box c "#617473" (+ x 1) 61 38 20)
  (rect c "#cad1ac" (+ x 2) 61 36 7)
  (rect c white (+ x 3) 61 28 1)
  (rect c ink (+ x 4) 69 32 10)
  (doseq [dx [6 21]]
    (rect c pine (+ x dx) 63 9 4)
    (rect c light (+ x dx 1) 64 2 2)
    (rect c white (+ x dx 5) 64 2 2)
    (rect c cream (+ x dx 2) 69 5 3)
    (rect c ink (+ x dx 6) 70 7 2)
    (cup c (+ x dx 4) 80))
  (rect c "#a8b3a1" (+ x 2) 80 35 1))

(def finishes
  {:traditional {:edge wood :top "#e69046" :grain "#ca703b" :rim light
                 :fabric "#386056" :piping "#69915f"}
   :paris {:edge "#874235" :top "#fff1d4" :grain "#debea0" :rim "#e5ab5c"
           :fabric "#922f40" :piping "#de6661"}
   :marrakech {:edge "#693542" :top "#b96039" :grain "#913e32" :rim "#f8bd57"
               :fabric "#126467" :piping "#5abb9e"}
   :kyoto {:edge "#775044" :top "#e5bc89" :grain "#c89669" :rim "#ffdda3"
           :fabric "#475874" :piping "#9bb6b1"}
   :jiufen {:edge "#582938" :top "#be603b" :grain "#943738" :rim "#ffb65e"
            :fabric "#225557" :piping "#68ab8e"}})

(defn bar [c theme]
  (let [{:keys [edge top grain rim]} (finishes theme)]
    (rect c ink 189 69 182 12)
    (rect c rim 189 69 182 2)
    (people/character c :barista 280 86 [0 0] false 0)
    (box c "#40233955" 185 95 194 22)
    (box c ink 187 78 186 34)
    (rect c edge 189 85 182 25)
    (box c ink 183 75 194 13)
    (rect c top 185 76 190 7)
    (rect c rim 185 82 190 2)
    (rect c grain 185 84 190 2)
    (machine c 211)
    (cup c 263 82)
    (cup c 294 82)))

(defn counter [c]
  (rect c "#703328" 186 13 188 83)
  (doseq [x (range 187 374 8)]
    (rect c "#8d4530" x 15 7 68))
  (chalkboard c)
  (doseq [x [193 316]]
    (shelf c x 37)
    (shelf c x 55))
  (doseq [x [186 206 338 363]] (vine c x 8 (+ 10 (pick x 32))))
  (bar c :traditional)
  (doseq [x (range 191 368 6)]
    (rect c "#ad5730" x 88 4 19)
    (rect c "#d97a40" x 88 1 18))
  (rect c dark 190 88 180 3)
  (rect c "#602d28" 190 107 180 3)
  (plant c 195 81 :small)
  (doseq [x [313 331]]
    (box c ink (- x 7) 77 15 5)
    (box c "#a45a37" (- x 4) 70 9 9)
    (rect c "#fbd88c" (- x 3) 71 5 4)
    (doseq [i (range 6)]
      (rect c white (+ x -6 i) (+ 65 i) (- 13 (* i 2)) 1))
    (rect c dark (- x 5) 65 11 1))
  (plant c 361 82 :small)
  (doseq [x [228 332]] (pendant c x 47)))

(defn rug [c x y w h]
  (rect c "#803f31" x y w h)
  (rect c "#a64432" (+ x 1) (+ y 1) (- w 2) (- h 2))
  (doseq [dy [3 (- h 5)]]
    (rect c "#ed9653" (+ x 3) (+ y dy) (- w 6) 2)
    (doseq [dx (range 7 (- w 4) 9)]
      (rect c cream (+ x dx) (+ y dy) 2 2)))
  (doseq [dx [3 (- w 5)]]
    (rect c "#ed9653" (+ x dx) (+ y 3) 2 (- h 6)))
  (doseq [dx (range 10 (- w 6) 12) dy (range 10 (- h 7) 9)]
    (rect c "#c35837" (+ x dx) (+ y dy) 5 2)
    (rect c "#c35837" (+ x dx 2) (+ y dy -1) 1 4)))

(defn round-table [c x y theme]
  (oval c "#48212a77" (+ x 3) (+ y 2) 23 8)
  (oval c ink x y 10 4)
  (oval c dark x (dec y) 8 3)
  (rect c ink (- x 3) (- y 14) 7 14)
  (rect c wood (- x 1) (- y 14) 2 13)
  (let [{:keys [edge top grain rim]} (finishes theme)]
    (doseq [[dy w h color] [[-10 23 12 ink] [-11 22 11 edge] [-14 23 11 ink]
                            [-14 21 10 rim] [-14 20 9 top]]]
      (oval c color x (+ y dy) w h))
    (doseq [i (range 12)]
      (rect c (if (even? i) rim grain)
            (+ x -14 (pick (+ i x) 22)) (+ y -20 (pick (+ i y) 12)) 6 1)))
  (when (= theme :traditional) (plant c x (- y 16) :small))
  (cup c (- x 11) (- y 9)))

(defn communal [c theme]
  (box c "#43242688" 339 168 108 30)
  (doseq [x [346 432]]
    (rect c ink x 165 7 29)
    (rect c wood (+ x 1) 165 3 27))
  (box c ink 337 148 110 38)
  (let [{:keys [edge top grain rim]} (finishes theme)]
    (rect c edge 339 150 106 34)
    (doseq [y (range 150 180 6)]
      (rect c top 339 y 106 5)
      (rect c rim 340 y 104 1)
      (doseq [i (range 7)] (rect c grain (+ 340 (pick (+ y i) 94)) (+ y 3) 8 1)))
    (rect c rim 339 179 106 2))
  (plant c 392 166 :small)
  (cup c 375 159)
  (cup c 437 175)
  (box c ink 348 146 22 14)
  (rect c "#a2a6a1" 349 147 20 11)
  (rect c white 357 151 4 3)
  (rect c "#755453" 347 159 24 2)
  (rect c dark 405 166 21 11)
  (rect c white 406 165 19 11)
  (doseq [i (range 3) x [407 417]]
    (rect c "#d28d60" x (+ 167 (* 3 i)) 7 1)))

(defn books [c x y]
  (doseq [[i color] (map-indexed vector ["#406452" "#ae4630" "#e59739"])]
    (let [px (+ x (pick i 5)) py (- y (* 5 i))]
      (box c ink px py 23 7)
      (rect c color (inc px) (inc py) 21 5)
      (rect c cream (+ px 5) (+ py 2) 16 3)
      (rect c "#c48457" (+ px 6) (+ py 3) 12 1))))

(defn sleeping-cat [c x y]
  (oval c "#54263688" (+ x 16) (+ y 14) 19 4)
  (sprite c x y {\# ink \o "#df7b37" \d "#9f4428" \w cream \l light}
          ["..................#.........#.."
           ".................#o#.......#o#."
           "......########...#oo#######oo#."
           "....##llldlldl###olloodoodollo#"
           "...#ooolldlldllo#olllodoodollo#"
           "..#ooooodooooddo#oollllllllloo#"
           ".#ooooooddoooddo#olllllllllllo#"
           ".#odooooooooddoo#ol##lllwll##l#"
           "#ooddooooooooooo#llwwww#wwwwll#"
           "#odddooooooooooo#wwwwwwwwwwwww#"
           "#ddoo#########oo##wwwwwwwwwww#."
           "#doo#ollllllll##od###########.."
           ".#ddooooooooooll####ww##ww#...."
           "..##ddoooooooodd#..#######....."
           "....############..............."]))

(defn foreground [c]
  (doseq [x [0 400]]
    (box c ink x 244 160 116)
    (doseq [y (range 247 360 9)]
      (rect c wood (+ x 2) y 156 8)
      (rect c oak (+ x 2) y 156 2))
    (doseq [dx [21 74 125]] (plant c (+ x dx) 305 :large)))
  (doseq [x [3 30 58 78 476 499 514 535 556]]
    (plant c x (+ 244 (pick x 23)) :large))
  (books c 92 256)
  (sleeping-cat c 120 238)
  (books c 439 258)
  (plant c 416 252 :large)
  (cup c 435 262)
  ;; The lower shelf enters view on taller screens.
  (box c ink 169 287 222 73)
  (rect c dark 171 290 218 70)
  (rect c oak 171 289 218 3)
  (doseq [x [182 234 286 338]] (shelf c x 308))
  (doseq [x [175 210 351 383]] (plant c x 294 :large))
  (books c 236 290)
  (cup c 275 289)
  (sleeping-cat c 301 276)
  (doseq [x (range 0 560 13)]
    (leaves c x (+ 330 (pick x 18)) 60 x foliage)))

(defn background [c]
  (boards c)
  (rect c ink 0 0 560 106)
  (doseq [x (range 0 560 9)]
    (rect c wood x 14 8 86)
    (rect c "#ba6337" x 14 1 86))
  (rect c dark 0 98 560 6)
  (rect c oak 0 97 560 2)
  (window c 48)
  (window c 384)
  (rect c ink 0 0 560 14)
  (rect c dark 0 4 560 7)
  (rect c wood 0 9 560 1)
  (doseq [x [36 178 373 516]]
    (rect c ink x 0 11 106)
    (rect c wood (+ x 2) 0 6 103)
    (rect c oak (+ x 2) 0 1 103))
  (counter c)
  (doseq [x [0 528] y (range 18 104 20)] (shelf c x y))
  (doseq [x [146 414]] (pendant c x 36))
  (doseq [x [14 37 58 503 523 546]] (plant c x (+ 119 (pick x 12)) :large))
  (doseq [x [89 161 402 469]] (plant c x 91 :small))
  (rug c 114 179 136 50)
  (rug c 324 128 136 96)
  (round-table c 136 148 :traditional)
  (round-table c 184 212 :traditional)
  (doseq [x [8 24 40 520 536 552] y [170 196 212]]
    (plant c x y :large))
  (foreground c)
  (doseq [x [0 560]]
    (glow c x 184 112 "#2d162654" "#2d162600")))
