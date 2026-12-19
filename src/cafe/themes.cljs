(ns cafe.themes)

(def choices
  [{:id :traditional :title "Traditional" :vibe "Warm oak & trailing vines"}
   {:id :paris :title "Café de Paris" :vibe "Striped awnings & marble"}
   {:id :marrakech :title "Marrakech" :vibe "Zellij tiles & mint tea"}
   {:id :kyoto :title "Kyoto" :vibe "Pale wood & shoji screens"}
   {:id :taipei :title "Taipei 101" :vibe "Neon skyline & bubble tea"}])

(def titles (into {} (map (juxt :id :title) choices)))

(defn enter [db id]
  (if (contains? titles id)
    (assoc db :theme id :dialog nil :pan nil :path [])
    db))
