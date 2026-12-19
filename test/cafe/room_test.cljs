(ns cafe.room-test
  (:require [cljs.test :refer [deftest is testing]]
            [cafe.room :as room]))

(deftest floor-plan
  (testing "all ten chairs, including former NPC seats, are available"
    (is (= 10 (count room/seats)))
    (is (every? room/seats [[-11 1] [-4 5] [5 1] [9 5]]))
    (is (nil? (room/nearby [-3 1] #{[-3 0]}))))
  (testing "every open chair is reachable without crossing another chair"
    (doseq [p room/seats]
      (let [path (room/route room/start p)
            seated (reduce room/step {:pos room/start :path path} path)]
        (is (= p (last path)))
        (is (every? room/walkable? (butlast path)))
        (is (= (last (butlast path)) (:pos (room/stand seated))))
        (is (room/walkable? (:pos (room/stand {:pos p})))))))
  (testing "blocked destinations"
    (doseq [p (concat room/furniture [[-14 3] [0 -1] [0 7]])]
      (is (not (room/walkable? p)))
      (is (nil? (room/route room/start p)))))
  (testing "coordinate conversion"
    (doseq [p room/seats]
      (is (= p (apply room/tile (room/point p)))))))
