# Fauna & Orchestra NeoForge 1.21.1

## v3.1.2

Hello again! This is small hotfix for some bugs that have come to my attention :)

* **Fixed**:
  * The *mysterious character*  and *player canons* finally should copy the player's skin.
  * The *player canons* despawn and duplication bugs should be fixed.
  * The *Floral Fumes* recipe now uses Water Fuel (the JEI showed fire).
  * A small visual bug with the *Macaw White Tuxedo* texture has been fixed.
  * The *Emperor Penguin* doesn't crash now if it attacks you. *(Forge only)*

## v3.1.1

Hi! So I've took my time to fix **a lot of bugs**, so please download this version! It's also got a *spooky* suprise (For Christmas it will be more than an easter egg, don't worry)...
* **Added**:
  * All animals have a **config parameter** now for their: spawn weight, min group size, max group size and biomes they spawn in. All in the config file of the mod!
  * On October 31st, all animals will have a **pumpkin** on their head!
    * This can be disabled in the config file

* **Fixed**:
  * The Melomancy Cauldron can now have up to **6 items** (the Everfruit and Biosonic Ingot could not be crafted).
  * Some fixes regarding duplicates and missing items for the **Natural Recipes** have been fixed. 
  * The **Termite Chest** now drops its contents when destroyed.
  * Other minor changes.

## v3.1.0

Here is the newest **v3.1.0** update, which comes with a handful of content and bug fixes! These numbered versions will act as *drops*, since the v4.0.0 is still far away from being developed.
* **Added**
  * **Termites!** Meet your newest tiny friends: after getting one, it'll collect the *Liquid Music* from your *Listeners* and deposit them in a Chest!
  * **Termite Queen!** The Termite Queen seems to have lost her children... can you help her find them?
  * **New myth!**: A new legendary item has arrived... I heard it comes from an opera? Talk to Dan B. for more details!
  * **New musical item, Everjelly!** You can now give a second life to your musicians so that they'll never die!
  * **New instrument, the Harmonica**! Only players can play it though.

* **Changed**:
  * **Discord Recipes and JEI**: You can now check the Discord recipes if you have JEI installed!
    * *For the modders: The Discord Recipes are no longer hard-coded and can be added as JSON files*.
  * **Cotton** and Cotton Seeds is compostable now!
  * The Butterfly health has been decreased.
  * The Quirky Frog can now be found using the **Sound Sensor** under 'Baton'.
  * The Imaginal Disk myth now uses the *Ice Bucket Challenge* instead of the *Hot Stuff* one.

* **Fixed**:
  * **SFX sounds**: All sound efects are now *mono* instead of stereo. You should notice the difference, especially with the Baby Penguin ambient sounds.
  * The Mailbox no longer sends the Mailbird if it's empty.

## v3.0.3

While backporting Fauna & Orchestra to Forge 1.20.1 I found some bugs and fixes that will help you all!
* **Fixed**:
   * Fixed Symphonia typos
   * The Sea Lion (Drums) can be found with the Sound Sensor now
   * Fixed The Great Composer laugh attack bug
   * Added the biomes where the Inn spawns to the Symphonia guide
   * Fixed Macaw clipping cape
   * Fixed Mailbox server crash
   * The Feed The Beast Advancement can now be unlocked
   * The Frog Flute now has cooldown

## v3.0.2

Having problems with Fauna & Orchestra v3.0.0 not working on multiplayer servers? This update fixes that!
* **Fixed:**
  * The newest update should now work on Multiplayer!

## v3.0.1

A small-but-not-really patch update!
* **Added**:
  * If you _shift and right click_ a Worker Koala with Shears you can remove their assigned Kit (if they have one).
* **Fixed**
  * The Fake Denim advancement has been fixed.
  * The Natural Recipes cooking times and Mailbird sending time have been updated to their actual times. The ones in the v3.0.0 update were the testing ones which I forgot to change for the release _(sorry!)_
  * **Important: The following blocks have had their internal logic changed for better game performance. For that reason, their data and state will be reset after the update. My advice is to save or finish whatever you're doing before updating!**
    * Tip Case _(the tip count)_
    * Mailbox _(the bird being away)_
    * Listener and Listener Container _(the droplet count)_
    * Discorded Flower _(the hunger)_
    * Flora Enhancer _(the humidity)_
    * Discord Nuclei _(the essence and instability)_
  * If any of these blocks have strange behaviors after being reset, the simplest solution is to break and place them again. Any problem should be solved!

## v3.0.0

**Added**:
  * The Jazzy Dammys: Meet a new jazz band, the Jazzy Dammys, playing in the Inns around the world!
  * New Structures:
    * The Inn: Where you can find the new jazz band alongside animals and a butler koala!
    * The Mothers Pond: A lovely pond that spawns on the mountains, which has a secret...
  * Animal costumes: Dress up your orchestra with the new costumes and headwear!
  * The Sea Lion: Your orchestra can now have a drummer!
  * Natural Recipes: A new crafting recipe which will help you bond with all the new creatures around the world!
  * Koala Workers: There are lots of koalas around the world, some of whom will gladly help you with some tasks at home. No more farming, melomancing or sewing!
  * Animal updates: Most animals (Lemurs and Sea Lions will recieve love soon) have new behaviors, including breeding!
  * New melomancy items: The mysterious Everfruit, the Biosonic Dirk... and much more!
  * 3 new sheet music: There are 10 songs now!
  * JEI Compatibility for both Melomancy and Natural Recipes! Much more intuitive than the Symphonia written recipes, right? (they're still in there, though!)

**Changed**:
  * Travelling Musicians (The Ringtails, The Jazzy Dammysâ¦) can't normally be pushed now unless they're spawned with an egg
  * Musical Animals sometimes now stop and listen to the Travelling Musicians

**Fixed**:
  * Improved overall performance
  * Fixed music not playing if you log in near musicians (your Orchestra, the Ringtails, the Jazzy Dammysâ¦)
  * The Briefcase now properly stores all the musicians data
  * The Dance of the Little Swans Conductor Baton Effect (attacking nearby monsters) no longer hurts musicians
  * The Symphonia Wisdom item now actually unlocks the entire book

**Known Bugs**:
  * I will fix ASAP a bug related to the Discord Nuclei and Flora Enhancer. It shouldn't affect you directly, though.

## v2.0.11

In order to celebrate **Fauna & Orchestra's 1.20.1 Forge Release**, I've made some QoL updates and little bug fixes, alongside a little sneak peek of the next update!

* **Added**:
  * Animal Variants! You can now encounter _Orchid Mantises_ in Cherry Groves.

* **Changed**:
  * Ringtails now don't spawn _as often_.
  * Fixed Ginkgo Biloba Leaves _Fortune III_ bug.
  * Penguins now should _spawn_ more often.
  * Quirky Frog and Mantis now should _spawn_ where the guide says.
  * The Cauldron now shouldn't randomly _consume some items_ when claiming mix results.
  * The Boogie Fruit _can now be eaten_ for a Choreomania effect.
  * The Boogie Bomb now _lasts more time_.
  * The Great Composer now doesn't suffocate himself and the "ping-pong attack" is now slightly slower.

## v2.0.10

I think this might be the last bug fix! _(or I hope so...)_
* **Changed**
  * The Discord Nuclei only worked in creative. (???)
  * Singing Sproutlings crashed multiplayer when played the Sound of the Species.
  * The Great Composer now doesn't resurrect if the gravestone is opened.
  * Adjusted some food numbers of the Discorded Flower.
  * Adjusted some damage numbers of The Great Composer.
  * Added some SFX and VFX to The Great Composer.
  * The Koala now should always wake up when an instrument is played in multiplayer.
  * The Koala shouldn't spawn stuck in walls.

## v2.0.9

Once again, multiplayer caused some client-server bugs. I'm also making some QOL fixes:
* **Changed**:
  * Pan Flute now works on multiplayer
  * Increased chance of a Singing Crop dropping a Singing Seed
  * Increased durability of the Butterfly Net from 32 to 48
  * The Melomancy Cauldron doesn't consume the Buckets now
  * Fixed some typos and clarified some entries in the Symponia guide
  * Added hurt and death sounds to Koala entity

## v2.0.8

Once again, I'm fixing multiplayer bugs (crashes!) and a pretty important typo.
* **Changed**
  * Corrected the **Amplifier Crystal recipe** in both JEI and Symphonia: it's _2x Steelsonic Ingots_ not _3x_.
  * The **Voice Vessel** no longer crashes servers. Sorry for that!
  * The audio files have been compressed. The mod isn't as heavy as before!

## v2.0.7

Fixed a little problem with Wandering Notes.
* **Changed**:
  * Wandering Notes now properly spawn in multiplayer and around the conductor.
  * They also don't collide with other entities.

## v2.0.6

* **Changed**
  * Added _JEI compatibility_! It's kind of lame right now (they're descriptions) since I don't have much time. I'll improve the GUI eventually.
  * Changed _Symphonia recipe_ to a simple one.
  * Changed _some recipes_ (like the Listener) from oak log to simply logs.
  * Mantis _don't get angry_ at other players when tamed.
  * Fixed the _entry progression_ so it isn't as overwhelming.
  * Fixed some _typos_ in the Symphonia

## v2.0.5

Another quick fix, mostly for multiplayer! It gives a lot of problems...
* **Changed**
  * Fixed some multiplayer advancement-related issues.
  * Lowered the volume of the Penguin and Mantis

## v2.0.4

Once again, I'm improving animal spawn compatibility with other mods.

*   **Changed**
    *   Now animals use neoforge tags for spawning

## v2.0.3

Quick hotfix, again! (Let's hope this is the last one)
* **Changed**
  * Koalas now spawn in *multiplayer*, it only worked in singleplayer.
  * Final boss music now works better

## v2.0.2

QoL update!

*   **Changed**
    *   Added **Spanish translation** to Symphonia!
    *   **Dam Blocks** can be insta-destroyed with a Sword
    *   Faust & Orion's **gold requirement** has been reduced from 16 -> 6 and 32 -> 24.
    * **Frogs** now spawn in Dark Forests and Mangrove Swamps + more frequently.
    * **Mantises** now also spawn in Swamps, Cherry Groves and Lush Caves.
    * **Koalas** no longer despawn!
    * **Koalas** can now be found in _Desert Pyramids, Jungle Temples and Igloos_.
    * There's been added an option in the **Config file** to **deactivate the mysterious character scene** and recieve the guide right away.

## v2.0.1

Quick hotfix!

*   **Changed**
    *   The Requiem of Resurrection can actually be crafted now!
    *   Frogs are more likely to sing together now.
    *   A help message is shown when tried to attack The Great Composer

## v2.0.0

Fauna & Orchestra v2.0.0 has been released!

- **Why v2.0.0? Wasn't it supposed to be v1.1.0?**
  It's true! When I started on the update it was going to beÂ much smaller than what it ended up being. But I was having so much fun programming, I couldn't stop! It has slightly changed what the mod is about, but it's a change big enough for the number bump.


- **Added:**
  - Story: An strange character meets you at the beginning warning you about the wonders of this musical world as well as its terrors. The strange figure gives youÂ Symphonia, the guide of the mod, and disappears.
  - NPCs: Meet new lovely characters, such as Faust & Orion!
  - New advancements!
  - New animals: Lemurs, Beavers and Butterflies have been added as well as many other more special creatures!
  - New musical items: Boogie Bomb, Boogie Fruit... and many more!
  - New sheet music: There are 7 different songs now!
  - New boss?
- **Changed**
  - Frogs no longer spawn in rivers. Beavers do!
  - Parrots now dance with the orchestras
  - Briefcase can hold up to 6 animals

## v1.0.3

I wanted to fix a few bugs and add the achievement tree while I keep working on v1.1.0! Let's say it has more content than I had planned :)

Added:

*   Fauna & Orchestra achievement tree! There's just one for the time being, but more will come with v1.1.0!

Fixed:

*   Musicians now only start to play the instrument when the music starts.
*   The frog stops conducting if you take the musicians with the briefcase.

Acknowledged:

*   The penguin sound may be too loud and seems to be heard further than it should. I've not found the issue yet but I'll keep looking.

## v1.0.2

Fixed:
* Fauna & Orchestra now works on multiplayer servers!
* Volume is now saved when you close the world.

## v1.0.1

Added:
* Spanish translation

Fixed:
* Mantis had a weird transition between animations
* Frogs used to get stuck sometimes when leaping
* Frogs are more likely to form a choir
* Frogs now stop singing when you hit the conductor
* Red Pandas and Macaws are now more likely to spawn in groups of 3

## v1.0.0

Added:
* Five new animals: Mantis, Red Panda, Baby Penguin, Macaw and Quirky Frog.
  * The first four can be tamed with musical instruments. The latter must be given a baton when it's conducting a frog choir.
* Seven new items: Violin, Double Bass, Flute, Keytar, Baton, Briefcase and Bach's Air Sheet Music.
* Added Orchestra with 4 musicians and 1 conductor.
