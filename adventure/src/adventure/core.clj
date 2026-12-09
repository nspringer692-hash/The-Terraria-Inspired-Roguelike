(ns adventure.core
  (:require [clojure.string :as str]
            [clojure.core.match :refer [match]]))

;; # Adventure
;;
;; A starting point for the adventure project.  This runs as-is: you can walk
;; between the two rooms and quit.  Everything else is up to you.
;; See adventure.md for the requirements.

;; # The world

(defrecord Weapon [name damage])

(def wood_sword [->Weapon "Wooden Sword" 1])
(def zombie_arm [->Weapon "Zombie Arm" 2])

(def init-rooms
  {:foyer {:desc "The walls around you are filled with grass, vines and mold. You can hear metal creatching in your east. The sound seems to be coming in the south."
           :title "in the foyer"
           :dir {:south :grue-pen
                 :east :loot_room_1}
           :contents #{:raw-egg}}
   :grue-pen {:desc "It is very dark. The light from the foyer has dimmed. You can feel something crawling across your spine. You have discovered a grue!"
              :title "in the grue pen"
              :dir {:north :foyer
                    :south :rest_zone_1}
              :contents #{}}
   :rest_zone_1 {:desc "You have found a resting grounds. There is a fire and the grue is slain. You can rest and take some time until you are ready. !!You will not be able to come back once you go south!!"
                 :title "in the resting grounds"
                 :dir {:north :grue-pen
                       :south :open_fields}
                 :contents #{}}
   :loot_room_1 {:desc "You have discovered a loot room. The area around you is glimmering, as if the walls are pure ruby and diamond. You see a chest in front of you, but it is shaking."
                 :title "in a run-down loot room"
                 :dir {:west :foyer}
                 :contents #{}}
   :open_fields {:desc "You have stepped from the resting grounds and feel the sun beaming on your face. The world in front of you is huge, grass at your feet and flowers glowing in front of you. You see a sign that says 'Don't mess with the eyes'. Weird."
                 :title "the open flower fields"
                 :dir {:west :man_eating_flowers
                       :east :the_big_tree
                       :south :sprout_field}
                 :contents #{}}
   :man_eating_flowers {:desc "The field seems to go on forever, but it seems like the flowers are moving. The wind is light, but the marigolds are vibrating. You feel nibbling at your feet. The flowers are alive!"
                        :title "in a field of tiny marigolds"
                        :dir {:east :open_fields}
                        :contents #{}}
   :the_big_tree {:desc "As you contine down the plains, a big oak tree seems to be swaying in the wind. You walk up as you notice that there is red fruit in its leaves. As you pick it, you feel wooden eyes staring at you. The tree is staring..."
                  :title "staring a giant oak tree"
                  :dir {:west :open_fields
                        :south :loot_room_2}
                  :contents #{}}
   :loot_room_2 {:desc "The oak tree was guarding a chest! There are vines on an old creaking wooden chest, there is... an arm of a zombie? You don't question it."
                 :title "in the oak's chest room"
                 :dir {:north :the_big_tree}
                 :contents #{}}
   :sprout_field {:desc "There are sprouts int front of you, chucking sticks. They are mad at you for some reason. It feels as if these twigs ran away from home, just to follow you..."
                  :title "in front of three angry sprouts"
                  :dir {:north :open_fields
                        :south :slime_fall}
                  :contents #{}}
   :slime_fall {:desc "As you get deeper and deeper into the fields, you notice gelatin starting to fall from the sky. It seems that slime is falling, and you are caught in the middle. Three slimes land on your head. You are being attacked!"
                :title "being swarmed by flying slimes"
                :dir {:north :sprout_field
                      :south :king_slime}
                :contents #{}}
   :king_slime {:desc "Finally, after spaying the slimes in your path, you feel the ground rumble, birds are flying away. It feels like the earth is shaking. A slime the size of a house has fallen right in front of you. 
There's a crown with sparkling jewels on top of its head. Its presence makes you shiver, you are in for the fight of your life!"
                :title "in front of the king himself, King Slime!"
                :dir {:north :slime_fall}
                :contents #{}}})


(def init-items
  {:raw-egg {:desc "This is a raw egg.  You probably want to cook it before eating it."
             :name "a raw egg"}})

(def init-adventurer
  {:location :foyer
   :inventory #{}
   :tick 0
   :total_health 10
   :health_left 10
   :attack 2
   :level 1
   :in_battle? false
   :weapon wood_sword
   :seen #{}
   :visited #{}})

(def init-state
  {:rooms init-rooms
   :items init-items
   :adventurer init-adventurer})

;; # Parsing

(defn canonicalize
  "Turn an input line into a vector of keywords.
  \"Go North!\" => [:go :north]"
  [input]
  (->> (str/split (str/lower-case input) #"[^a-z0-9]+")
       (remove str/blank?)
       (mapv keyword)))

;; # Actions
;;
;; Unlike the interaction MP, these actions print their output directly and
;; return only the new state.

(defn status
  "Say where the adventurer is.  Give the long description on the first visit."
  [state]
  (let [location (get-in state [:adventurer :location])
        room (get-in state [:rooms location])]
    (print (str "You are " (:title room) "."))
    (when-not (contains? (get-in state [:adventurer :seen]) location)
      (print (str " " (:desc room))))
    (println)
    (update-in state [:adventurer :seen] conj location)))

(defn go
  "Move in direction dir, if there is an exit that way."
  [state dir]
  (let [location (get-in state [:adventurer :location])
        dest (get-in state [:rooms location :dir dir])]
    (cond
      (and (= dir :north) (= location :open_fields)) (do (println "You are not allowed to go back, the campfire has been caved in.")
                                                         state)
      (nil? dest) (do (println "You can't go that way.")
                      state)
      ;; ([:adventurer :in_battle?] false) ()
      :else
    
      (let [new-state (-> state
                          (assoc-in [:adventurer :in_battle?] true)
                          (assoc-in [:adventurer :location] dest))]
    
        (doseq [item (get-in new-state [:adventurer :seen])]
          (println item))
        new-state))))


;; seen_rooms gives you the list of rooms that the player has been to
;; location gives you 
(defn examine [state]
  (let [location (get-in state [:adventurer :location])
        seen_rooms (get-in state [:adventurer :visited])]
    
    (cond
      (and (= location :loot_room_2) (not (contains? seen_rooms location))) 
      (do
        (println "You open the prickly chest and collect the zombie. It is squirming in your hand... eww.") 
        (-> state 
            (assoc-in [:adventurer :weapon] zombie_arm)
            (update-in [:adventurer :visited] conj location))
        
        
        )
      
      (contains? seen_rooms location)
      (do
        (println "You have looted everyrhing in this room")
        state) 
      :else
      (do (println "There is nothing to examine") state))))

(defn quit [state]
  (println "Goodbye!")
  (assoc state :done true))

;; # Dispatch

(defn respond
  "Given a state and a canonicalized command, carry it out and return the new state."
  [state command]
  (match command
    [:north]       (go state :north)
    [:go :north]   (go state :north)
    [:n]           (go state :north)
    [:go :n]       (go state :north)
    [:south]       (go state :south)
    [:go :south]   (go state :south)
    [:s]           (go state :south)
    [:go :s]       (go state :south)
    [:west]        (go state :west)
    [:go :west]    (go state :west)
    [:east]        (go state :east)
    [:go :east]    (go state :east)
    [:examine]     (examine state)
    
    ;; TODO: n/s/e/w, east, west, look, examine, inventory, take, drop, ...
    [:quit]        (quit state)
    :else          (do (println "I don't understand.") state)))

;; # Main loop

(defn -main
  "Initialize the adventure.  Run with `clojure -M:run`."
  [& args]
  (loop [state init-state]
    (let [state (status state)
          _ (println "What do you want to do?")
          _ (print "> ")
          _ (flush)
          line (read-line)]
      (let [hp (-> state :adventurer :total_health) hp_left (-> state :adventurer :health_left)
            _ (println "You have" hp_left "/" hp "left")]
        (if (nil? line)                   ; end of input (Ctrl+D)
          (quit state)
          (let [new-state (respond state (canonicalize line))]
            (when-not (:done new-state)
              (recur (update-in new-state [:adventurer :tick] inc)))))))))
