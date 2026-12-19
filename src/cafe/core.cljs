(ns cafe.core
  (:require [clojure.string :as str]
            [reagent.dom.client :as dom]
            [re-frame.core :as rf]
            [re-frame.db :refer [app-db]]
            [cafe.audio :as audio]
            [cafe.events]
            [cafe.network :as net]
            [cafe.views :as views]))

(defonce root (delay (dom/create-root (.getElementById js/document "app"))))
(defonce cleanup (atom nil))

(def directions {"w" [0 -1] "arrowup" [0 -1] "s" [0 1] "arrowdown" [0 1]
                 "a" [-1 0] "arrowleft" [-1 0] "d" [1 0] "arrowright" [1 0]})

(defn inputs! []
  (let [held (atom nil)
        down (fn [e]
               (when-not (or (:dialog @app-db) (.-metaKey e) (.-altKey e) (.-ctrlKey e))
                 (let [key (str/lower-case (.-key e))]
                   (when (or (directions key) (= key "e"))
                     (.preventDefault e)
                     (when-not (.-repeat e)
                       (if (= key "e")
                         (do (reset! held nil) (rf/dispatch [:interact]))
                         (do (reset! held [key (js/Date.now)])
                             (rf/dispatch [:move (directions key)]))))))))
        up #(when (= (first @held) (str/lower-case (.-key %))) (reset! held nil))
        clear #(reset! held nil)
        leave #(when @net/connection (net/lost! "offline"))
        clock #(when (:deadline @app-db) (rf/dispatch [:clock]))
        stop-audio-listeners (audio/listen! js/window js/document
                                            #(:sound? @app-db)
                                            #(rf/dispatch-sync [:sound :restore]))
        listeners [[js/window "keydown" down] [js/window "keyup" up]
                   [js/window "blur" clear] [js/window "pointerdown" clear]
                   [js/window "pagehide" leave]
                   [js/document "visibilitychange" clock]]
        ticker (js/setInterval clock 500)
        motion (js/setInterval
                #(cond
                   (:dialog @app-db) (clear)
                   @held (when (>= (- (js/Date.now) (second @held)) 145)
                           (rf/dispatch [:move (directions (first @held))]))
                   (seq (:path @app-db)) (rf/dispatch [:advance]))
                120)]
    (doseq [[target event f] listeners] (.addEventListener target event f))
    (fn []
      (stop-audio-listeners)
      (doseq [[target event f] listeners] (.removeEventListener target event f))
      (js/clearInterval ticker)
      (js/clearInterval motion))))

(defn mount []
  (when @cleanup (@cleanup))
  (reset! cleanup (inputs!))
  (dom/render @root [views/app]))

(defn init []
  (rf/dispatch-sync [:init])
  (mount))
