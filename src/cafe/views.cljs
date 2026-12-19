(ns cafe.views
  (:require [re-frame.core :as rf]
            [re-frame.db :refer [app-db]]
            [reagent.core :as r]
            [cafe.mix :as mix]
            [cafe.room :as room]
            [cafe.render :as render]
            [cafe.social :as social]
            [cafe.themes :as themes]
            [cafe.session :as session]))

(def icons
  {:muted "M11 5 6 9H3v6h3l5 4z M16 10l5 5m0-5-5 5"
   :volume "M11 5 6 9H3v6h3l5 4z M15 9q3 3 0 6 M18 5q7 7 0 14"
   :chatter "M5 4h11q3 0 3 3v6q0 3-3 3h-6l-6 4v-5q-2-1-2-3V7q0-3 3-3z M6 9h.1m4 0h.1m4 0h.1 M22 10v8q0 2-2 2h-7"
   :brewing "M3 9h14v6q0 6-7 6t-7-6z M17 10h2a3 3 0 0 1 0 6h-2 M6 2v3m4-3v3m4-3v3"
   :steam "M7 3c-3 3 3 4 0 7m5-8c-3 3 3 4 0 7m5-6c-3 3 3 4 0 7 M4 13h13l-1 8H7z M17 14h2a3 3 0 0 1-2 6h-1"
   :grinding "M6 3h12l-2 6H8z M5 10h14v11H5z M5 14h14 M11 17h2"
   :cups "M5 8h12v3a6 6 0 0 1-6 6 6 6 0 0 1-6-6z M17 9h2a2.5 2.5 0 0 1 0 5h-2 M2 18q10 5 20 0"
   :rain "M6 14a4 4 0 1 1 0-8 6 6 0 0 1 11.5 1A3.5 3.5 0 0 1 18 14 M8 13l-2 6m7-4-2 6m7-5-1 3"
   :fireplace "M12 22a8 8 0 0 1-8-8c0-3 1-5 3-7 0 2 1 3 2 4 3-3 3-6 2-9 5 3 9 8 9 12a8 8 0 0 1-8 8z M12 22a3 3 0 0 1-3-3c0-2 2-3 3-6 1 3 3 4 3 6a3 3 0 0 1-3 3z"
   :birds "M21 7l-3 1c0 7-4 11-11 11H2l5-5 5-9a4 4 0 0 1 7 0z M15 6h.2 M7 14l6-3 M10 19l-1 3m5-4 1 3"
   :traffic "M4 11l2-6h12l2 6 M3 18v-5l1-2h16l1 2v5z M6 18v2m12-2v2 M6 14h2m8 0h2 M2 9h2m16 0h2"
   :room "M3 10v4m4-8v12m5-15v18m5-14v10m4-7v4"
   :jazz "M9 18V5l12-3v13M9 9l12-3M9 18a3 3 0 1 1-6 0 3 3 0 1 1 6 0M21 15a3 3 0 1 1-6 0 3 3 0 1 1 6 0"
   :lofi "M3 15v-3a9 9 0 0 1 18 0v3M3 13h5v8H6a3 3 0 0 1-3-3zM21 13h-5v8h2a3 3 0 0 0 3-3z"
   :piano "M2 5h20v14H2z M7 5v14m5-14v14m5-14v14M6 5v7h2V5m8 0v7h2V5"
   :center "M12 2v4m0 12v4M2 12h4m12 0h4M20 12a8 8 0 1 1-16 0 8 8 0 1 1 16 0M12 11v2"
   :history "M3 11a9 9 0 1 1 2 7 M3 5v6h6 M12 7v5l3 2"
   :help "M21 12a9 9 0 1 1-18 0 9 9 0 1 1 18 0 M9.5 9a2.6 2.6 0 1 1 4 2.2Q12 12 12 13.5 M12 16.5v.1"
   :expand "M4 9V4h5 M15 4h5v5 M20 15v5h-5 M9 20H4v-5"
   :chair "M6 13V5q0-2 2-2h8q2 0 2 2v8 M4 16v-3q0-2 2-2h12q2 0 2 2v3z M6 16v5 M18 16v5"
   :guests "M14 8a4 4 0 1 1-8 0 4 4 0 0 1 8 0 M2 21v-2q0-4 8-4t8 4v2 M18 5q5 3 0 6 M20 15q3 1 2 5"
   :mic "M9 6a3 3 0 0 1 6 0v5a3 3 0 0 1-6 0z M5 10v1a7 7 0 0 0 14 0v-1 M12 18v3 M9 21h6"
   :up "m6 15 6-6 6 6"
   :down "m6 9 6 6 6-6"
   :check "m4 12 5 5L20 6"
   :arrow "M4 12h16m-7-7 7 7-7 7"
   :close "M6 6l12 12M18 6 6 18"
   :play "M7 4l13 8-13 8z"
   :pause "M8 5v14M16 5v14"
   :exit "M10 4H4v16h6 M9 12h12m-5-5 5 5-5 5"})

(defn icon [id]
  [:svg {:viewBox "0 0 24 24" :aria-hidden "true" :width 21 :height 21
         :stroke "currentColor" :fill "none" :stroke-width 2.2
         :stroke-linecap "round" :stroke-linejoin "round"}
   [:path {:d (icons id)}]])

(defn tool [id label action]
  [:button.tile.tool {:aria-label label :title label :on-click action} [icon id]])

(defn fullscreen! []
  (if (.-fullscreenElement js/document)
    (.exitFullscreen js/document)
    (.requestFullscreen (.-documentElement js/document))))

(defn session-bar [{:keys [self members voice-state muted voice-blocked? voice-error]}]
  [:div.social-bar
   [:button.tile {:on-click #(rf/dispatch [:dialog (if self :session-menu :lobby)])
                  :aria-label (when self "Session guests, invite link and leave")
                  :title (when self "Session guests, invite link and leave")
                  :aria-haspopup "dialog"}
    [icon :guests] (if self (str (count members) "/" (count room/seats)) social/public-join-label)]
   (when self
     [:button.tile {:on-click #(rf/dispatch [:dialog :circle]) :aria-haspopup "dialog"
                    :data-live (= :live voice-state)
                    :aria-label (str "Coffee Circle, " (count (filter :voice members)) " in voice chat")}
      [icon (cond (contains? muted :mic) :muted voice-state :mic :else :brewing)]
      "Coffee Circle"
      [:span.count (if (or voice-error voice-blocked?) "!" (count (filter :voice members)))]])])

(defn header [{:keys [sound? theme] :as db}]
  [:header
   [:h1
    [:button.tile.cafe-switch {:aria-haspopup "dialog" :title "Choose your café"
                               :aria-label (str "Choose your café, currently " (themes/titles theme))
                               :on-click #(rf/dispatch [:dialog :cafes])}
     [:img {:src "./cup.svg" :alt ""}]
     [:span "Re:nizar" [:span.current (themes/titles theme)]]
     [icon :down]]]
   [:nav {:aria-label "Café controls"}
    [session-bar db]
    [:button.tile.sound {:on-click #(rf/dispatch [:dialog :sounds]) :data-playing sound?
                         :aria-label "Sound mixer" :aria-haspopup "dialog" :title "Sound mixer"}
     [icon (if sound? :volume :muted)] [:span "Sounds"]]
    [tool :history "Session history" #(rf/dispatch [:dialog :history])]
    [tool :help "How to play" #(rf/dispatch [:dialog :help])]
    (when (.-fullscreenEnabled js/document) [tool :expand "Toggle fullscreen" fullscreen!])]])

(defn seat-name [p] (some #(when (= p (:pos %)) (:name %)) room/chairs))

(defn layer [id label level status]
  (let [active? (pos? level)]
    [:div.layer
     [:button.layer-toggle {:aria-label label :aria-pressed active?
                            :on-click #(rf/dispatch-sync [:sound :layer id])}
      [:span.layer-icon [icon id]] label]
     (if (and active? (= :failed status))
       [:button.bare {:aria-label (str "Retry " label)
                      :on-click #(rf/dispatch-sync [:sound :restore])} "Retry"]
       [:span.level (cond
                      (and active? (= :loading status)) "Loading…"
                      active? (str level "%")
                      :else "Off")])
     [:input {:type "range" :min 0 :max 100 :step 1 :value level
              :style {"--level" (str level "%")}
              :aria-label (str label " volume") :aria-valuetext (str level "%")
              :on-change #(rf/dispatch-sync [:sound :level id (.. % -target -valueAsNumber)])}]]))

(defn category-picker [levels selected]
  [:div.categories {:role "group" :aria-label "Sound categories"}
   (for [[id label] mix/categories
         :let [n (mix/selected-count levels id)]]
     ^{:key id}
     [:button {:aria-pressed (= id selected)
               :aria-controls "sound-layers"
               :aria-label (str label ", " n " selected")
               :on-click #(rf/dispatch [:sound-category id])}
      label
      (when (pos? n) [:span.count n])])])

(defn resume-sound []
  [:button.primary {:on-click #(rf/dispatch-sync [:sound :restore])}
   [icon :volume] "Resume sound"])

(defn mixer [{:keys [mix sound? audio-status audio-blocked? sound-category voice-state]
              :or {sound-category :cafe}}]
  [:<>
   [:h2 "Sound mixer"]
   [:small (case sound-category
             :music "Pick one track to play alongside your ambience."
             :barista "These play one at a time, at random intervals."
             "Tap to toggle a sound. Drag to adjust its volume.")]
   [category-picker mix sound-category]
   [:div#sound-layers.layers {:key sound-category :role "group" :aria-label "Sound levels"}
    (for [[id label] (mix/groups sound-category)]
      ^{:key id} [layer id label (mix id) (when sound? (get audio-status id))])]
   (when audio-blocked? [resume-sound])
   [:div.actions
    [:button.bare {:on-click #(rf/dispatch-sync [:sound :reset])} "Reset"]
    [:button.primary {:on-click #(rf/dispatch-sync [:sound :toggle])}
     [icon (if sound? :muted :volume)]
     (cond sound? (if voice-state "Mute mix" "Mute all")
           (mix/audible? mix) "Play mix" :else "Play café mix")]]])

(defn cafes [current]
  [:<>
   [:h2 "Choose your café"]
   [:div.cafes
    (for [{:keys [id title vibe]} themes/choices]
      ^{:key id}
      [:button.postcard {:aria-current (= current id)
                         :on-click #(rf/dispatch [:enter id])}
       [:canvas {:aria-hidden true :width 464 :height 222
                 :ref #(when % (render/preview! % id))}]
       [:span.caption
        [:strong title]
        [icon (if (= current id) :check :arrow)]
        [:small vibe]]])]])

(defn nameplate-layer [labels]
  [:div.nameplates
   (for [{:keys [id name me? x bottom focus]} @labels]
     ^{:key (or id "solo")}
     [:div.nameplate {:class (cond focus "hovered" me? "self")
                      :style {"--x" (str x "cqw") :bottom (str bottom "%")}}
      (when focus [:span focus])
      [:bdi name]])])

(defn floor []
  (let [stop (atom nil)
        hover (atom nil)
        drag (atom nil)
        labels (r/atom [])
        connect (fn [canvas]
                  (when @stop (@stop))
                  (reset! stop (when canvas (render/animate! canvas app-db hover labels))))]
    (fn []
      [:div.floor
       [:canvas
        {:ref connect
         :aria-label "Re:nizar café. Walk with arrow keys or tap the floor. Select a plus to sit."
         :on-pointer-down
         (fn [e]
           (let [canvas (.-currentTarget e)]
             (reset! drag nil)
             (when (= "touch" (.-pointerType e))
               (reset! hover {:point (render/world-point canvas e)}))
             (when (and (.-isPrimary e) (< (.-width canvas) 448)
                        (or (:self @app-db) (not (room/seats (:pos @app-db)))))
               (.setPointerCapture canvas (.-pointerId e))
               (reset! drag {:start (.-clientX e) :left (render/camera-left canvas)}))))
         :on-pointer-cancel #(reset! drag nil)
         :on-pointer-move
         (fn [e]
           (let [canvas (.-currentTarget e)
                 {:keys [start left]} @drag]
             (if (and start (.-isPrimary e) (pos? (.-buttons e))
                      (> (abs (- start (.-clientX e))) 8))
               (let [dx (* (- start (.-clientX e)) (/ (.-width canvas) (.-clientWidth canvas)))]
                 (swap! drag assoc :moved? true)
                 (reset! hover nil)
                 (rf/dispatch [:pan (render/clamp-left (.-width canvas) (+ left dx))]))
               (let [p (render/target canvas e)
                     point (render/world-point canvas e)
                     player (render/under-pointer (room/players @app-db) point)
                     seat (when-not (or player ((room/occupied @app-db) p)) (room/seats p))]
                 (reset! hover {:seat seat :point point})
                 (set! (.-title canvas) (or (seat-name seat) ""))
                 (set! (.. canvas -style -cursor) (if seat "pointer" "default"))))))
         :on-pointer-leave #(when-not (= "touch" (.-pointerType %)) (reset! hover nil))
         :on-click #(when-not (:moved? @drag)
                      (rf/dispatch [:walk (render/target (.-currentTarget %) %)]))}]
       [nameplate-layer labels]])))

(defn controls [p pan occupied]
  [:div.tile.dock
   [:div.hint [:span.keys (for [k "WASD"] ^{:key k} [:kbd k])] "Move"]
   [:div.hint [:kbd "E"] "Sit"]
   (if pan
     [:button.bare {:on-click #(rf/dispatch [:pan nil]) :aria-label "Center on me"}
      [icon :center] "Center"]
     [:span.touch "Tap to move"])
   [:button.primary {:on-click #(rf/dispatch [:dialog :seats])}
    [icon :chair] "Find a seat" [icon :up]]
   (when-let [seat (when-not pan (room/nearby p occupied))]
     [:button.tile.nearby {:on-click #(rf/dispatch [:interact])}
      "Sit at " (seat-name seat) [:kbd "E"]])])

(defn duration [ms]
  (let [seconds (js/Math.ceil (/ ms 1000))
        pad #(str (when (< % 10) "0") %)]
    (str (pad (quot seconds 60)) ":" (pad (mod seconds 60)))))

(defn timer [{:keys [minutes deadline paused now pos finished? pan] :as db}]
  [:section.tile.dock.timer {:aria-label "Focus session"}
   (when pan
     [:button.tile.nearby {:on-click #(rf/dispatch [:pan nil]) :aria-label "Center on me"}
      [icon :center] "Center"])
   (if (or deadline paused)
     [:<>
      [:div.readout [:span (if paused "Paused" "Focusing")]
       [:strong {:role "timer"} (duration (session/remaining db now))]]
      [:button.primary {:on-click #(rf/dispatch [:timer (if paused :resume :pause)])}
       [icon (if paused :play :pause)] (if paused "Resume" "Pause")]
      [:button.bare {:on-click #(rf/dispatch [:dialog :end])} "End"]]
     [:<>
      (when-not pan
        [:div.location {:role "status"} (if finished? "Session complete!" (seat-name pos))])
      [:div.choices
       (for [n session/presets]
         ^{:key n}
         [:button {:aria-pressed (= minutes n) :on-click #(rf/dispatch [:minutes n])} n " min"])]
      [:button.primary {:on-click #(rf/dispatch [:timer :start])} [icon :play] "Start focus"]])
   [:button.bare {:aria-label "Stand up" :title "Stand up (E)" :on-click #(rf/dispatch [:timer :stand])}
    [icon :exit]]])

(defn seats [occupied]
  [:<>
   [:h2 "Find a seat"]
   [:p "Choose a spot to walk over and sit down."]
   [:div.seats
    (for [{:keys [pos name]} room/chairs]
      ^{:key name}
      [:button {:disabled (boolean (occupied pos)) :on-click #(rf/dispatch [:walk pos])}
       [icon :chair] name (when (occupied pos) " · Taken")])]])

(defn history [entries]
  [:<>
   [:h2 "Session history"]
   (if (seq entries)
     [:ol
      (for [{:keys [seat at minutes]} entries]
        ^{:key at}
        [:li [:div [:strong (seat-name seat)]
              [:time (.toLocaleString (js/Date. at) js/undefined
                                      #js {:dateStyle "medium" :timeStyle "short"})]]
         [:b minutes " min"]])]
     [:p "No sessions yet. Take a seat and finish a focus timer to log your first one."])
   [:small "Your last 50 completed sessions stay in this browser."]])

(defn help []
  [:<>
   [:h2 "Welcome to Re:nizar"]
   [:p "Tap the café name to change rooms. Your seat, timer and sound mix come with you."]
   [:p "Walk with WASD, the arrow keys, or a tap on the floor. Tap a + to sit, or press E next to an open chair."]
   [:p "On narrow screens, swipe across the room to explore. Tap Center to find yourself. Use the exit button or press E to stand up."]
   [:p "Choose a focus timer. Open Sounds to layer café and outdoor ambience with jazz, lo-fi beats or ambient piano. Picking a new track keeps your other sounds playing."]
   [:p "Join a public café or create a private one and share its link. Hover over a guest for their focus total since joining. Your history and mix stay on this device."]
   [:p "Open Coffee Circle to join or leave voice chat. Only people in the Circle can talk and listen."]])

(defn confirm-end [action]
  [:<>
   [:h2 (if (= action :leave) "Leave your seat?" "End this session?")]
   [:p "This unfinished session won’t be added to your history."]
   [:div.actions
    [:button.bare {:on-click #(rf/dispatch [:dialog nil])} "Go back"]
    [:button.primary {:on-click #(rf/dispatch [:timer action])}
     (if (= action :leave) "End and stand up" "End session")]]])

(defn modal [{:keys [dialog] :as db}]
  (let [close #(rf/dispatch [:dialog nil])]
    [:dialog.tile
     {:ref #(when (and % (not (.-open %))) (.showModal %))
      :class (case dialog :sounds "mixer" :cafes "entrance" nil)
      :aria-label (case dialog :sounds "Sound mixer" :cafes "Choose your café"
                        :lobby "Session options" :session-menu "Session details"
                        :circle "Coffee Circle" (name dialog))
      :on-cancel close
      :on-click #(when (= (.-target %) (.-currentTarget %)) (close))}
     [:div.panel
      [:button.bare.close {:aria-label "Close" :on-click close} [icon :close]]
      (case dialog
        :lobby [social/lobby db]
        :session-menu [social/session-menu db]
        :circle [social/circle db]
        :cafes [cafes (:theme db)]
        :sounds [mixer db]
        :seats [seats (room/occupied db)]
        :history [history (:history db)]
        :help [help]
        [confirm-end dialog])]]))

(defn app []
  (let [{:keys [pos dialog volatile? audio-blocked?] :as db} @(rf/subscribe [:state])]
    [:main {:data-theme (name (:theme db))}
     [floor]
     [header db]
     (when (or volatile? (and audio-blocked? (not dialog)))
       [:div.tile.notice {:role "status"}
        (when volatile? "Storage unavailable. Progress won’t be saved.")
        (when (and audio-blocked? (not dialog)) [resume-sound])])
     [:footer (if (room/seats pos) [timer db] [controls pos (:pan db) (room/occupied db)])]
     (when dialog [modal db])]))
