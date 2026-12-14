(ns cafe.render
  (:require [cafe.room :as room]
            [cafe.interior :as interior]
            [cafe.people :as people]
            [cafe.scenes.paris :as paris]
            [cafe.scenes.marrakech :as marrakech]
            [cafe.scenes.kyoto :as kyoto]
            [cafe.scenes.taipei :as taipei]
            [cafe.pixel :refer [ink dark white cream
                               rect box oval pick sprite]]))

(def backgrounds {:traditional interior/background :paris paris/background
                  :marrakech marrakech/background :kyoto kyoto/background
                  :taipei taipei/background})

(defn clamp-left [width left]
  (min (- 560 width) (max 0 (js/Math.round left))))

(defn viewport [w h [x _]]
  (let [height (min 360 (max (if (<= h 540) 310 272) (js/Math.round (* 480 (/ h w)))))
        width (min 560 (js/Math.round (* height (/ w h))))]
    {:w width :h height
     :left (if (>= width 448)
             (quot (- 560 width) 2)
             (clamp-left width (- x (quot width 2))))}))

(defn camera-left [canvas] (- (.. canvas (getContext "2d") (getTransform) -e)))

(defn world-point [canvas event]
  (let [bounds (.getBoundingClientRect canvas)]
    [(+ (camera-left canvas)
        (* (.-width canvas) (/ (- (.-clientX event) (.-left bounds)) (.-width bounds))))
     (* (.-height canvas) (/ (- (.-clientY event) (.-top bounds)) (.-height bounds)))]))

(defn target [canvas event]
  (let [[x y] (world-point canvas event)
        radius (max 11 (min 16 (* 22 (/ (.-width canvas) (.-clientWidth canvas)))))]
    (or (some (fn [pos]
                (let [[cx cy] (room/point pos)]
                  (when (and (< (abs (- cx x)) radius) (<= (- cy 41) y (+ cy 4)))
                    pos)))
              room/seats)
        (room/tile x y))))

(defn chair [c x y theme]
  (let [{:keys [edge top rim fabric piping]} (interior/finishes theme)]
    (oval c "#52253177" x y 12 4)
    (doseq [i [-8 5]]
      (rect c ink (+ x i) (- y 18) 4 19)
      (rect c edge (+ x i 1) (- y 18) 1 18))
    (box c ink (- x 10) (- y 21) 20 10)
    (box c top (- x 8) (- y 20) 16 7)
    (rect c rim (- x 7) (- y 19) 14 1)
    (rect c edge (- x 8) (- y 15) 16 2)
    (box c ink (- x 10) (- y 11) 20 10)
    (box c fabric (- x 8) (- y 10) 16 7)
    (rect c piping (- x 7) (- y 10) 14 2)
    (rect c top (- x 8) (- y 4) 16 1)))

(defn marker [c x y hover?]
  (let [fill (if hover? "#357057" white)
        plus (if hover? white "#285849")]
    (box c ink (- x 7) (- y 37) 15 14)
    (rect c ink (- x 2) (- y 24) 5 2)
    (rect c ink (dec x) (- y 22) 3 1)
    (box c fill (- x 6) (- y 36) 13 11)
    (rect c fill (dec x) (- y 25) 3 2)
    (rect c plus (- x 3) (- y 31) 7 2)
    (rect c plus (dec x) (- y 34) 2 8)))

(defn label [c x y]
  (box c ink (- x 13) (- y 46) 26 13)
  (rect c ink (- x 3) (- y 33) 6 1)
  (rect c ink (- x 2) (- y 32) 4 1)
  (rect c ink (dec x) (- y 31) 2 1)
  (sprite c (- x 8) (- y 43) {\x white}
          ["x...x..........."
           "x...x..........."
           ".x.x...xxx.x..x."
           "..x...x..x.x..x."
           "..x...x..x.x..x."
           "..x...x..x.x..x."
           "..x....xxx..xxx."]))

(defn atmosphere [c tick]
  (doseq [[x y] [[263 74] [125 131] [173 195] [437 168]] i (range 3)]
    (let [t (mod (+ tick (* 4 i)) 13)]
      (rect c "#fffcd6a0" (+ x (pick (quot t 3) 3)) (- y t) 1 2)))
  (doseq [i (range 27)]
    (rect c "#fffabe99" (+ 50 (pick i 460)) (+ 53 (mod (+ (pick i 145) (quot tick 4)) 145)) 1 1)))

(defn room-details [c theme tick]
  (when (= theme :taipei) (taipei/metro c tick))
  (doseq [p (concat room/seats (keys room/regulars))]
    (let [[px py] (room/point p)] (chair c px py theme)))
  (doseq [[p who] room/regulars]
    (let [[px py] (room/point p)]
      (people/character c who px py
                        (case who :reader [1 0] :student [0 -1] [0 0]) true tick)))
  (interior/communal c theme)
  (let [py (+ 137 (if (< (mod tick 67) 6) 1 0))]
    (box c dark 109 py 12 7)
    (rect c cream 110 py 5 6)
    (rect c white 116 py 4 6)))

(defn preview! [canvas theme]
  (let [c (.getContext canvas "2d")]
    (.setTransform c 1 0 0 1 (- (quot (.-width canvas) 2) 280) 0)
    ((backgrounds theme) c)
    (room-details c theme 1)))

(defn scene [c {:keys [pos path facing theme]} [x y] hover tick]
  (let [seated? (room/seats pos)]
    (room-details c theme tick)
    (doseq [p path]
      (let [[px py] (room/point p)] (box c "#fff5c9b0" (- px 1) (- py 1) 3 3)))
    (when-not seated?
      (doseq [p room/seats]
        (let [[px py] (room/point p)]
          (marker c px py (or (= p hover) (= p (room/nearby pos)))))))
    (people/character c :you x y
                      (cond
                        (and seated? (zero? (second pos))) [0 -1]
                        (or seated? (= [x y] (room/point pos))) [0 0]
                        :else facing)
                      seated? tick)
    (when-not seated? (label c x y))
    (atmosphere c tick)))

(defn animate! [canvas state hover]
  (let [c (.getContext canvas "2d")
        bg (js/document.createElement "canvas")
        reduced (.matchMedia js/window "(prefers-reduced-motion: reduce)")
        frame (atom nil)
        painted (atom nil)
        last-draw (atom -1000)
        coords (atom (room/point (:pos @state)))]
    (set! (.-width bg) 560)
    (set! (.-height bg) 360)
    (letfn [(draw [now]
              (when (> (- now @last-draw) 32)
                (let [db @state
                      dest (room/point (:pos db))
                      snap? (or (.-matches reduced) (> (- now @last-draw) 150))
                      point (if snap? dest
                                (mapv (fn [a b] (+ a (max -6 (min 6 (- b a))))) @coords dest))
                      {:keys [w h] follow :left} (viewport (max 1 (.-clientWidth canvas))
                                                          (max 1 (.-clientHeight canvas)) point)
                      left (if (and (< w 448) (:pan db))
                             (clamp-left w (:pan db)) follow)
                      tick (if (.-matches reduced) 0 (quot now 135))
                      theme (:theme db)
                      image [theme w h left point @hover tick (:path db)]]
                  (reset! last-draw now)
                  (reset! coords point)
                  (when-not (= image @painted)
                    (when (not= theme (first @painted))
                      ((backgrounds theme) (.getContext bg "2d")))
                    (reset! painted image)
                    (when-not (= w (.-width canvas)) (set! (.-width canvas) w))
                    (when-not (= h (.-height canvas)) (set! (.-height canvas) h))
                    (.setTransform c 1 0 0 1 (- left) 0)
                    (.drawImage c bg 0 0)
                    (scene c db point @hover tick))))
              (reset! frame (js/requestAnimationFrame draw)))]
      (draw (js/performance.now))
      #(js/cancelAnimationFrame @frame))))
