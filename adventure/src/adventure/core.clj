(ns adventure.core
  (:require [clojure.string :as str]
            [clojure.core.match :refer [match]]))

;; # Adventure
;;

;; # The world

;; Enemies to attack
;; The first value is the enemy (mostly for code readibility), the second is the enemy description,
;; third is the attack descriptions and the final one is the actual damage values

;; rand ints

;;xp values for each level needed to level up

(defrecord XP_Values [levels values])
(def levels (->XP_Values [0 1 2 3 4 5 6 7 8 9 10] [10 20 30 50 100 175 250 350 500 780 1000]))

;; all enemies, their stats and descriptions
(defrecord Enemy [name desc attack_descs attacks health xp])

(def grue (->Enemy "Grue" "The ghose figure floats above the ground, staring at you from the distance"
                   {0 "A grue swings at you, dealing 1 damage"
                    1 "A grue projects its shadow towards you, dealing 2 damage"}
                   {0 1
                    1 2} 3 5))

(def mimic (->Enemy "Mimic" "There is a chest there, but it seems off, the mimic lunges!"
                    {0 "The mimic lunges at you, ripping you to pieces, dealing 5 damage"}
                    {0 5} 40 1))

(def man-eating-flower (->Enemy "Man Eater" "There are flowers wrigling their vines in your direction!"
                    {0 "The flower nips at your knees, dealing 1 damage"
                     1 "The flower wraps its vines around you, slashing you to bits, dealing 3 damage"}
                    {0 1
                     1 3} 5 5))

(def the-oak-tree (->Enemy "The Big Oak" "There is a giant oak here, its stature stares above you, seems like it is guarding something!"
                    {0 "The tree slides its branches at you, knocking you off your feet, dealing 2 damage!"}
                    {0 2} 10 15))

(def tiny-sprout (->Enemy "Ankle-Biting Sprout" "Too many tiny sprouts are at your ankles!"
                           {0 "A tiny sprout nibbles your ankles, dealing 1 damage!"}
                           {0 1} 2 2))

(def blue-slime (->Enemy "Blue Slime" "There is a giant oak here, its stature stares above you, seems like it is guarding something!"
                           {0 "A blue slime jumps at you, continuously, dealing 2 damage!"}
                           {0 2} 8 10))

(def king-slime (->Enemy "King Slime" "A huge sliime jumps at you, its crown gleaming with a ruby in the sky!"
                         {0 "The king slime summons other slimes, which deal 2 damage!"
                          1 "The king slime summons other slimes, which deal 2 damage!"
                          2 "A ninja inside the giant slime summons a shuriken from the sky, slashing you, dealing 4 damage!"
                          3 "The king slime jumps into the air, crushing you as it falls down, dealing 3 damage!"}
                         {0 2
                          1 2
                          2 4
                          3 3} 15 20))

;; Weapon object, helps the player deal more damage
(defrecord Weapon [name damage location])

;; the weapons in the game
(def wood_sword (->Weapon "Wooden Sword" 1 :foyer))
(def zombie_arm (->Weapon "Zombie Arm" 2 :loot_room_2))
(def beam_sword (->Weapon "Beam Sword" 5 :loot_room_1))
(def starfury (->Weapon "Starfury" 3 :king_slime))
(def weapons [wood_sword zombie_arm beam_sword])


;; each room, their descriptions, contents, enemies and id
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
                 :conains_weapon? true
                 :to_battle? true
                 :enemies [mimic]
                 :id 3}
   :open_fields {:desc "You have stepped from the resting grounds and feel the sun beaming on your face. The world in front of you is huge, grass at your feet and flowers glowing in front of you. You see a sign that says 'Don't mess with the eyes'. Weird."
                 :title "the open flower fields"
                 :dir {:west :man_eating_flowers
                       :east :the_big_tree
                       :south :sprout_field}
                 :contents #{:old-key}
                 :conains_weapon? false
                 :to_battle? false
                 :enemies []
                 :id 4}
   :man_eating_flowers {:desc "The field seems to go on forever, but it seems like the flowers are moving. The wind is light, but the marigolds are vibrating. You feel nibbling at your feet. The flowers are alive!"
                        :title "in a field of tiny marigolds"
                        :dir {:east :open_fields}
                        :contents #{}
                        :contains_weapon? false
                        :to_battle? true
                        :enemies [man-eating-flower man-eating-flower]
                        :id 5}
   :the_big_tree {:desc "As you contine down the plains, a big oak tree seems to be swaying in the wind. You walk up as you notice that there is red fruit in its leaves. As you pick it, you feel wooden eyes staring at you. The tree is staring..."
                  :title "staring a giant oak tree"
                  :dir {:west :open_fields
                        :south :loot_room_2
                        :conains_weapon? false}
                  :contents #{}
                  :contains_weapon? false
                  :to_battle? true
                  :enemies [the-oak-tree]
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
                  :to_battle? true
                  :enemies [tiny-sprout tiny-sprout tiny-sprout tiny-sprout]
                  :id 8}
   :slime_fall {:desc "As you get deeper and deeper into the fields, you notice gelatin starting to fall from the sky. It seems that slime is falling, and you are caught in the middle. Three slimes land on your head. You are being attacked!"
                :title "being swarmed by flying slimes"
                :dir {:north :sprout_field
                      :south :king_slime}
                :contents #{}
                :conains_weapon? false
                :to_battle? true
                :enemies []
                :id 9}
   :king_slime {:desc "Finally, after spaying the slimes in your path, you feel the ground rumble, birds are flying away. It feels like the earth is shaking. A slime the size of a house has fallen right in front of you. 
There's a crown with sparkling jewels on top of its head. Its presence makes you shiver, you are in for the fight of your life!"
                :title "in front of the king himself, King Slime!"
                :dir {:north :slime_fall}
                :contents #{}
                :conains_weapon? true
                :to_battle? true
                :enemies [king-slime]
                :id 10}})

;; helpers
(defn remove_here [n idx]
  (into (subvec n 0 idx) (subvec n (inc idx)))
  )

(def init-items
  {:raw-egg {:desc "This is a raw egg.  You probably want to cook it before eating it."
             :name "a raw egg"}
   :old-key {:desc "This is a key that could be used somewhere in the future (unused yet)"
             :name "an old key"}}
)


(def init-adventurer
  {:location :foyer
   :inventory #{}
   :tick 0
   :total_health 10
   :health_left 10
   :attack 0
   :level 0
   :xp 0
   :heal_amount 3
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

;; battle_state initiates the fight when you call battle in a room with an active enemy. This will not proc if there is no enemy or
;; you are already in battle
(defn battle_state [state]
  "puts you into battle"
  (let [location (get-in state [:adventurer :location])
        enemies (get-in state [:rooms location :enemies])
        curr (get-in state [:adventurer :in_battle?])]
    (if (or (= curr true) (empty? enemies))
      (do
        (println "There are no enemies here or you are already in battle") state)
      (do
        (println "You have encountered something! You have encountered:")
        (doseq [enemy enemies]
          (println (:name enemy)))
        (assoc-in state [:adventurer :in_battle?] true)))))



;; basically status tells you where you are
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

;; go determines where you go when you say "south, west, north or east"
;; some blockades are in place to avoid cheating
;; you are no allowed to move in the presence of an enemy in the same room
(defn go
  "Move in direction dir, if there is an exit that way."
  [state dir]
  (let [location (get-in state [:adventurer :location])
        dest (get-in state [:rooms location :dir dir])
        enemies (get-in state [:rooms location :enemies])
        total_health (get-in state [:adventurer :total_health])]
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
      (let [moved-state (assoc-in state [:adventurer :location] dest)
            new-state (if (= dest :rest_zone_1)
                        (assoc-in moved-state [:adventurer :health_left] total_health)
                        moved-state)]
        (doseq [item (get-in new-state [:adventurer :seen])]
          (println item))
        new-state))))

;; seen_rooms gives you the list of rooms that the player has been to
;; location gives you


;; examine is active when you call 'examine' and won't proc in battle. This will give you the ability
;; to pick items and weapons if any are on the ground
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


;; check inventory is called when you call 'inventory', but won't proc in battle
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

;; once in battle, choose_attack will proc when you call attack 0, 1, etc. The location of the enemy in said arrangement will be attacked
;; this function takes care of the entire turn, dealing your damage, then the enemy's damage back to you
;; note that this won't proc outside of battle.
;; Once you are both attacked, the battle will end if you are all the enemies dies. Once
;; you die, you will keep your levels, but will reset back to the foyer with your wooden sword.
;; If all enemies die, you get the xp and move on.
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
                    (println "A" enemy_name "has" enemy_health " health left")))
              _ (Thread/sleep 1000)
              new_state
              ;; iteration through all the enemy attacks, all attacking you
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
            ;;this also computes their level after, and sees if the character also levels up
            (empty? (get-in new_state [:rooms location :enemies]))
            (do 
              ;;note that the way I am setting this up, you level up, but the excess xp will be discarded
              ;;you will never level up twice in a row.
              (let [battle-xp (reduce + 0 (map :xp enemies))
                    current-xp (get-in new_state [:adventurer :xp])
                    total-xp (+ current-xp battle-xp)
                    level (get-in new_state [:adventurer :level])
                    xp-to-next-level (get-in levels [:values level])
                    won-state (assoc-in new_state [:adventurer :in_battle?] false)]
                (println "You won! You got" battle-xp "xp!")
                ;; checking if you leveled up
                (if (and xp-to-next-level (>= total-xp xp-to-next-level))
                  (do
                    (println "You leveled up to level" (+ level 1) "!")
                    (-> won-state
                        (update-in [:adventurer :level] inc)
                        (assoc-in [:adventurer :xp] 0)
                        (update-in [:adventurer :attack] inc)
                        (update-in [:adventurer :total_health] + 5)))
                  (assoc-in won-state [:adventurer :xp] total-xp))))
            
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
                  (assoc-in [:adventurer :xp] (get-in new_state [:adventurer :xp]))
                  (assoc-in [:adventurer :visited] #{})))))))))


;; choose_heal is almost the same as choose_attack, just healing instead, going through your turn
;; then the enemies'. You will heal first, obviously, then the enemy will attack. There
;; are no xp checks and level checks, because you will never win on a heal (there are no damaging effects to warrant this)
;; same thing applies as you can't heal yourself outside of battle. 
(defn choose_heal [state]
  (let [location (get-in state [:adventurer :location])
        enemies (get-in state [:rooms location :enemies])
        in-battle? (get-in state [:adventurer :in_battle?])
        current-health (get-in state [:adventurer :health_left])
        total-health (get-in state [:adventurer :total_health])
        heal-amount (+ (get-in state [:adventurer :heal_amount]) (get-in state [:adventurer :level]))
        actual-heal (min heal-amount (max 0 (- total-health current-health)))
        healed-state (update-in state [:adventurer :health_left] + actual-heal)]
    (if-not in-battle?
      (do
        (println "You can only heal during battle.")
        state)
      (do
        (println "You healed" actual-heal "health!")
        (let [new-state
              ;; iteration of enemy turns
              (reduce
               (fn [current-state [idx enemy]]
                 (let [attack-list (:attack_descs enemy)
                       attack-amount (count attack-list)
                       chosen-attack (rand-int attack-amount)
                       attack-damage (get (:attacks enemy) chosen-attack)
                       attack-desc (get attack-list chosen-attack)
                       enemy-health (:health enemy)]
                   ;; same check is in choose_attack, an enemy can't deal damage if it is dead that turn.
                   ;; This check just is applied before the enemy is taken out fo the picture
                   (if (> enemy-health 0)
                     (do
                       (println attack-desc)
                       (Thread/sleep 1000)
                       (update-in current-state [:adventurer :health_left] - attack-damage))
                     (update-in current-state [:rooms location :enemies] remove_here idx)))) healed-state (map-indexed vector enemies))]
          ;; check, making sure you and the enemy have some health left
          (if (> (get-in new-state [:adventurer :health_left]) 0)
            (do
              (println "You have" (get-in new-state [:adventurer :health_left]) "/"
                       (get-in new-state [:adventurer :total_health]) "health left")
              new-state)
            ;; death state, same inside of choose_attack
            (do
              (println "You died!")
              (-> (merge new-state init-state)
                  (assoc-in [:adventurer :location] :foyer)
                  (assoc-in [:adventurer :health_left] (get-in new-state [:adventurer :total_health]))
                  (assoc-in [:adventurer :in_battle?] false)
                  (assoc-in [:adventurer :inventory] #{})
                  (assoc-in [:adventurer :weapon] wood_sword)
                  (assoc-in [:adventurer :seen] #{})
                  (assoc-in [:adventurer :xp] (get-in new-state [:adventurer :xp]))
                  (assoc-in [:adventurer :visited] #{})))))))))


;; leaving the game (ctrl + c)
(defn quit [state]
  (println "Goodbye!")
  (assoc state :done true))

;; # Dispatch

;; list of commands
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
    [:heal]        (choose_heal state)
    
    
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
