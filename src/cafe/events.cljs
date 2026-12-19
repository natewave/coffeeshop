(ns cafe.events
  (:require [re-frame.core :as rf]
            [cafe.audio :as audio]
            [cafe.mix :as mix]
            [cafe.multiplayer :as multiplayer]
            [cafe.network :as net]
            [cafe.room :as room]
            [cafe.storage :as storage]
            [cafe.themes :as themes]
            [cafe.session :as session]))

(rf/reg-sub :state (fn [db _] db))
(rf/reg-event-db :storage-error (fn [db _] (assoc db :volatile? true)))
(rf/reg-fx :persist (fn [data] (when-not (storage/save! data) (rf/dispatch [:storage-error]))))

(def persist
  (rf/->interceptor
   :id :save-changes
   :after (fn [context]
            (let [db (rf/get-effect context :db)
                  before (rf/get-coeffect context :db)]
              (if (or (:volatile? db) (= (storage/snapshot before) (storage/snapshot db)))
                context
                (rf/assoc-effect context :persist (storage/snapshot db)))))))

(rf/reg-event-fx
 :init [persist]
 (fn [_ _]
   (let [now (js/Date.now)
         db (storage/load-state now)
         invite (net/invite)]
     (cond-> {:db (assoc db :now now :username "" :avatar :you :invite invite
                         :welcome? (= :cafes (:dialog db)) :dialog :lobby)}
       invite (assoc :check-invite invite)))))

(rf/reg-event-db :joined [persist multiplayer/publish]
                 (fn [db [_ msg mode]] (multiplayer/joined db msg mode)))

(rf/reg-event-db
 :blocked [persist]
 (fn [db [_ pos]]
   (-> db
       (assoc :pos pos :path [] :dialog :seats)
       (dissoc :deadline :paused :finished?))))

(rf/reg-event-db :enter [persist]
                 (fn [db [_ theme]] (themes/enter db theme)))

(rf/reg-event-db :sound-category
                 (fn [db [_ category]] (assoc db :sound-category category)))

(rf/reg-fx :play-mix
           (fn [[enabled? levels]]
             (audio/play! enabled? levels #(rf/dispatch [:audio-status %1 %2]))))

(rf/reg-event-db
 :audio-status
 (fn [db [_ id status]]
   (if (= id :master)
     ;; Browser interruptions are temporary, not a request to mute the saved mix.
     (assoc db :audio-blocked? (and (:sound? db) (= status :blocked)))
     (assoc-in db [:audio-status id] status))))

(rf/reg-event-fx
 :sound [persist]
 (fn [{:keys [db]} [_ action id value]]
   (let [next (mix/change db action id value)]
     {:db (dissoc next :audio-blocked?)
      :play-mix [(:sound? next) (:mix next)]})))

(rf/reg-event-db :minutes [persist]
                 (fn [db [_ n]] (assoc db :minutes n :finished? false)))

(rf/reg-event-db :timer [persist multiplayer/publish]
                 (fn [db [_ action]]
                   (let [now (js/Date.now)]
                     (session/transition (assoc db :now now) action now))))

(rf/reg-event-db
 :clock [persist multiplayer/publish]
 (fn [db _]
   (let [now (js/Date.now)]
     (session/complete (assoc db :now now) now))))

(rf/reg-event-db
 :pan
 (fn [db [_ left]]
   (if (and (not (:self db)) (room/seats (:pos db)))
     db
     (assoc db :pan left :path []))))

(rf/reg-event-db
 :walk
 (fn [{:keys [pos] :as db} [_ target]]
   (if (or (room/seats pos) ((room/occupied db) target))
     db
     (assoc db :path (or (room/route pos target) []) :dialog nil :pan nil))))

(rf/reg-event-db
 :advance [persist multiplayer/publish]
 (fn [db _]
   (if-let [p (first (:path db))]
     (if ((room/occupied db) p) (assoc db :path [] :dialog :seats) (room/step db p))
     db)))

(rf/reg-event-db
 :move [persist multiplayer/publish]
 (fn [{:keys [pos] :as db} [_ direction]]
   (let [next (mapv + pos direction)]
     (cond
       (or (:dialog db) (room/seats pos)) db
       (room/walkable? next) (room/step (assoc db :path [] :pan nil) next)
       :else (assoc db :path [] :pan nil)))))

(rf/reg-event-fx
 :interact
 (fn [{{:keys [pos] :as db} :db} _]
   (let [seat (room/nearby pos (room/occupied db))]
     {:dispatch (cond
                  (room/seats pos) [:timer :stand]
                  seat [:walk seat]
                  :else [:dialog :seats])})))
