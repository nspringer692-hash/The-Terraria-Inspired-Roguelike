(ns adventure.core
  (:require [clojure.string :as str]
            [clojure.core.match :refer [match]]))

;; # Adventure
;;
;; A starting point for the adventure project.  This runs as-is: you can walk
;; between the two rooms and quit.  Everything else is up to you.
;; See adventure.md for the requirements.

;; # The world

;; Enemies to attack
;; The first value is the enemy (mostly for code readibility), the second is the enemy description,
;; third is the attack descriptions and the final one is the actual damage values

;; rand ints



(defrecord Enemy [name desc attack_descs attacks health xp])

(def grue (->Enemy "Grue" "The ghose figure floats above the ground, staring at you from the distance"
                   {0 "A grue swings at you, dealing 1 damage"
                    1 "A grue projects its shadow towards you, dealing 2 damage"}
                   {0 1
                    1 2} 3 5))

(def mimic (->Enemy "Mimic" "There is a chest there, but it seems off, the mimic lunges!"
                    {0 "The mimic lunges at you, ripping you to pieces, dealing 5 damage"}
                    {0 5} 10 1))

;; Weapon object, helps the player deal more damage
(defrecord Weapon [name damage location])

(def wood_sword (->Weapon "Wooden Sword" 1 :foyer))
(def zombie_arm (->Weapon "Zombie Arm" 2 :loot_room_1))
(def weapons [wood_sword zombie_arm])

(def init-rooms
  {:foyer {:desc "The walls around you are filled with grass, vines and mold. You can hear metal creatching in your east. The sound seems to be coming in the south."
           :title "in the foyer"
           :dir {:south :grue-pen
                 :east :loot_room_1}
           :contents #{:raw-egg}
           :conains_weapon? false
           :to_battle? false
           :enemies []
           :id 0}
   :grue-pen {:desc "It is very dark. The light from the foyer has dimmed. You can feel something crawling across your spine. You have discovered a grue!"
              :title "in the grue pen"
              :dir {:north :foyer
                    :south :rest_zone_1}
              :contents #{}
              :conains_weapon? false
              :to_battle? true
              :enemies [grue]
              :id 1}
   :rest_zone_1 {:desc "You have found a resting grounds. There is a fire and the grue is slain. You can rest and take some time until you are ready. !!You will not be able to come back once you go south!!"
                 :title "in the resting grounds"
                 :dir {:north :grue-pen
                       :south :open_fields}
                 :contents #{}
                 :conains_weapon? false
                 :to_battle? false
                 :enemies []
                 :id 2}
   :loot_room_1 {:desc "You have discovered a loot room. The area around you is glimmering, as if the walls are pure ruby and diamond. You see a chest in front of you, but it is shaking."
                 :title "in a run-down loot room"
                 :dir {:west :foyer}
                 :contents #{}
                 :conains_weapon? false
                 :to_battle? false
                 :enemies [mimic]
                 :id 3}
   :open_fields {:desc "You have stepped from the resting grounds and feel the sun beaming on your face. The world in front of you is huge, grass at your feet and flowers glowing in front of you. You see a sign that says 'Don't mess with the eyes'. Weird."
                 :title "the open flower fields"
                 :dir {:west :man_eating_flowers
                       :east :the_big_tree
                       :south :sprout_field}
                 :contents #{}
                 :conains_weapon? false
                 :to_battle? false
                 :enemies []
                 :id 4}
   :man_eating_flowers {:desc "The field seems to go on forever, but it seems like the flowers are moving. The wind is light, but the marigolds are vibrating. You feel nibbling at your feet. The flowers are alive!"
                        :title "in a field of tiny marigolds"
                        :dir {:east :open_fields}
                        :contents #{}
                        :contains_weapon? false
                        :to_battle? false
                        :enemies []
                        :id 5}
   :the_big_tree {:desc "As you contine down the plains, a big oak tree seems to be swaying in the wind. You walk up as you notice that there is red fruit in its leaves. As you pick it, you feel wooden eyes staring at you. The tree is staring..."
                  :title "staring a giant oak tree"
                  :dir {:west :open_fields
                        :south :loot_room_2
                        :conains_weapon? false}
                  :contents #{}
                  :contains_weapon? false
                  :to_battle? false
                  :enemies []
                  :id 6}
   :loot_room_2 {:desc "The oak tree was guarding a chest! There are vines on an old creaking wooden chest, there is... an arm of a zombie? You don't question it."
                 :title "in the oak's chest room"
                 :dir {:north :the_big_tree}
                 :contents #{}
                 :conains_weapon? true
                 :to_battle? false
                 :enemies []
                 :id 7}
   :sprout_field {:desc "There are sprouts int front of you, chucking sticks. They are mad at you for some reason. It feels as if these twigs ran away from home, just to follow you..."
                  :title "in front of three angry sprouts"
                  :dir {:north :open_fields
                        :south :slime_fall}
                  :contents #{}
                  :conains_weapon? false
                  :to_battle? false
                  :enemies []
                  :id 8}
   :slime_fall {:desc "As you get deeper and deeper into the fields, you notice gelatin starting to fall from the sky. It seems that slime is falling, and you are caught in the middle. Three slimes land on your head. You are being attacked!"
                :title "being swarmed by flying slimes"
                :dir {:north :sprout_field
                      :south :king_slime}
                :contents #{}
                :conains_weapon? false
                :to_battle? false
                :enemies []
                :id 9}
   :king_slime {:desc "Finally, after spaying the slimes in your path, you feel the ground rumble, birds are flying away. It feels like the earth is shaking. A slime the size of a house has fallen right in front of you. 
There's a crown with sparkling jewels on top of its head. Its presence makes you shiver, you are in for the fight of your life!"
                :title "in front of the king himself, King Slime!"
                :dir {:north :slime_fall}
                :contents #{}
                :conains_weapon? false
                :to_battle? false
                :enemies []
                :id 10}})

(defn remove_here [n idx]
  (into (subvec n 0 idx) (subvec n (inc idx)))
  )

(def init-items
  {:raw-egg {:desc "This is a raw egg.  You probably want to cook it before eating it."
             :name "a raw egg"}})

(def init-adventurer
  {:location :foyer
   :inventory #{}
   :tick 0
   :total_health 10
   :health_left 10
   :attack 0
   :level 1
   :in_battle? false
   :weapon wood_sword
   :seen #{}
   :visited #{}})

(def init-state
  {:rooms init-rooms
   :items init-items
   :adventurer init-adventurer})

(def reset-state
  {:rooms init-rooms
   :items init-items})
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

(defn battle_state [state]
  "puts you into battle"
  (let [location (get-in state [:adventurer :location])
        enemies (get-in state [:rooms location :enemies])]
    (if (empty? enemies)
      (do
        (println "There are no enemies here") state)
      (do
        (println "You have encountered something! You have encountered:")
        (doseq [enemy enemies]
          (println (:name enemy)))
        (assoc-in state [:adventurer :in_battle?] true)))))




(defn status
  "Say where the adventurer is.  Give the long description on the first visit."
  [state]
  (let [location (get-in state [:adventurer :location])
        room (get-in state [:rooms location])] 
    (if (false? (get-in state [:adventurer :in_battle?]))
      (print (str "You are " (:title room) ".")))
    (when-not (contains? (get-in state [:adventurer :seen]) location)
      (print (str " " (:desc room))))
    (println)
    (update-in state [:adventurer :seen] conj location)))

(defn go
  "Move in direction dir, if there is an exit that way."
  [state dir]
  (let [location (get-in state [:adventurer :location])
        dest (get-in state [:rooms location :dir dir])
        enemies (get-in state [:rooms location :enemies])]
    (cond
      (seq enemies) (do
                      (println "There are still enemies here; you can't leave!")
                      state)
      (and (= dir :north) (= location :open_fields)) (do
                                                       (println "You are not allowed to go back, the campfire has been caved in.")
                                                       state)
      (nil? dest) (do
                    (println "You can't go that way.")
                    state)
      :else
      (let [new-state (assoc-in state [:adventurer :location] dest)]
        (doseq [item (get-in new-state [:adventurer :seen])]
          (println item))
        new-state))))

;; seen_rooms gives you the list of rooms that the player has been to
;; location gives you 
(defn examine [state]
  (let [location (get-in state [:adventurer :location])
        seen_rooms (get-in state [:adventurer :visited])
        items (get-in state [:rooms location :contents])
        weapon (some #(when (= (:location %) location) %) weapons)
        in_battle (get-in state [:adventurer :in_battle?])]

    (cond
      in_battle
      (do
        (println "You cannot see anything around you, there are enemies in front of you!") state)
      (not (contains? seen_rooms location))
      (do
        (if (and (empty? items) (nil? weapon))
          (do
            (println "There is nothing to examine")
            (update-in state [:adventurer :visited] conj location))
          (let [new_state (-> state
                              (update-in [:adventurer :inventory] into items)
                              (update-in [:adventurer :visited] conj location))]
            (if (seq items)
              (println "You found some items on the ground."))
            (if weapon
              (do
                (println "You found a weapon!")
                (assoc-in new_state [:adventurer :weapon] weapon))
              new_state))))
      (contains? seen_rooms location)
      (do
        (println "You have looted everything in this room")
        state)
      :else
      (do (println "There is nothing to examine") state))))



(defn check_inventory [state]
  (let [items (get-in state [:adventurer :inventory]) 
        in_battle (get-in state [:adventurer :in_battle?])]
    (cond
      in_battle
      (do
        (println "You cannot check your inventory in battle"))
      (empty? items)
      (do
        (println "You have nothing, go get some junk bum!"))
      (not (empty? items))
      (do
        (println "You have these items:")
        (doseq [item (butlast items)]
          (println (name item) "\n"))
        (println (name (last items)))
        (println "Use it wisely"))))
  state)

;; here the idea will be to be used when the player attacks an enemy
(defn choose_attack [state enemy_idx]
  (let [damage (+ (get-in state [:adventurer :weapon :damage]) (get-in state [:adventurer :attack])) 
        location (get-in state [:adventurer :location])
        enemies (get-in state [:rooms location :enemies])
        enemy_list_size (count enemies)
        enemy_idx (parse-long (name enemy_idx))
        curr_state (get-in state [:adventurer :in_battle?])]
;;valid enemy or not
    (if
     (or (nil? enemy_idx) (>= enemy_idx enemy_list_size) (< enemy_idx 0) (= curr_state false)) 
      (do
        (println "You swung your weapon, but somehow there was nothing there!") state)
      (do
        (println "You dealt" damage "damage!")
        (let [damaged_state (update-in state [:rooms location :enemies enemy_idx :health] - damage)
              damaged-enemies (get-in damaged_state [:rooms location :enemies])
              _ (Thread/sleep 1000)
              _ (doseq [enemy damaged-enemies]
                  (let [enemy_name (get enemy :name)
                        enemy_health (get enemy :health)]
                    (println "A" enemy_name "has" enemy_health "left")))
              _ (Thread/sleep 1000)
              new_state
              (reduce
               (fn [current-state [idx enemy]]

                 (let [attack_list (:attack_descs enemy)
                       attack_amount (count attack_list)
                       chosen_attack (rand-int attack_amount)
                       attack_damage (get (:attacks enemy) chosen_attack)
                       attack_desc (get attack_list chosen_attack)
                       enemy_health (:health enemy)]
                   (if (> enemy_health 0)
                     (do
                       (println attack_desc)
                       (Thread/sleep 1000)
                       (update-in current-state [:adventurer :health_left] - attack_damage))
                     (update-in current-state [:rooms location :enemies] remove_here idx))))
               damaged_state
               (map-indexed vector damaged-enemies))]



          ;; checks after the enemy attack
          (cond
            ;; this check is checking if the battle is over, so the battle ends (win condition)
            (empty? (get-in new_state [:rooms location :enemies]))
            (do
             (println "You won!")
             (assoc-in new_state [:adventurer :in_battle?] false))
            
            ;; this check will do whenever the player is alive and at least one enemy is still alive in the
            ;; current room
            (> (get-in new_state [:adventurer :health_left]) 0)
            (do (println "You have" (get-in new_state [:adventurer :health_left]) "/"
                         (get-in new_state [:adventurer :total_health]) "health left") new_state)
            
            ;; this is the check that decides when the player dies, reseting the rooms, the player room,
            ;; basically everything except for their level
            :else
            (do
              (println "You died!")
              (-> (merge new_state init-state)
                  (assoc-in [:adventurer :location] :foyer)
                  (assoc-in [:adventurer :health_left] (get-in new_state [:adventurer :total_health]))
                  (assoc-in [:adventurer :in_battle?] false)
                  (assoc-in [:adventurer :inventory] #{})
                  (assoc-in [:adventurer :weapon] wood_sword)
                  (assoc-in [:adventurer :seen] #{})
                  (assoc-in [:adventurer :visited] #{})))))))))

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
    [:inventory]   (check_inventory state)
    [:i]           (check_inventory state)
    [:battle]      (battle_state state)
    [:attack index] (choose_attack state index)
    
    ;; TODO:  examine, take, drop, ...
    [:quit]        (quit state)
    :else          (do (println "I don't understand.") state)))

;; # Main loop

(defn -main
  "Initialize the adventure.  Run with `clojure -M:run`."
  [& args]
  (loop [state init-state]
    (let [state (status state)
          _ (if (false? (get-in state [:adventurer :in_battle?]))
              (println "What do you want to do? [south, north, west, east, inventory, examine, or battle if in the presence of an enemy]")
              (println "What do you want to do? ['attack 0', 'attack 1', etc.., or heal]")
              )

          _ (print "> ")
          _ (flush)
          line (read-line)]
      (if (nil? line)                     ; end of input (Ctrl+D)
        (quit state)
        (let [new-state (respond state (canonicalize line))]
          (when-not (:done new-state)
            (recur (update-in new-state [:adventurer :tick] inc))))))))
