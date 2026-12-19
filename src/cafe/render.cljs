(ns cafe.render
  (:require [cafe.room :as room]
            [cafe.interior :as interior]
            [cafe.people :as people]
            [cafe.scenes.paris :as paris]
            [cafe.scenes.marrakech :as marrakech]
            [cafe.scenes.kyoto :as kyoto]
            [cafe.scenes.taipei :as taipei]
            [cafe.pixel :refer [ink dark white cream rect box oval pick]]))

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

(defn placed-players [{:keys [self] :as db} point]
  (mapv (fn [{:keys [id pos] :as player}]
          (assoc player :point (if (= id self) point (room/point pos))))
        (room/players db)))

(defn under-pointer [players [x y]]
  (some (fn [{:keys [point pos] :as player}]
          (let [[cx cy] (or point (room/point pos))]
            (when (and (<= (abs (- x cx)) (if (< y (- cy 34)) 22 11))
                       (<= (- cy 49) y (+ cy 3)))
              player)))
        (rseq players)))

(defn focus-label [player received now]
  (let [seconds (quot (room/focused player received now) 1000)]
    (str "Focused " (quot seconds 60) "m " (mod seconds 60) "s")))

;; Project the same animated coordinates as the sprites into the HTML overlay.
(defn nameplates [{:keys [self received]} players {:keys [w h left]} hover now]
  (let [hovered (when (and self received (:point hover))
                  (under-pointer players (:point hover)))]
    (vec (for [{:keys [id name point] :as player} players
               :let [[x y] point]
               :when (<= left x (+ left w))]
           {:id id :name name :me? (= id self)
            :x (* 100 (/ (- x left) w))
            :bottom (* 100 (/ (+ (- h y) 36) h))
            :focus (when (and hovered (= id (:id hovered)))
                     (focus-label player received now))}))))

(defn atmosphere [c tick]
  (doseq [[x y] [[263 74] [125 131] [173 195] [437 168]] i (range 3)]
    (let [t (mod (+ tick (* 4 i)) 13)]
      (rect c "#fffcd6a0" (+ x (pick (quot t 3) 3)) (- y t) 1 2)))
  (doseq [i (range 27)]
    (rect c "#fffabe99" (+ 50 (pick i 460)) (+ 53 (mod (+ (pick i 145) (quot tick 4)) 145)) 1 1)))

(defn room-details [c theme tick]
  (when (= theme :taipei) (taipei/metro c tick))
  (doseq [p room/seats]
    (let [[px py] (room/point p)] (chair c px py theme)))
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

(defn scene [c {:keys [pos path facing theme self] :as db} players hover tick]
  (let [occupied (room/occupied db)
        nearby (room/nearby pos occupied)]
    (room-details c theme tick)
    (doseq [p path]
      (let [[px py] (room/point p)] (box c "#fff5c9b0" (- px 1) (- py 1) 3 3)))
    (when-not (room/seats pos)
      (doseq [p room/seats :when (not (occupied p))]
        (let [[px py] (room/point p)]
          (marker c px py (or (= p (:seat hover)) (= p nearby))))))
    (doseq [{:keys [id pos avatar point]} players
            :let [[x y] point
                  seated? (room/seats pos)]]
      (people/character c (keyword avatar) x y
                        (cond
                          (and seated? (zero? (second pos))) [0 -1]
                          (or seated? (not= id self) (= point (room/point pos))) [0 0]
                          :else (or facing [0 0]))
                        seated? tick))
    (atmosphere c tick)))

(defn animate! [canvas state hover labels]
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
                      image [theme w h left point @hover tick (:path db) (:avatar db)
                             (:self db) (:members db) (:received db) (when @hover (quot now 1000))]]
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
                    (let [players (placed-players db point)
                          tags (nameplates db players {:w w :h h :left left} @hover (js/Date.now))]
                      (scene c db players @hover tick)
                      (when-not (= tags @labels) (reset! labels tags))))))
              (reset! frame (js/requestAnimationFrame draw)))]
      (draw (js/performance.now))
      #(js/cancelAnimationFrame @frame))))
