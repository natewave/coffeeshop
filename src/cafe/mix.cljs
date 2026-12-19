(ns cafe.mix)

(def categories [[:cafe "Café"] [:barista "Barista"] [:outdoors "Outdoors"] [:music "Music"]])

(def groups
  {:cafe [[:chatter "Café chatter"]
          [:fireplace "Fireplace"]
          [:room "Room tone"]]
   :barista [[:brewing "Coffee brewing"]
             [:steam "Steaming milk"]
             [:grinding "Grinding beans"]
             [:cups "Cups & saucers"]]
   :outdoors [[:rain "Soft rain"]
              [:birds "Forest birds"]
              [:traffic "Distant city traffic"]]
   :music [[:jazz "Soft instrumental jazz"]
           [:lofi "Lo-fi beats"]
           [:piano "Ambient piano"]]})

(def layers (mapcat (comp groups first) categories))
(def music (set (map first (:music groups))))
(def defaults (zipmap (map first layers) (repeat 0)))
(def cafe-preset (assoc defaults :chatter 50 :brewing 25))

(defn selected-count [levels group]
  (count (filter (fn [[id _]] (pos? (get levels id 0))) (groups group))))

(defn set-level [levels id level]
  ;; Only one song plays at a time, independently of the ambience.
  (if (and (music id) (pos? level))
    (assoc (merge levels (select-keys defaults music)) id level)
    (assoc levels id level)))

(defn restore [saved]
  (reduce-kv (fn [levels id level]
               (if (and (contains? defaults id) (integer? level) (<= 0 level 100))
                 (set-level levels id level)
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
                 levels (set-level mix id level)]
             (assoc db :mix levels
                    :sound? (or (pos? level) (and sound? (audible? levels)))
                    :remembered (merge remembered (filter (comp pos? val) mix))))
    :layer (change db :level id (if (pos? (mix id)) 0 (get remembered id 50)))
    db))
