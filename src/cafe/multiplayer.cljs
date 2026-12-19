(ns cafe.multiplayer
  (:require [clojure.string :as str]
            [re-frame.core :as rf]
            [cafe.network :as net]
            [cafe.voice :as voice]))

(rf/reg-fx :connect net/connect!)
(rf/reg-fx :disconnect (fn [_] (net/disconnect!)))
(rf/reg-fx :clear-invite (fn [_] (net/clear-invite!)))
(rf/reg-fx :check-invite net/check-invite!)
(rf/reg-fx :send net/send!)

;; Only publish timer transitions and actual steps. No ticking traffic or
;; local history is sent to other guests.
(defn updates [before after now]
  (when (:self after)
    (cond-> []
      (or (not= (:deadline before) (:deadline after))
          (and (not (:self before)) (:deadline after)))
      (conj {:type "focus" :remaining (max 0 (- (or (:deadline after) now) now))})
      (and (:self before) (not= (:pos before) (:pos after)))
      (conj {:type "move" :pos (:pos after)}))))

(rf/reg-fx :publish #(run! net/send! %))
(def publish
  (rf/->interceptor
   :id :publish
   :after (fn [ctx]
            (let [messages (updates (rf/get-coeffect ctx :db) (rf/get-effect ctx :db) (js/Date.now))]
              (if (seq messages) (rf/assoc-effect ctx :publish messages) ctx)))))

(rf/reg-event-db :profile
                 (fn [db [_ field value]] (assoc db field value)))

(rf/reg-event-db
 :availability
 (fn [db [_ id status]]
   (if (and (= id (:invite db)) (not (:connecting? db)))
     (assoc db :availability status)
     db)))

(rf/reg-event-fx
 :join
 (fn [{:keys [db]} [_ mode]]
   (let [username (str/trim (:username db))]
     (if (or (:self db) (:connecting? db) (str/blank? username))
       {}
       {:db (assoc db :connecting? true :username username :join-error nil)
        :connect {:mode mode :name username :avatar (:avatar db)
                  :pos (:pos db) :room (:invite db)}}))))

(defn joined [db {:keys [id room private pos]} mode]
  (-> db
      (dissoc :invite :availability :join-error :connecting? :previous :welcome?)
      (assoc :self id :room-id room :private? private :pos pos :pan nil :path []
             :dialog (when (= mode "private") :session-menu))))

(defn clear-circle [db]
  (dissoc db :voice-state :muted :voice-error :voice-blocked?))

(defn disconnected [db]
  (-> db clear-circle
      (dissoc :self :room-id :members :private? :received :connecting? :copy-status)
      (assoc :dialog :lobby :path [] :pan nil)))

(rf/reg-event-db
 :disconnected
 (fn [db [_ reason]]
   (let [db (disconnected db)]
     (if (#{"full" "expired"} reason)
       (assoc db :availability reason)
       (assoc db :join-error (case reason
                               "profile" "Choose a name without special control characters."
                               "limit" "Too many messages. Try joining again."
                               "Lost connection to the café. Try joining again or focus solo."))))))

(rf/reg-event-fx :leave-session
                 (fn [{:keys [db]} _] {:db (disconnected db) :disconnect true}))

(rf/reg-event-fx
 :dialog
 (fn [{:keys [db]} [_ dialog]]
   (let [leaving-lobby? (= :lobby (:dialog db))]
     (cond-> {:db (-> db
                      (assoc :dialog (if (and leaving-lobby? (:welcome? db) (not dialog))
                                       :cafes dialog)
                             :path [])
                      (dissoc :copy-status)
                      (cond-> leaving-lobby?
                        (dissoc :invite :availability :welcome? :join-error :connecting?)))}
       leaving-lobby? (assoc :clear-invite true)
       (:connecting? db) (assoc :disconnect true)))))

(rf/reg-event-db
 :moved
 (fn [db [_ id pos]]
   (if (:self db)
     (update db :members #(mapv (fn [m] (if (= id (:id m)) (assoc m :pos pos) m)) %))
     db)))

(rf/reg-fx :sync-voice (fn [[mine others muted]] (voice/sync! mine others muted)))

(rf/reg-event-fx
 :roster
 (fn [{:keys [db]} [_ members]]
   (let [self (:self db)
         mine (:voice (some #(when (= self (:id %)) %) members))
         others (filterv #(and (:voice %) (not= self (:id %))) members)
         muted (set (filter (conj (set (map :id members)) :mic) (:muted db)))]
     {:db (cond-> (assoc db :members members :received (js/Date.now) :muted muted)
            (and mine (:voice-state db)) (assoc :voice-state :live))
      :sync-voice [mine others muted]})))

(rf/reg-fx :start-voice
           (fn [_] (voice/start! net/send! #(rf/dispatch [:voice-status %1 %2]))))
(rf/reg-fx :stop-voice (fn [_] (voice/stop!)))
(rf/reg-fx :resume-voice (fn [_] (voice/resume!)))
(rf/reg-fx :mute-voice (fn [[id muted?]] (voice/mute! id muted?)))

(rf/reg-event-fx
 :circle
 (fn [{:keys [db]} [_ action]]
   (when (:self db)
     (case action
       :join (when-not (:voice-state db)
               {:db (assoc (clear-circle db) :voice-state :pending) :start-voice true})
       :leave {:db (clear-circle db) :stop-voice true :send {:type "circle" :join false}}
       :resume {:db (dissoc db :voice-blocked?) :resume-voice true}))))

(rf/reg-event-db
 :voice-status
 (fn [db [_ status message]]
   (if (:voice-state db)
     (case status
       :blocked (assoc db :voice-blocked? true)
       :warning (assoc db :voice-error message)
       :error (assoc (clear-circle db) :voice-error message))
     db)))

(rf/reg-event-fx
 :mute
 (fn [{:keys [db]} [_ id]]
   (let [muted? (not (contains? (:muted db) id))]
     {:db (update db :muted (if muted? conj disj) id)
      :mute-voice [id muted?]})))
