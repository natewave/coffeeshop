(ns cafe.people
  (:require [cafe.pixel :refer [ink white cream rect oval box sprite]]))

(def costumes
  ;; Hair shadow, hair, highlights, skin, cheek, shirt, sleeve, trim
  {:you     ["#502922" "#85402a" "#b45b30" "#ffc58b" "#f4885c" "#428272" "#285451" "#8cc48e"]
   :barista ["#40222b" "#643332" "#9e5340" "#e89b62" "#ba5741" "#fff1c8" "#d59761" "#48705b"]
   :reader  ["#953c25" "#cd592b" "#fc9542" "#ffce97" "#ed8456" "#e59635" "#ae5624" "#ffdb67"]
   :sipper  ["#302330" "#503348" "#81505a" "#cd794f" "#b54f37" "#b87681" "#793e59" "#fda886"]
   :writer  ["#35222b" "#492e31" "#74443b" "#ffb477" "#d76e4c" "#648ca0" "#36455b" "#95d1c4"]
   :student ["#9e4c2e" "#e88d35" "#ffcf66" "#ffcd91" "#ed7d50" "#b5573b" "#793943" "#ff995d"]})

(def head
  ["......########......"
   "....##hhhhhhhh##...."
   "...#hhhlllhhhhhh#..."
   "..#hhllhhhhhllhhh#.."
   ".#dhhhhhhhhhhhhhhd#."
   ".#dhhhhhhhdhhhhhhh#."
   ".#dhhhdhhdsshdshhd#."
   ".#ddhdshdsssssshdd#."
   "..#ddssssssssssdd#.."
   ".#s#ssssssssssss#s#."
   ".#sss##ssssss##sss#."
   "..#ss##ssssss##ss#.."
   "...#srrssssssrrs#..."
   "....#ssssssssss#...."
   ".....##ssssss##....."
   ".......######......."])

(def jacket
  ["...##tt######tt##..."
   "..#ttttbbssbbtttt#.."
   "..#bbbbbtbbtbbbbb#.."
   ".#abbabbtbbtbbabba#."
   ".#abbabbbbbbbbabba#."
   ".#abbabaaaaaababba#."
   ".#aaaabbbbbbbbaaaa#."
   ".#sss#aaaaaaaa#sss#."
   "..###p########p###.."
   "....#pppp##pppp#...."])

(defn character [c who x feet face seated? tick]
  (let [[d h l s r b a t] (costumes who)
        palette {\# ink \d d \h h \l l \s s \r r \b b \a a \t t \p "#394053"}
        back? (= [0 -1] face)
        side (first face)
        y (- feet (if seated? 25 29))
        blink? (= 0 (mod (+ tick x) 46))
        bob (if (and seated? (< (mod (+ tick x) 36) 12)) 1 0)
        top (- y bob)]
    (when-not seated? (oval c "#50232b66" x feet 12 3))
    (doseq [i [-1 1]]
      (let [shoe (+ x (* i 4) -4)
            py (- feet (if (and (not seated?) (not= [0 0] face)
                                 (= i (if (even? tick) -1 1))) 6 4))]
        (box c ink shoe (- py 3) 8 8)
        (rect c "#444056" (+ shoe 1) (- py 3) 6 4)
        (rect c cream (inc shoe) (+ py 2) 6 1)))
    (when (= who :reader)
      (box c ink (- x 11) (+ top 6) 20 15)
      (box c d (- x 10) (+ top 6) 18 14))
    (sprite c (- x 10) (+ y 14) palette jacket)
    (when (= who :barista)
      (rect c "#375446" (- x 5) (+ y 18) 10 6))
    (sprite c (+ x -10 side) top palette head)
    (cond
      back? (do (box c d (- x 8) (+ top 5) 16 10)
                (box c h (- x 7) (+ top 3) 14 9)
                (rect c t (- x 6) (+ y 15) 12 2))
      blink? (doseq [i [-5 3]] (rect c s (+ x side i) (+ top 10) 2 1)))
    (case who
      :you (do
             (box c ink (- x 4) (- top 2) 6 3)
             (rect c h (- x 3) (dec top) 5 3)
             (rect c l (- x 3) top 2 1)
             (when-not back? (rect c d (dec x) (+ top 13) 2 1)))
      :student (do
                 (rect c ink (- x 9) (+ top 6) 18 2)
                 (doseq [dx [-10 6]]
                   (box c ink (+ x dx) (+ top 6) 5 8)
                   (box c "#718b96" (+ x dx 1) (+ top 7) 3 5)))
      :sipper (do (box c ink (+ x 3) (- top 4) 8 9)
                  (box c h (+ x 4) (- top 3) 6 6)
                  (rect c t (+ x 4) (+ top 2) 6 1))
      :writer (doseq [dx [-7 1]]
                (box c ink (+ x dx) (+ top 9) 6 5)
                (rect c s (+ x dx 1) (+ top 10) 4 3)
                (rect c ink (+ x dx 2) (+ top 10) 1 2)
                (rect c ink (dec x) (+ top 10) 2 1))
      :barista (do (box c ink (- x 9) (dec top) 18 7)
                   (box c "#356052" (- x 8) top 16 5)
                   (rect c "#709761" (- x 5) top 10 1)
                   (rect c ink (- x 8) (+ top 5) 18 1))
      nil)
    (when (= who :sipper)
      (let [py (+ y (if (< (mod tick 56) 11) 13 18))]
        (box c ink (- x 9) py 8 6)
        (rect c white (- x 8) (inc py) 6 4)
        (rect c s (- x 5) (+ py 3) 3 2)))
    (when (= who :writer)
      (rect c s (- x 7) (+ y 19 (mod tick 2)) 4 3))))
