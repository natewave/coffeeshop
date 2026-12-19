(ns cafe.social
  (:require [clojure.string :as str]
            [re-frame.core :as rf]
            [cafe.network :as net]
            [cafe.people :as people]
            [cafe.room :as room]))

(def avatar-names
  {:you "Regular" :reader "Reader" :sipper "Sipper"
   :writer "Writer" :student "Student" :barista "Barista"})

(defn portrait [avatar]
  [:canvas.portrait
   {:width 32 :height 40 :aria-hidden true
    :ref #(when %
            (let [c (.getContext % "2d")]
              (.clearRect c 0 0 32 40)
              (people/character c (keyword avatar) 16 35 [0 0] false 1)))}])

(defn lobby [{:keys [username avatar connecting? invite availability join-error]}]
  (let [invited? (and invite (= availability "open"))
        checking? (and invite (nil? availability))
        disabled? (or (str/blank? username) connecting? checking?)]
    [:form.lobby {:on-submit (fn [e]
                               (.preventDefault e)
                               (when-not disabled?
                                 (rf/dispatch [:join (if invited? "invite" "public")])))}
     [:h2 (case availability
            "full" "This coffeeshop is full, sorry!"
            "expired" "This invite has expired"
            "open" "You’re invited!"
            "Welcome to Re:nizar")]
     [:small {:role "status"}
      (cond
        checking? "Checking for an open seat…"
        (#{"full" "expired"} availability) "Join another open café or start a private session."
        invited? "Pick your name and avatar to take a seat in this café."
        :else "Focus together at a table for ten. Voice is optional.")]
     [:label {:for "guest-name"} "Username"]
     [:input#guest-name {:value username :required true :max-length 16 :auto-complete "nickname"
                         :placeholder "What should we call you?" :disabled connecting?
                         :on-change #(rf/dispatch-sync [:profile :username (.. % -target -value)])}]
     [:fieldset {:disabled connecting?}
      [:legend "Choose your avatar"]
      [:div.avatars
       (for [id room/avatars]
         ^{:key id}
         [:button {:type "button" :aria-pressed (= id avatar) :title (avatar-names id)
                   :aria-label (avatar-names id)
                   :on-click #(rf/dispatch [:profile :avatar id])}
          [portrait id]])]]
     (when join-error [:p.warning {:role "alert"} join-error])
     [:button.primary {:type "submit" :disabled disabled?}
      (cond connecting? "Joining…"
            invited? "Join invited session"
            (#{"full" "expired"} availability) "Join another session"
            :else "Join session")]
     [:button.secondary {:type "button" :disabled disabled?
                         :on-click #(rf/dispatch [:join "private"])}
      "Create private session"]
     [:button.bare {:type "button" :on-click #(rf/dispatch [:dialog nil])}
      (if connecting? "Cancel" "Focus solo")]]))

(defn copy! [url]
  (let [status #(rf/dispatch [:profile :copy-status %])]
    (if-let [clipboard (.-clipboard js/navigator)]
      (-> (.writeText clipboard url)
          (.then #(status :copied))
          (.catch #(status :manual)))
      (status :manual))))

(defn session-menu [{:keys [members self room-id private? copy-status received]}]
  (let [url (net/link room-id)]
    [:<>
     [:h2 (if private? "Private session" "Public session")]
     [:small (str (count members) " / " (count room/seats) " seats · Share this link while the café is open.")]
     [:div.invite
      [:input {:aria-label "Session link" :value url :read-only true
               :on-focus #(.select (.-target %))}]
      [:button.primary {:on-click #(copy! url)} (if (= copy-status :copied) "Copied!" "Copy link")]]
     (when (= copy-status :manual) [:small "Select the link and copy it to share."])
     [:ul.guests
      (for [{:keys [id avatar name] :as member} members]
        ^{:key id}
        [:li [portrait avatar] [:span name (when (= id self) " (you)")]
         [:small (str (quot (room/focused member received (js/Date.now)) 60000) " min focused")]])]
     [:div.actions
      [:button.bare {:on-click #(rf/dispatch [:leave-session])} "Leave session"]
      [:button.primary {:on-click #(rf/dispatch [:dialog nil])} "Back to café"]]]))

(defn circle [{:keys [members self voice-state muted voice-error voice-blocked?]}]
  (let [speakers (filter :voice members)
        live? (= voice-state :live)]
    [:<>
     [:h2 "Coffee Circle"]
     [:small (if live?
               "Mute your mic for everyone. Muting a guest only silences them for you."
               "Only Circle members can talk or listen. Joining turns on your microphone.")]
     (if (seq speakers)
       [:ul.guests
        (for [{:keys [id name avatar]} speakers
              :let [me? (= self id)
                    target (if me? :mic id)
                    action (if (contains? muted target) "Unmute" "Mute")]]
          ^{:key id}
          [:li
           (when live?
             [:button.secondary {:aria-label (str action (if me? " my microphone" (str " " name " for me")))
                                 :on-click #(rf/dispatch-sync [:mute target])}
              action])
           [portrait avatar] [:span name (when me? " (you)")]])]
       [:p "No one’s talking yet. Start the conversation!"])
     (when-not voice-state
       [:small "Direct WebRTC calls can reveal your public IP to others in the Circle."])
     (when voice-error [:p.warning {:role "alert"} voice-error])
     [:div.actions
      (when voice-blocked?
        [:button.bare {:on-click #(rf/dispatch-sync [:circle :resume])} "Play voices"])
      (if voice-state
        [:button.primary {:on-click #(rf/dispatch-sync [:circle :leave])}
         (if live? "Leave Coffee Circle" "Cancel joining")]
        [:button.primary {:on-click #(rf/dispatch-sync [:circle :join])} "Join Coffee Circle"])]]))
