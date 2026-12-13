(ns cafe.mix)

(def layers [[:chatter "Café chatter"]
             [:brewing "Coffee brewing"]
             [:rain "Soft rain"]
             [:fireplace "Fireplace"]
             [:birds "Forest birds"]
             [:traffic "Distant city traffic"]
             [:room "Room tone"]])

(def defaults (zipmap (map first layers) (repeat 0)))
(def cafe-preset (assoc defaults :chatter 50 :brewing 25))

(defn restore [saved]
  (reduce-kv (fn [levels id level]
               (if (and (contains? defaults id) (integer? level) (<= 0 level 100))
                 (assoc levels id level)
                 levels))
             defaults (if (map? saved) saved {})))

(defn audible? [levels] (boolean (some pos? (vals levels))))

(defn change [{:keys [mix sound? remembered] :as db} action id value]
  (case action
    :toggle (if (audible? mix)
              (assoc db :sound? (not sound?))
              (assoc db :sound? true :mix cafe-preset))
    :reset (assoc db :mix defaults :remembered {} :sound? false)
    :level (let [level (max 0 (min 100 value))
                 levels (assoc mix id level)]
             (cond-> (assoc db :mix levels :sound? (or (pos? level) (and sound? (audible? levels))))
               (and (zero? level) (pos? (mix id)))
               (assoc-in [:remembered id] (mix id))))
    :layer (change db :level id (if (pos? (mix id)) 0 (get remembered id 50)))
    db))
