# Changelog

All notable changes to Hempdustry are recorded here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and the project follows
[Semantic Versioning](https://semver.org/). Jars are versioned `MAJOR.MINOR.PATCH+MCVERSION`, so
`2.0.0+1.21.11` is release 2.0.0 built for Minecraft 1.21.11. A pre-release carries its tag in the
same place: `2.0.0-beta+1.21.11` sorts *before* `2.0.0+1.21.11`, which is what lets a player on the
beta be told when the release lands.

## [Unreleased]

### Added

- **The hotbox.** Smoke breathed out in a closed room hangs there, each puff in the colour of its strain's terpene. Any
  room will do, a greenhouse too, up to 200 blocks of air; about four hits make it hazy, and a vaporizer's count half.
  Open a door, a trapdoor or a window and it clears in about three seconds; left shut, it thins after a few minutes.
- **A passive high.** Stay fifty seconds in the haze of something with THC and you get Hunger and Slowness while you are
  in it, with now and then ten seconds of something good. CBD smoke only colours the room, and if you are already high
  from what you smoked or ate, it adds nothing.
- **The Grow Fan clears smoke.** Smoke and vapour drift down its lane and thin out at its end or at a wall, and while one
  runs in a room, no haze builds up there.
- Three settings for it: `world.hotbox`, `effects.passiveHigh`, and each player's own `client.haze`, which hides the haze.

### Fixed

- **On NeoForge, a growth step from bone meal in a player's hand counts once.** The plant could take the step it had just
  made for another mod's and go through it again: every risk of stress was rolled twice, so a very resistant plant that
  lost its lamp was stressed nearly as often as a merely resistant one, and ripening on bone meal used up two charges
  of the Grow Pot or the Hydro Tray instead of one. Plants that grow by themselves and dispensers were not affected.

## [2.2.1+26.4.1] — 2026-12-25

2.2.1 for Minecraft 26.4.1, on Fabric and NeoForge: everything in [2.2.1+26.3], and the changes below. A world
from 2.2.1+26.3 opens on it and keeps everything in it.

It asks for Fabric Loader 0.20.0 and Fabric API 0.169.5 or newer, or for NeoForge 26.4.1.5-beta or newer: NeoForge for
26.4.1 is still a beta.

### Added — on Minecraft 26.4.1

- **The new ice cools an Ice-o-lator.** Packed ice bricks and chiseled packed ice wash as fast as packed ice, and
  brittle ice as fast as plain ice. No lamp melts brittle ice, but it breaks if you walk on it, and the wash stops with
  it. Slabs, stairs and walls of packed ice bricks, icicles and ice crystals don't count. The recipe pages show the new
  blocks in turn with packed and plain ice.
- **Wild hemp in Terralith 3.0's biomes.** Terralith 3.0 dropped some of the biomes wild hemp grew in, both sakura
  biomes and the wintry forests among them. Ruderalis now grows in its new Tundra, and twice as often in its new Old
  Growth Snowy Taiga, and Cherry Wine in the Blooming Valley. Of the biomes 2.2.1+26.3 names, the Hot Shrubland and the
  White Mesa are gone from its worlds; Lemon Haze keeps its others. New chunks only.
- **Hemp seeds in Moog's Missing Villages and Structory.** Moog's houses keep a village house's seeds (1 in 10):
  Purple Kush in the jungle and the swamp, the strains found everywhere in the dark oak village's houses and farm. So
  do the farmer's chests in Structory's barns, camps and farm ruins. Under the existing `loot.chestSeeds` switch.
- **Kaleidoscope Cookery's stove heats the Infuser and the Hemp Press** while it is lit, on Fabric.
- **Mekanism on NeoForge**, whose first 26.4.1 build is an alpha: the Crusher makes two bio fuel of a hemp bud, a leaf or
  a stem. The Fuelwood Heater, the Resistive Heater, the Energized Smelter, the Smelting Factories, the Heat Generator
  and the Gas-Burning Generator heat the Infuser and the Hemp Press while they run.
- **Hemp fibre is a Silent Gear material**, on NeoForge, with the values Minecraft 1.21.1 has. As a binding it gives a
  tenth more armour durability and Flexible II; as a cord, a tenth more ranged damage and no draw speed.

### Changed — on Minecraft 26.4.1

- **A dispenser pours any milk into an Infuser**, every milk the tub takes by hand, another mod's included. Up to 26.3 it
  poured vanilla's and hemp milk only. Another mod's shears that a datapack adds to `#c:tools/shear` trim hemp from a
  dispenser at the next `/reload`, with no restart.

### Fixed — on Minecraft 26.4.1

- **A server could crash while new land generated** ("Exception ticking world"), when the game saved a chunk holding a
  wild hemp plant at the moment the chunk was made. Rare, and not new: 2.2.1+26.3 can do it too.
- **Wild hemp of two or more blocks stands whole under a low ceiling.** In a gap exactly as high as the plant only its
  root grew, and it often vanished as the chunk loaded: about one wild Echo OG in a hundred. Beldía, Warped Kush,
  Crimson Weed and Ender Haze grow the same way. New chunks only.
- **Cooking for Blockheads' ovens heat the Infuser and the Hemp Press while they burn**, as 2.2.1 already promised. An
  oven never shows its fire in its block state, the only place we looked, so it stayed cold to both.
- **French**: the recipe viewer's pages for the Grow Fan, the Dehumidifier, the UV-C Lamp and the Grow Lamp fit without
  scrolling.

## [2.2.1+26.3] — 2026-12-23

Better support for other mods, for modpacks. Pipes and Create's pumps water the grow room, other mods' burners heat
the machines, their villages and chests keep hemp seeds, and wild hemp has homes in the biomes of Terralith, Biomes O'
Plenty, Wilder Wild, BetterEnd, BetterNether, Incendium, Enderscape and Climate Rivers. On Fabric, Create Fly's
machines work hemp, and the mod asks for an older loader and Fabric API, so it goes into more packs. And a few fixes. In
German and Russian the names of the new tags read in English until their translators have read them; Russian is
still incomplete. A 2.2.0 world opens on 2.2.1 with nothing to do.

### Added

- **Pipes water the grow room.** Any mod's pipe can now fill a Hydro Tray with water, a level for each third of a
  bucket, as a bucket by hand fills its three, and never into a full one; water a Grow Pot once a bottle is in, and
  never a pot that is still wet, so a drip line left running cannot overwater it; and fill an empty Infuser once a
  bucket of milk is in, refused while the tub is full, so one milk still makes one cannabutter. Each takes whatever a
  pipe hands over, a slow pipe's or a Create pump's trickle included, and keeps what is paid until the measure is
  whole, through a restart too. Pipes only put in; nothing comes back out but the Dehumidifier's water, which can now
  be piped straight back into the trays. A pipe laid before the tray or the pot finds it the moment it is set down,
  without waiting for the chunk to reload.
- **Other mods' burners heat the Infuser and the Hemp Press.** Any mod's molten metal heats them as lava does,
  and so do these while they burn: Create's blaze burners (with a blaze in them), Crafts & Additions' liquid blaze
  burner, Diesel Generators' burner, Power Grid's basin heater and Alloyed's forge; Farmer's Delight's stove, My
  Nether's Delight's nether stove and blazier, Cultural Delights' oven and Cooking for Blockheads' ovens; BetterEnd's
  furnaces and smelter, BetterNether's furnaces, forge and fire bowls; The Graveyard's braziers; Brick Furnace's, Pride
  Furnaces' and Heater's; Tech Reborn's, Energized Power's and RFTools Power's furnaces, smelters and fuel generators,
  Powah's magmators and AgriTech's biomass burner; SecurityCraft's keypad furnaces, magma and lava cauldron, and
  Twilight Forest's cinder furnace and fiery blocks.
- **Wild hemp in Terralith's biomes.** Every Terralith biome was weighed for each wild strain, by its climate and by
  whether its ground lets the plant stand: Purple Kush now also grows in the Highlands, Lemon Haze in the Hot
  Shrubland, sparsely in Bryce Canyon and here and there in the White Mesa, the Painted Mountains and the Warped
  Mesa, and Ruderalis in the Shield Clearing. Purple Kush's caves now name Terralith's Underground Jungle by its
  right id, and the Savanna Badlands are decorated with Lemon Haze once instead of twice.
- **Ruderalis on Terralith's Yellowstone**, the cold plateau of spruce on coarse dirt and grass, as rarely as in
  vanilla's taigas.
- **Ditchweed along Climate Rivers' rivers.** Climate Rivers gives cold, lukewarm and warm rivers of its own, and
  widens them: its river biomes hold only the middle of the channel, while the banks belong to the land beside
  them, so in its worlds most riverbanks had no Ditchweed. Ditchweed started in one of its rivers now goes to the
  nearest bank of dirt within twelve blocks and grows there. Sand banks still grow none, as along any river.
  Vanilla's rivers are unchanged.
- **Wild hemp in modded worlds.** With BetterEnd, Ender Haze also grows wild in the Chorus Forest (on chorus
  nylium), the Dust Wastelands (on end stone dust), the Glowing Grasslands, the Megalake and the Neon Oasis (on end
  moss), and can be planted on end moss; with BetterNether, Warped Kush also grows in the Old Warped Woods.
- **Wild hemp in Biomes O' Plenty's biomes.** The strains that had no home there have one: Ruderalis in the Coniferous
  Forest, the Fir Clearing and the Tundra, and twice as often in the snowy Coniferous Forest and Fir Clearing, Cherry
  Wine in the Snowblossom Grove, and Ender Haze in the End Wilds, on algal end stone, where it can be planted too.
  Purple Kush also grows in the Tropics, Lemon Haze in the Lavender Field and more sparsely in the Shrubland and the
  Rocky Shrubland, and Ditchweed in the Forested Field.
- **Wild hemp in Wilder Wild's biomes.** Ditchweed grows in the Flower Field, Lemon Haze sparsely in the Arid Forest and
  the Parched Forest, and Ruderalis in the Birch Taiga, the Old Growth Birch Taiga and the Dark Taiga, and twice as
  often in the Snowy Old Growth Pine Taiga.
- **Warped Kush in Incendium's Inverted Forest**, on its warped nylium.
- **Ender Haze in Enderscape's Celestial Grove and Veiled Woodlands**, on celestial overgrowth and veiled end stone,
  where it can be planted too.
- **Create's machines work hemp**, with Create Fly on Fabric. The mixer makes hempcrete as it is really made, 2 stems,
  1 limestone and 250 mB of water for 2 hempcrete; the fan rets stems and washes Decarboxylated Hemp, each chemotype
  as itself; the crushing wheels break a retted stem into its fibre, the millstone grinds seed to hemp flour, a
  quarter more than by hand, and a retted stem goes into cardboard pulp. The saw strips a stem into 4 fibre, where Create
  took it for a log and sawed it into six hemp planks, which cost twelve stems each. The Mechanical Crafter makes the
  crafts that keep what goes into them, a block of CBD leaves or an edible.
- **Birds eat hemp seed.** Every hemp seed is food for Naturalist's birds, ostriches and turkeys, and tames and
  breeds Alex's Mobs' crows.
- **Hemp seeds in other mods' villages and chests.** The houses and farms of Choices of Towns and Villages, Repurposed
  Structures, It Takes a Pillage, Towns and Towers and Dungeons and Taverns keep a village house's seeds (1 in 10):
  the strains found everywhere in a house of no region, and the strain that grows wild nearby in a house of its region
  — Purple Kush in the jungle and the swamp, Lemon Haze in the badlands, Cherry Wine in a cherry grove, Ruderalis in
  the mountains, the Nether's strains in a crimson or warped house, and White Widow in a pale garden house. In
  Dungeons and Taverns that is Purple Kush in its jungle and swamp villages and the strains found everywhere in its
  birch and dappled forest villages and its witch villa's garden room; its fortress's inner rooms keep the Nether's
  seeds, as a fortress does, and its woodland mansion keeps the mansion's seeds at a third of the chance (it has far
  more chests). The barrel of Friends&Foes' beekeeper hut sometimes holds hemp fibre beside its string. All under the
  existing `loot` switches. Repurposed Structures copies other mods' loot from vanilla's village houses into its own,
  so its oak, birch, dark forest and giant taiga houses get their seeds that way, once, and some of its other houses
  get a vanilla house's seeds besides their own.
- **Advanced Loot Info shows what a ripe plant gives.** Its page for a bud crop now lists the buds and the Schwag
  that some of them spoil into, each with its chance at every level of Fortune, where it used to say the entry was
  not implemented.
- **More small hooks into other mods.** Hemp flour is in `c:flours` too, the name the newer mods read. Toasted hemp
  seed is a bait for Starcatcher, as quick to bite as a worm. With the mod Thief, a village guards its hemp bales as it
  does its hay.
  Hemp seed makes cooking oil in a pot with Rustic Delight, six seeds to two bottles.

### Changed

- **On Fabric, the mod asks for less.** Fabric Loader 0.19.5 and Fabric API 0.161.0 or newer will do, where it wanted
  Loader 0.20.1 and Fabric API 0.165.0. It now goes into packs such as Vanilla Perfected without updating either.
- **A piston no longer moves a Hydro Tray or a Grow Pot**, as it moves no machine: both now keep data of their own,
  what a pipe has paid toward the next level or bottle.
- **Ditchweed is now the commonest wild strain.** Besides its riverbanks, it grows in small clumps on the open
  plains, far from any water, as feral hemp does along field edges. New chunks only.
- **Wild Maui Wowie is easier to find.** It grows only where a warm sea is 3 to 6 blocks deep, and that is so little of
  the sea floor that hardly any grew. It is now tried eight times as often. It also grows in other mods' warm seas,
  wherever warm ocean ruins stand, and their chests hold its seeds there too; and in the lagoons of Tectonic's atolls,
  about the only warm shallows in Tectonic's deep oceans. New chunks only.
- **Wild hemp keeps to the biomes that suit it in Terralith's worlds.** Purple Kush no longer grows in the frozen
  Ice Marsh, and Ditchweed no longer on the Alpine Highlands, the Arid Highlands or the Brushland, where it found
  hardly any water: other mods file those biomes with the swamps and the plains, which our wild homes still follow
  so that biomes we have never seen keep their strains. A datapack can leave out more through
  `#hempdustry:not_indica_flower_gen` and `#hempdustry:not_ditchweed_gen`. New chunks only.
- **Purple Kush no longer floods Biomes O' Plenty's surface.** Its cave patches grow in every biome other mods call
  lush, and Biomes O' Plenty calls thirteen of its surface biomes that, from the lavender field to the lush desert,
  so they grew it as thick as the lush caves do. The cave patches now keep to caves; a datapack can leave out more
  biomes through `#hempdustry:not_indica_flower_gen_cave`. New chunks only.
- **Wild hemp keeps to the biomes that suit it in Biomes O' Plenty's worlds.** Purple Kush no longer grows in the cold
  Bog, Moor and Muskeg, which are filed with the swamps, nor Ditchweed in the Highland, the Tundra, the two
  Shrublands, the Lush Savanna, the Lavender Field and the Subtropics, filed with the plains. New chunks only.
- **Warped Kush, Crimson Weed and Echo OG no longer follow Serene Seasons' seasons.** Serene Seasons slows every crop
  it knows in a biome called infertile, all year, or stops it in its stricter settings, and a modpack that calls the
  Nether and the Deep Dark that left the three with no good place to grow. They now grow there by their own rules, and
  Echo OG no longer rests in winter. Their seeds' tooltips still name their seasons.
- **The Infuser takes the milk of every infusing recipe a data pack adds**, where it read only one of them and which
  one was up to the game. What comes out stays the mod's own recipe's, or the first by id if a pack took that one away.

### Fixed

- **A vaporizer's vapour now drifts off into the air** instead of falling to the floor at your feet, tinted or
  not, on both loaders. The Infuser's steam no longer sinks to the feet of whoever stands at the pot either.
- **On Fabric, other mods' chest loot no longer crowds hemp out of its own pools.** A mod that adds its seeds to
  every pool of a vanilla chest (Nemo's Farming did on Minecraft 1.21.1, at weight 10 in a dungeon) put them into the
  pools hemp adds as well, and a dungeon's hemp seed roll gave hemp a tenth of the time. Hemp's pools now come after
  other mods' edits.
- **On Fabric, a hemp plant saved without one of its fields no longer hangs the server.** A plant fills in what its
  save lacks as its chunk loads; on Fabric that asked for the chunk while it was still loading, and the server waited
  on itself for good. A record written by another mod, by a structure or by an older build was enough.
- **A slow pipe now empties a Dehumidifier.** Its tank gave water to a pipe only a whole level at a time, a third of
  a bucket, and most pipes ask for a little each tick (Pipez 50 mB with no upgrade, 100 with a basic one), so they
  took nothing, and a full tank stopped drying the room. A pipe now takes any amount: the level goes down as soon as
  a pipe starts on it, and the rest of that level waits in the tank for the next ask, kept through a restart. The
  sight tube, a comparator, a bottle and a bucket still count whole levels. A bucket's worth piped out of a full
  Dehumidifier fills an empty Hydro Tray to the top, to the drop: on NeoForge a tray's three levels now take the
  whole 1000 mB, as the Dehumidifier's do, not 999.
- **Molten metal and other mods' burners no longer pass for a light over a plant.** Anything glowing at full light
  counted as a light in a grow room, as lava and fire never did, so a pool of molten iron, a blaze burner or a
  BetterEnd furnace did. Now no fluid hotter than boiling water counts (every mod's molten metal, and a block standing
  in lava), nor do BetterEnd's furnaces and smelter, BetterNether's fire bowls, My Nether's Delight's blazier, the
  burners of Create, Crafts & Additions and Power Grid, Tech Reborn's hot tungstensteel, Twilight Forest's cinder
  furnace and fire jets, and SecurityCraft's reinforced lava cauldron. Other mods' lamps, lava lamps, torches and
  lanterns still light a plant.
- **A growth soil that ticks its plant several times at once grows hemp instead of cutting it back.** Another mod's
  soil may tick the plant on it three times in one go; once the first tick had grown the plant, the next ones took it
  back a stage, so it hardly grew. Every tall strain now ripens on such a soil, faster than on farmland.
- **Other mods' farms keep a plant's genetics.** A farm that asks the plant for its drops without handing over what
  the plant keeps of itself, as some mods' farming machines do, gathered every bud as if the plant had no genetics:
  no potency band, no resin, and always Mids. Its buds now carry the plant's band, resin and tier, as a harvest by
  hand does. The chemotype was never lost.
- **Bone meal no longer spreads White Widow and Maui Wowie over the grass** with Random Bone Meal Flowers, which
  swaps each flower bone meal grows for one from every flower in the game. White Widow keeps to the pale garden and
  Maui Wowie to the sea floor; Purple Kush and Cherry Wine can still come up, a lucky meadow find. Nothing else about
  the two changes: same shape, same suspicious stew, same pots.
- **Wild Purple Kush and Cherry Wine grow under the trees again.** Their patches started on top of the canopy, so
  in a jungle, a swamp or a cherry grove most of them grew nothing at all. They now start on the ground beneath it,
  as White Widow's always did. New chunks only.
- **Wild Lemon Haze starts on the ground under the savanna's acacias** too, instead of on their crowns, where a
  patch could only grow nothing. New chunks only.
- **Wild Ender Haze gets on with other mods' End plants.** The game asks every biome of the End to agree on the order of
  its plants, and stops generating the End when two do not. Ender Haze now grows in a step after them, so a mod
  that adds its own plants to the End, in any order, cannot clash with it. New chunks only.
- **A Stash Jar carried in a Minecraft 1.20.1 world comes over with its buds as they were.** Opened here, a jar in an
  inventory or a chest would have kept how many buds it held and lost their tier and potency band. No version with the
  jar is out for Minecraft 1.20.1 yet; its worlds will open whole the day there is one.
- **A milk that comes in no container no longer gives a free bucket** when it is poured into the Infuser: only a milk
  bucket hands one back.
- **A long note under a recipe in REI hung out of its panel**, and REI's item list covered the end of the sentence,
  as on the French Dry Sifting page. Long notes now take a second line.
- **A world from Minecraft 1.21.1 keeps the mod's game rules.** One that had switched mildew, green-outs or another of the
  mod's five off with `/gamerule` came up on this version with them on again. A world that already moved has to set
  them once more.

## [2.2.0+26.3] — 2026-12-17

The strains update. Eleven new plants to find and grow, each with its own soil, light and place in the world, and
genetics under every plant: what it makes (THC, CBD, CBG or nothing), how strong and how resinous it is, how well it
copes, and a tier for every bud it gives. Buds go into a Stash Jar, grow rooms get a climate to manage with a Grow Fan,
a Dehumidifier, a Hygrometer and a UV-C Lamp, and creepers can smell a stash. A world from 2.1 opens on it whole:
every bud, leaf and hash it holds still stacks with what 2.2 makes, and its plants roll their genes the first time
they load.

### Added

- **Eleven new plants.** Each has its seeds, its buds (Ditchweed gives schwag), its art, its smoke and a page in JEI
  and REI.
  - **Industrial Hemp**, a three-tall fibre crop with no buds: 5 stems a harvest, more with Fortune, and no penalty
    for packing a field tight. It is never stressed. Schwag is its only flower. **Ditchweed**, its feral form, grows
    along water in plains and rivers and can be potted.
  - **Ruderalis**, the wild ancestor: one block tall, on dirt, grass, podzol, moss or mud but never farmland, and
    nothing hurries it. Brushed out of trail ruins, dug up by sniffers, and growing ripe in a few rare stands in taiga,
    more often in snowy taiga. Smoked, Luck and Hunger.
  - **Warped Kush** grows on warped nylium in the Nether, needs no light and refuses bone meal. Fire Resistance, Jump
    Boost and Darkness. Piglins covet its buds; its seeds are in fortress and bastion chests and in bartering.
  - **Crimson Weed** hangs two blocks down from a nether wart block, under the crimson forest's canopy, and gives three
    buds. Strength, Glowing and Hunger. Hoglins breed on its seeds.
  - **Ender Haze**, the tallest plant in the mod: five blocks, on end stone or in a Hydro Tray, wild on the outer End
    islands. Speed, Hunger and a lift of Levitation, and **Averted Gaze**, the mod's first effect of its own: endermen
    treat you as if you wore a carved pumpkin. Endermen loiter in its patches, and breaking a plant angers every one
    within 16 blocks unless you are disguised.
  - **Cherry Wine**, the first CBD strain, wild in cherry groves. Regeneration and Slowness, no high and no green-out.
  - **White Widow**, from the pale garden, where its wild flower opens at night like an eyeblossom. Touchy about its
    light: at night, a lit light over it or a block as bright as a lantern beside it stresses it (a torch does not),
    so a Grow Lamp on a daylight detector is the way to grow it. Health Boost I, Hunger, Weaving and Bad Luck.
  - **Dud Weed**, the cannabinoid-free sport: one ripe Industrial Hemp harvest in 64 drops a seed. It smokes for no
    effect at all, only the cough and the harsh smoke every device gives.
  - **Echo OG**, the Ancient City's strain and the first CBG one. It grows only on sculk and in the dark (light 6 or
    less at its top), and feeds on experience instead of bone meal: 10 points a growth step, from orbs that touch it or
    a sculk catalyst's charge. Its ripe pistils glow. Smoked, **Hush**: your body makes no vibration a sculk sensor or
    a Warden hears, and a Warden must come within 12 blocks to sniff you out.
  - **Maui Wowie**, the ocean's strain, planted into a water source on sand, red sand, gravel, clay or mud, and wild
    in 3 to 6 blocks of water. Under open sky it grows up to 6 blocks deep; sea pickles, sea lanterns or a Grow Lamp
    take a farm deeper. A seagrass meadow is its farmland. Water Breathing and Dolphin's Grace. Drowned drift to a ripe
    patch.
  - Farmer villagers sow every new strain that grows on farmland.
- **Every plant has genetics**, rolled when it is planted and kept on the plant. None of it changes the buds you
  already have: a bud from before reads as a mid, Dank, average one.
  - **A chemotype**: THC-dominant, balanced, CBD-dominant, CBG-dominant or cannabinoid-free, shown on buds and seeds and
    carried by everything made from them, leaves, hash and butter included. A THC effect follows the THC in a load; CBD
    makes no high. Crafting refuses to mix two chemotypes, and the Decarboxylator and the Infuser refuse what has
    neither THC nor CBD.
  - **A terpene**, the smell a strain is known for (Purple Kush linalool, Lemon Haze limonene, Beldía myrcene and so
    on), named on the bud in its colour and tinting the strain's smoke. It changes no effect.
  - **A potency band**: Low, Mid, High or Extra-High, from the strain's odds. The Decarboxylator gives one less, the
    same, one more or two more decarboxylated hemp for it, and in a bowl a High bud's high lasts an eighth longer, a
    Low one's an eighth shorter. A pipe of two Extra-High buds is a full green-out, and the strongest bong gives
    Hunger IV.
  - **Bud tiers**: Mids, Dank, Top Shelf (rare) or Epic (epic), one roll per bud at harvest, weighed by the plant's
    grow luck: its hidden quality gene, each trim window used, the light it grew under from start to finish (the sun
    1 for a plant under open sky or glass the whole time, whatever lamp hangs over it; otherwise the weakest lamp it
    grew under, a Grow Lamp 2 or a lamp 1), a working Hydro Tray at every step,
    and the harvester's Luck. A stressed or mildewed plant gives Mids. Smoked, Mids lasts three quarters as long and
    coughs more; Epic lasts half again as long and barely coughs. Kief and hash take the average tier of what went in.
    Buds found in chests (Echo OG in an Ancient City, Maui Wowie in buried treasure, Warped Kush in a bastion's
    treasure) roll their band, tier and resin as an untended plant's would.
  - **Resin**: from very low to very rich. More resin means more kief from the Sifting Box (half to twice the rate) and
    better odds at the charas rub (1 in 8 to 1 in 2), never a stronger hash.
  - **Four resistances**, to dry ground, to overwatering and overfeeding, to a lost light and to mildew, each from very
    weak (twice the odds) to very resistant (a quarter). A weak plant is stressed by a lost light a stage early; a
    resistant one shrugs a loss off half the time.
- **The Stash Jar**, a bundle for buds that stands as a block. Three glass and a hemp plank slab, in a bottle's shape;
  eight gold ingots around it for a **Gilded** jar, eight diamonds around that for a **Diamond** one, and a netherite
  upgrade at the smithing table for a **Netherite** jar, which survives fire and lava. Each keeps its stash.
  - They hold 128, 256, 512 and 1,024 buds and schwag, counted in slots of 64 per strain, so a jar of one strain holds
    the most. In the inventory it works like a bundle; placed, it stands on its own like a shulker box, takes buds from
    your hand, hands the best stack back to an empty one, and keeps water it is set down in. Hoppers, pipes and
    comparators work with it. A full jar's bar turns red, and it turns an item away with a sound of its own,
    two dull knocks on packed glass, subtitled *Stash Jar full*.
  - It **blends** each strain: what comes out is spread as evenly as whole steps allow between the best and the worst
    that went in, nothing made or lost. Strains and chemotypes never mix.
  - Opening it by hand lifts the lid and lets off a puff of its smell, from one faint wisp for an ordinary jar to a
    climbing double helix and a chime for an epic one. A jar spoiled with schwag smells of it. `terpenePuffs` in
    `config/hempdustry-client.json` turns the puff off; the smell still gets out.
  - **At Christmas**, from 24 to 26 December as vanilla's chests, every Stash Jar is gift-wrapped with a red ribbon
    and a gold-knotted bow, placed and as an item, by your own clock; the bow lifts with the lid. Opened by hand then, a
    jar holding any pinene (Ruderalis) adds the epic jar's double helix, trichome glints and chime to its own puff, by
    the server's clock. Its lid still lifts for the jar's true quality.
- **Grow climate: powdery mildew now reads a plant's air and humidity**, not just its roof. Air is open under the sky,
  stirred under glass (three times the odds) and still in a room that keeps the sun out (six times). Humidity is a step
  drier in a biome with almost no rain, a step wetter in a warm rainy one, and wetter again on a Hydro Tray holding
  water or near standing water under a roof: dry halves the odds, damp doubles them, soaked makes them four times.
  A plant in water never catches it, and a trimmed plant takes three quarters of the odds. Under a roof, a damp room
  drips with condensation before anything in it has caught.
  - **The Grow Fan**, from copper, iron and redstone. Powered, it blows on a lane 9 blocks ahead and 5 wide and moves
    the plants' air one step towards the open. Walls stop it; bars, fences, gates, copper grates and mangrove roots let
    it through. A plant grown in its wind at every step gives one more stem. Puffs of air show where it reaches
    (`fanPuffs` in `config/hempdustry-client.json` turns them off).
  - **The Dehumidifier**, from iron, copper, redstone and a sponge. Powered under a roof, it dries the plants in a 9×9
    room, two blocks up and down, by two steps. The water it takes fills its tank (a level per 64 growth steps), drips
    into a cauldron below, or goes out by bottle, bucket or pipe. A full tank with nowhere to go stops it.
  - **The Hygrometer**, a dial on a wall from a glass pane, copper, hemp fibre and redstone. Its needle and face colour
    show the dampest plant near it, dry to soaked, and a comparator reads 8 when damp and 15 when soaked, enough to run
    a Dehumidifier only while a room needs it.
  - **The UV-C Lamp**, from copper, Nether quartz and redstone, a copper hood on two chains with a quartz tube. Hung
    up to three blocks over full-grown hemp and powered, it works at night, in the dark: the 5×5 plants below catch
    mildew half as often, and a mildewed one comes clean, even ripe (about one night in three). It gives no light,
    and any lit light over or beside a plant stops it; twilight keeps the tube lit but does nothing. In the Nether and
    the End it is always night.
- **Creepers smell a stash.** All of it sits under the same switch as creepers in hemp fields.
  - **A stash opened by hand** — a Stash Jar, or any chest, barrel or other storage you take buds or schwag out of —
    smells for two minutes. Every creeper within 8 blocks, plus 4 for each full stack inside, up to 24, may come for
    it: one stack draws one within seconds. It walks to the jar as far as it can and waits there, at the door or under
    the window, until the smell fades. Putting buds in, hoppers and pipes open nothing, and the ender chest never
    smells.
  - **Loose buds give you away.** Carried buds, in your inventory, in a bundle or in a backpack, let a creeper notice
    you sooner within its usual 16 blocks: sneaking no longer hides a player carrying buds. They never lengthen that
    reach, and the creeper still has to see you. Buds in a Stash Jar, a chest or a shulker box carried as an item stay
    hidden, unless you have just taken buds out of that jar.
  - **Ripe hemp draws more creepers**: about half of them notice a grown field, three quarters once it flowers, all of
    them once it is ripe, and a ripe field can hold two at once.
- **A Strains advancement tab.** Strain Gauge opens with the first buds of any strain, and the strains follow in rows
  by where they grow: the fields, the wild biomes, the Nether and the End. Purple Kush, Lemon Haze and Kif Country move
  here from High Hopes, keeping their progress. The last row is the jar: **Good Stash** for any Stash Jar, and
  **Apothecary**, a challenge, for a jar holding the buds of every strain.
- **Five hidden advancements**: *It Doesn't Work Like That* (smoke Cherry Wine, or feel a CBD edible kick in, while
  greened out), *Lights Out* (harvest a White Widow grown under a Grow Lamp that stayed dark at night), *Damp Squib*
  (smoke Dud Weed), *Sneak 420* (be missed by a sculk sensor or a Warden under Hush) and *Smoke on the Water* (smoke
  Maui Wowie aboard a hemp boat).
- **The challenges pay experience**, as vanilla's do: Apothecary 100, Around the World in 80 Grams 50, Perfect Batch
  50, Blaze It! 40 and Wake and Bake 40.
- **Smoking has a body.** Every smokeable is drawn by holding the use key, as the bong already was: the spliff for 16
  ticks, the pipe 24, the bong 30, the vaporizer 32. Let go early and nothing is spent. Others see the spliff, pipe,
  vaporizer or bong at your mouth, and in first person it sits just under your view, its ember brightening as you
  draw. A cough jolts the head, and kicking a footbag lifts a knee.
- **A dispenser's shears trim hemp** in an unused trim window, as yours do, and cure its mildew. Never the charas rub:
  that stays a hand's work.
- **For server owners:**
  - **Game rules**, under a Hempdustry heading: `hempdustry:effects`, `hempdustry:green_outs`,
    `hempdustry:mobs_drawn_to_hemp`, `hempdustry:mildew` and `hempdustry:plant_stress`. A rule can only turn off what
    the config leaves on.
  - **`/hempdustry inspect`** tells what a plant holds and why it grows as it does: its genes, its tier odds, its
    light, its air and humidity, its odds of stress and of mildew. On a Stash Jar, what it holds.
    **`/hempdustry config`** lists every setting and where it came from, and every datapack entry that replaces one
    of the mod's. Both need permission level 2.
  - **New settings**: `world.plantStress` turns plant stress off (a stressed plant heals), and nine loot switches beside
    `loot.enabled` take out one kind of loot at a time: grass seeds, chest seeds, chest buds, archaeology, bartering,
    shipwreck fibre, the fisher's bait, fishing junk and the discs. A change to the loot section takes
    `/hempdustry reload` and then `/reload`, or a restart; `/hempdustry reload` says so when the loot changed.
  - When a server runs with anything other than the mod's defaults, one line in its log says what and where from.
- **For datapacks**: two new synced datapack files, `hempdustry/grow_climate` (the mildew odds, the stress odds, bone
  meal's failures, the fan's and the Dehumidifier's reach) and `hempdustry/genetics` (what tiers, bands, resin and
  resistances are worth), each key optional; a fan's lane reaches up to 16 blocks ahead and up to 4 to each side,
  up and down. The Sifting Box's rates are `hempdustry:sifting` recipes. Strain files take the new genetics keys,
  all optional; a resistance a file leaves out varies around neutral like the mod's own, and `{"neutral": 100}`
  keeps every plant neutral. Entity type tags `#hempdustry:drawn_to_hemp` and
  `#hempdustry:drawn_to_stash` choose which mobs come to a field or a stash, `#hempdustry:leaks_the_smell` which bags
  give buds away and `#hempdustry:fan_passes_through` what the wind blows through.
- **Hemp in other mods**, each loaded only with its mod:
  - **Backpacks**: Sophisticated Backpacks, Traveler's Backpack, Nemo's Backpacks and yyz's Backpack give their buds
    away like a bundle, also worn on the back in a Curios (NeoForge), Trinkets Updated or Traveler's Backpack slot.
  - **Storage that stacks items past their size** (a barrel or backpack with a stack upgrade): a stack of Stash Jars
    is a plain item there, so the jars never share one stash.
  - **Pipes and storage networks** are told a Stash Jar's room in slots, so they stop sending a kind it would refuse.
    The Dehumidifier's tank empties a level at a time into pipes on both loaders.
  - **Carry On** can no longer lift a plant's root out from under it. A Stash Jar can still be carried.
  - **Terralith**: wild Ruderalis grows in its taigas, and Ditchweed in any plains a biome mod tags `#c:is_plains`.
  - **Not Enough Animations** and **Fresh Animations: Player Extension** take up the smoking poses in their own
    style. `client.animations` picks auto, vanilla or off.
  - **Other mods' furnaces keep the chemotype.** Each chemotype smelts to scorched hemp by a recipe of its own
    (`hempdustry:scorched_hemp_<chemotype>`, with a new `hempdustry:chemotype` ingredient), so a machine that copies
    a furnace recipe (Mekanism's smelter, Create's fan, Ender IO's) gives the chemotype that went in. Create's mixer
    and press leave the mod's stamped crafts alone.
  - **Create's deployer** still smokes in one go, with no draw.
  - **Other mods' shears** (`#c:tools/shear`) trim hemp from a dispenser too.
  - **Serene Seasons**: hemp rests in winter like the vanilla crops,
    and grows in spring, summer and autumn. Ruderalis, Warped Kush, Crimson Weed and Ender Haze grow all year. Glass
    overhead keeps a plant growing in winter, and the seeds' tooltips name their seasons.
  - **Jade and WTHIT**: a line under the crosshair on a hemp plant, read from its root,
    gives its air and humidity (*Air: Stirred · Humidity: Damp*) and its mildew or sulfur when it has any.
- **A Spanish translation**, by **Geanator**: Spanish for Spain, Chile, Argentina, Mexico and Uruguay, translated by
  hand and adapted to each country. Ecuador and Venezuela get locales adapted from his Spanish with a Large Language
  Model. Nineteen locales now ship: five English variants, three French, three German, seven Spanish and Russian.
- **German** for Germany, Switzerland and Austria now covers everything 2.2 adds, translated by **Gülps'sch420**.
- **Russian** has not caught up yet: what 2.2 adds shows in English there, and a patch will bring it once the
  translation comes in.
- **A new painting, *Gondwana***, by **Geanator**, 2×2: a band portrait in a carved frame between green, gold and red.
  It hangs from any painting, as the seven before it do.

### Changed

- **One rosin coats three moon rocks.** Three buds, a rosin and three pinches of coat now make three moon rocks. Each
  rock smokes as one always has; the rosin goes three times as far. When the three buds differ, every rock takes their
  band and tier averaged, rounded down, and its coat the three coats' tier averaged the same way, never above the
  rosin's.
- **Fields can catch powdery mildew too.** It used to need a roof. Now a plant in the open catches it rarely, about one
  growth step in 1,500, and passes it to a neighbour in the open at 1 in 100; under glass or a roof it is several
  times likelier, as above. Sulfur gas clears it in the open as well. **A roofed grow catches it far less often than
  in 2.1.** At normal humidity, a growth step under glass starts it at 1 in 500 and in a sealed room at 1 in 250, where
  any roof was 1 in 150, and a sick plant passes it on at about 1 in 33 and 1 in 17, where it was 1 in 2. Left alone,
  the weakest plants under glass end up about one in seventeen mildewed, and in a sealed room one in four.
- **Water puts out a smoke.** A spliff, pipe, bong or vaporizer does not light with your head under water: it hisses
  and costs nothing.
- **The Decarboxylator has an output for each of its three trays**, and **the Infuser takes four hemp** in a 2×2 grid.
  The Infuser's butter keeps a THC dose and a CBD dose, and edibles a CBD tier beside their THC one. A comparator on the
  Decarboxylator reads what it read before.
- **The Sifting Box keeps its batch in a block entity**, so a piston no longer pushes it. A box from 2.1 sifts on as
  it did.
- **Your own settings live in `config/hempdustry-client.json`**, so a modpack update no longer resets your tint,
  wisps and update check. It starts from the old client section once.
- **A config file with one bad value** keeps every good one: the bad value keeps what was running and is named in the
  log. Every key the mod does not know is named in a warning, in the config files and in the grow climate and
  genetics files. Each section's comment gives every key's default and range.
- On NeoForge, the loot pools the mod adds to vanilla's tables are named by what they hold (`hempdustry:seeds`,
  `hempdustry:discs` and so on) instead of `hempdustry:added_0`, `added_1`…, so a script that found a pool by number
  must use the new names.
- A creeper from another mod is no longer drawn to hemp just by being a creeper: packs list the mobs they want in
  `#hempdustry:drawn_to_hemp`.
- A datapack that replaces one of the mod's strains with a file from 2.1 loads, and the log names the 2.2 keys it
  leaves out.
- **French**: powdery mildew is *moisissure blanche*, the hemp boats take vanilla's names (*Bateau en chanvre*,
  *Bateau de stockage en chanvre*), the hemp leaf banner pattern names its colours plainly, and every French string
  follows Minecraft's own French capitals.
- **For addon authors**: everything a strain gained in 2.2 sits in one `Strain.Traits` block, and 2.1's constructors
  still work. The rules behind the genetics are internal; the API carries the facts (a strain's sheets, and the
  chemotype, band, tier and resin a stack carries).

### Fixed

- **On Minecraft 26.3, water and lava wash hemp away again.** Since the first 26.3 build a hemp field stopped water
  like a wall, so a water-flushed harvest did nothing, and lava ran round the plants. Every crop, wild plant and potted
  plant now goes as wheat and a dandelion do: water breaks it with its harvest, lava burns it. Maui Wowie keeps its
  water.
- **Wild hemp burns as vanilla's flowers do.** Wild Purple Kush and Lemon Haze caught fire at a third of a
  poppy's rate and burned at two fifths of it.
- **`effects.durationMultiplier` reaches an edible's Regeneration**, which kept its 5 to 20 seconds at any setting.
- **The recipe viewers and the Hemp Press show the server's machine timings**, not the ones in the player's own config
  file.
- **The recipe viewers drop bong packing's rows when a datapack removes the packing recipe**, instead of showing a
  craft nothing makes.
- **An Infuser saved with more hemp than it can hold** (an edited or damaged world) loads with 24, its most, instead of
  spilling the lot when broken.

## [2.1.2+26.3] — 2026-11-22

A patch of fixes: the mod's solid blocks make a roof under Minecraft 26.3's new sky rule, JEI on Fabric
shows the kitchen's recipes, a click-harvested plant starts clean, and machines that act as a player, such
as Create's deployer, keep their smoke to themselves.

### Fixed

- **Every solid block of the mod is a roof.** Since Minecraft 26.3 the sky above a block is read from a
  tag of solid blocks, and the hempcrete block, hemp bricks, parquet, the bale, hemp wool, the machines,
  the Grow Pot, the Hydro Tray and the Space Cake were not in it: rain and snow fell through a ceiling of
  them, and a plant under one counted as open sky, so mildew never started in a hempcrete greenhouse. The
  hempcrete powder takes the concrete powders' tag under its new name too.
- **JEI on Fabric shows the kitchen.** The edibles, bhang and hemp milk crafted as they should, but JEI on
  Fabric listed none of them since 2.1.0: no space cookie, brownie or cake, no cannabutter toast or
  dawamesk, nothing under the uses of cannabutter. NeoForge and REI showed them all along.
- **A plant replanted by a right-click harvest starts free of powdery mildew.** 2.1.1 took off the trims
  and rub such a seedling could not have earned, but left its mildew and sulfur, so a grow room under a
  click-harvest mod, once mildewed, stayed mildewed for ever and lost buds to schwag at every harvest.
- **A deployer that smokes keeps the smoke to itself.** A machine that smokes in its owner's name, as
  Create's deployer does with a packed spliff, pipe, bong or vaporizer in its hand, sent the exhale's puff,
  the smoking sound and what a strain holds back to the exhale (Beldía's Blindness) to the player who set
  it up, wherever they were. They now happen at once, on the machine's own player.

## [2.1.1+26.3] — 2026-11-13

The first patch of 2.1: hemp plants that hold up under other mods' harvesters, fertilisers and soils,
farmer villagers who grow hemp, and the first hooks for the mods of a pack. Every file for another mod
loads only when that mod is there, so a game with Hempdustry alone sees the fixes, the villagers and
nothing else.

### Added

- **Farmer villagers grow hemp.** A farmer holding indica or sativa seed plants it on the village farmland
  and reaps the ripe plant whole, the way it farms wheat. The light and stress rules apply as in any field.
  Beldía stays wild: it stands only on sand.
- **Hemp in other mods**, each loaded only with its mod:
  - **Farmer's Delight** (Refabricated): the cutting board strips a stem into 4 fibre and a retted one into
    6, with a chance of a stick; hemp fibre makes its rope.
- **Common tags other mods read**: every hemp seed in `c:seeds`, hemp fibre in `c:fiber_hemp` and
  `c:fiber`, hemp flour in `c:flour`, hemp milk in `c:milk` and toasted hemp seeds in `c:nuts`. Nothing
  activated joins a food tag, so no cannabutter is ever spent as plain butter.

### Changed

- Canvas, the hemp outfit, flip-flops and paper take any fibre in `c:fiber_hemp`. The Grow Pot also takes
  Farming for Blockheads' fertilisers.

### Fixed

- **A world made on Minecraft 1.20.1 opens whole.** Pipe loads and charges, cannabutter's strength, an
  edible's potency, the stacks in the machines and in a hemp chest boat and a placed bong's device all came
  through the world upgrade empty.
- **A vaporizer bowl finished on a full inventory drops its scorched hemp** at your feet, instead of
  handing it to nobody.
- **A tall hemp plant stays whole whatever farms it**:
  - A harvester that takes any ripe crop cut a growing plant down to its root, because every block above
    the root claimed to be ripe. Each block of a plant now tells its own age; bees behave as before.
  - Replanting harvesters, instant fertilisers, growth soils and other mods' bees left a ripe top over a
    seedling, or a root in the middle of a plant, and wiped the trims, the light record and the mildew. Such a write
    is now put right: a replanting clears the old plant, a ripening grows the whole plant with its record.
  - A soil that harvests and replants the moment a crop ripens left the old top standing on the new
    seedling.
  - A right-click harvest that replants the block clicked paid nothing on a block above the root and left
    a seedling in the middle of a ripe plant. That block now stays as it was: a plant's harvest is its
    root's.
  - The same harvest on the root replanted a seedling that kept the old plant's trims and rub, so every
    new plant had the trims' extra bud without a cut, or could not be rubbed. A replanted plant now starts
    unworked, as one planted by hand.
  - A farm that asks a crop whether it still takes bone meal, and harvests it if not, cut a growing plant
    down to one seed from any block above its root, because only the root took bone meal. Every block of a
    plant now answers for the whole plant, as a pitcher plant does: bone meal and fertilisers work on any
    block of it and grow it from the root.
  - A farmer, or a harvester sweeping at the height of the tops, could take a ripe plant's top and leave
    its root standing alone, ripe, and a harvester could then set an unripe top back on it. Whatever takes
    a block above the root now brings the whole plant down, and its harvest drops once, as when a player
    breaks it: farmers, harvesters, pistons, water and explosions alike.
- On NeoForge hemp now grows through the loader's crop-growth events, as vanilla crops do there, so a
  season or growth mod can hold it back. A plant held back by the block above it is not reported as grown.

## [2.1.0+26.3] — 2026-11-04

2.1.0 for Minecraft 26.3: everything in [2.1.0+26.2], and the changes below. A world from 2.1.0+26.2
opens on it and keeps everything in it.

### Changed — on Minecraft 26.3

- **REI on NeoForge.** REI shows the mod's pages on NeoForge too now, as JEI does. It needs
  Architectury API 22.0.5 or newer: with 22.0.3, NeoForge 26.3 does not start at all, whatever else is
  installed.
- **The footbag and jelly legs on NeoForge** work as on Fabric again: NeoForge 26.3 lets a mob be
  knocked back harder than normal, as Minecraft does, so a punch pops a footbag about two blocks on both
  loaders, and a green-out's hit sends you further on NeoForge too.
- **Burn times and compost chances are datapack entries.** Minecraft 26.3 made fuel and compost part of
  each item. Hempdustry's values are the same as before, now written as
  `hempdustry:cooking/time_<ticks>` and `hempdustry:compostable/chance_<percent>` in the
  `context_int_provider` registry, so a datapack can retune hemp's without touching vanilla's.

## [2.1.0+26.2] — 2026-11-02

2.1.0 for Minecraft 26.2: everything in [2.1.0], and the additions below.

### Added — on Minecraft 26.2 only

These build on things Minecraft 26.1 and 26.2 added, so the 1.21.11 and 1.21.1 builds do not have them.

- **The footbag.** Feed a hemp bale to a large sulfur cube and it becomes a footbag: it does not
  bounce, it stops where it lands, it floats, and a kick pops it up rather than away, about two blocks
  for a punch, so a few friends can keep it in the air. Shears take the bale back out, as with any
  cube. On NeoForge every sulfur cube, vanilla's own included, is kicked about half as hard as on
  Fabric for now, which NeoForge 26.2.0.93 does to all of them.
- **4:20 on the clock.** `/time set hempdustry:four_twenty` sits beside `day`, `noon` and `night`, and
  puts the Overworld at 4:20 in the afternoon, right in the middle of *Blaze It!*'s window.
- **The Munchies**, a new advancement under *First Contact*: eat something while under Hunger and too
  hungry to sprint.
- **Jelly legs.** A green-out takes the ground from under you while it slows you: your feet slide a
  little when you stop, and a hit sends you further. Standing still is safe; a fight or a cliff edge is
  not. A squelch and a puff of slime say when it starts. On NeoForge, for the same reason as the
  footbag, only the sliding is felt.
- **Hemp grows on other mods' farmland.** Any soil another mod adds to Minecraft's own crop-soil tags
  takes hemp seeds and grows them as it grows wheat, on Fabric and NeoForge alike.
- **The hemp outfit in baby sizes.** Since Minecraft 26.1 babies wear armour cut to their own size. A
  baby zombie, husk, drowned, zombie villager or piglin that picks up a hemp shirt, harem pants or
  flip-flops now wears a baby-sized one, dyed like the original, as it does with leather.
- **Powdery mildew.** Hemp grown under a roof (glass included) can catch mildew now and then: white
  powder on the leaves, and spores drifting off it. It spreads to the plants right beside it, never
  across a gap, and never kills a plant; at harvest a quarter of a mildewed plant's buds come out as
  schwag (less with Fortune). Shears clear it in a trim window, throwing the sick leaf away. Or keep
  it off with Minecraft's own sulfur: potent sulfur under water gives off a gas, and no plant it
  reaches catches mildew, or keeps it. But a plant gassed while it flowers is left sulfured, and a
  tenth of its buds turn to schwag, so switch the gas off (take the water away) once your plants
  flower. Fields never get mildew. `world.mildew` in the config turns it all off, and the
  `#hempdustry:mildew_resistant` block tag lets a datapack or an addon name a crop that never
  catches it.

## [2.1.0] — 2026-10-27

### Added

- **Hempdustry on NeoForge.** The same mod, every block, item, recipe and number of it, now comes in a
  NeoForge build as well as the Fabric one, for Minecraft 1.21.11 and 1.21.1 alike. Each has its own
  download, named for its loader (`hempdustry-fabric-…`, `hempdustry-neoforge-…`). On NeoForge the mod
  needs nothing else; JEI and REI show its pages on both loaders, and EMI as well on 1.21.1. A world is
  not promised to move from one loader to the other: the mod keeps its own data the same on both, but
  the loader, and the other mods in a pack, may not.
- **Hash: the resin, taken off the plant.** A second way to smoke hemp, made the way the trade makes
  it: the powder that falls through a screen is **kief**, and kief pressed with heat is **hashish**.
  Hash is for smoking and only for smoking — nothing in the family goes into the Decarboxylator or
  makes cannabutter.
  - The **Sifting Box** is a tub with a screen in it, crafted like a composter from hemp plank
    slabs, with iron bars over hemp canvas in the middle. Fill it the way you fill a composter:
    seven buds, or about forty-seven fan leaves, and it hands back **nine kief**. Sift kief a second
    time for **filtered kief**, at about three kief to one. Plant matter and powder never share a
    screen. Break a box with a batch ready in it and the batch comes out with it, the way a full
    composter gives up its bone meal.
  - **Wash it instead.** Fill a Sifting Box with a water bucket and put ice against all four of its
    sides, and it washes plant matter into **bubble hash**, with frost rising off it while it
    works. The ice sets the price: blue ice makes nine bubble hash from seven buds, packed ice from
    about nine, plain ice from about fourteen — and plain ice melts if you light the room, which
    stops the wash without a word. Build it in the dark, or buy packed ice.
  - The **Hemp Press** — eight blocks of hemp bricks around a piston — is a screw press heated from
    below, like the Infuser. It presses kief into **hashish**, bubble hash or filtered kief into
    **filtered hashish**, and filtered hashish into **rosin**, one piece at a time. It also presses
    a retted hemp stem into eight hemp fibre. With the heat underneath it, no hopper can reach its
    bottom, so it pours what it makes over a lip on its back into whatever stands there — a chest,
    a hopper, or a second press, which turns bubble hash into rosin with nobody touching either.
    With nothing behind it, what it makes stays inside.
  - **Hashish** smokes for Night Vision, with Resistance, Slowness and Hunger. **Filtered hashish**
    gives the same high with half the chance of greening out — smoother, never stronger. Nine pieces
    pack into a **bar** you can set down on a shelf, and you cut pieces back off it with a sword or
    a knife: five cuts, nine pieces, and you watch it shrink as you go.
  - **Charas** is rubbed off a living plant. Shear a ripe plant (its last two growth stages) and
    there is a one-in-four chance of a pinch — once per plant, and the plant stays standing. Every
    rub also snips off one hemp leaf, which the plant gives one fewer of at harvest. Charas smokes
    for Slow Falling, and nine of it roll into a **charas ball** that you can pull apart again by hand.
  - **Rosin** is the most concentrated thing in the mod and the plainest to smoke: the hash high
    without its Night Vision. One piece fills a whole bong bowl. A pipe or a vaporizer will not take
    it.
  - **Moon rocks** are a bud, a rosin and a coat — hashish, kief, filtered hashish, bubble hash,
    filtered kief or charas — crafted together. A moon rock packs a bong with a full bowl of the
    bud's strain and the coat's effect on top: Night Vision from hash of any colour, Slow Falling
    from charas. The bud decides the rest, the odds of greening out included, so a blonde coat is
    no gentler than a brown one. Bong only.
  - **Hash rolls into spliffs.** A pinch of hashish, filtered hashish or charas goes in with one or
    two buds. The spliff keeps the strain's name, and a line underneath says what else is in it.
- **The Redstone Vaporizer**, a fourth way to smoke. It heats the bud rather than burning it, which
  makes it the gentlest device in the mod: one bud a bowl, an effect at level I that lasts longer
  than a pipe's, and no way to green out. A finished bowl of buds hands the spent bud back as
  **scorched hemp**. Craft it from iron, redstone and hemp planks, and repair it with iron.
- **Scorched hemp**, and butter before the Decarboxylator. Smelt a fan leaf or a bud in a furnace
  and it comes out scorched. The Infuser takes it, at a price: four scorched count as one, so a
  batch never gets past the weakest butter however long it simmers, and every piece drags the grade
  down. It cannot be washed. It will vape one more time, for Slowness and Hunger only, and it
  composts.
- **Schwag**, the bud gone wrong — seedy, stemmy and weak. Every so often a ripe plant's bud comes
  off as schwag instead: one plant in fifty loses one, and a hoe with any Fortune picks it out. A
  **stressed** plant is far worse — each of its buds has a one-in-four chance of going to schwag,
  and Fortune only takes that down to one in ten. Keep the lights on.
  - Smoke it and there is a sixty per cent chance it poisons you, and nothing else happens: no high,
    just the munchies and a lot of coughing. It scales like any strain, up to Poison II from a bong.
  - It is still a bud: it rolls into a spliff, burns to scorched hemp in a furnace, leaves scorched
    hemp behind in a vaporizer, and the Decarboxylator takes it at **half** a bud. The Sifting Box
    will not. It composts, and shipwreck supply chests sometimes carry a little.
- **Beldía**, a third strain: the Rif's landrace, the plant Moroccan hash was made from. It grows on
  sand — any sand, never farmland — with water within farmland's reach, or in a Grow Pot or a Hydro
  Tray. Take its water away and it stops growing, but it never dies. Its buds are resinous: each one
  counts twice in the Sifting Box, so four fill it. Smoked, it is **Mirage** — Invisibility on the
  hit, then Blindness for a moment as you exhale, Hunger, and twice the coughing.
  - Wild Beldía grows ripe on desert riverbanks and shores. Its seeds turn up in desert temple
    chests and in the suspicious sand of desert wells and pyramids, and never in grass.
- **Grow hemp indoors: a Grow Pot and a Grow Lamp.**
  - The **Grow Pot** is a planter of hemp brick with soil in it, for any strain. It cannot be
    trampled, and a plant in it never competes with its neighbours, so pots can be packed wall to
    wall. **Water it with a water bottle** — by hand, on the pot or on the plant, or from a
    dispenser — and **feed it bone meal**, up to three; watered and fed, a plant grows half again as
    fast as in the best field. Each plant that ripens drinks the water and eats one feed, so a pot
    is watered every plant and fed every third. A dry pot grows like dry farmland however well it
    is fed. The soil looks like farmland, moist or dry, and compost crumbs on top show how much food
    is left. It takes no bucket — that is the Hydro Tray's. A potted plant grows one stem short: its
    roots are boxed in. Picking the pot up keeps its food, not its water. Water bottles work in the
    Nether, so a pot still grows hemp there.
  - The **Grow Lamp** is a redstone lamp behind an amethyst lens, in a copper panel hung from the
    ceiling on copper chains. It switches on like a redstone lamp: power the block it hangs from (a
    lever on the ceiling beside it will do) or run redstone to it. A lit lamp sheds a faint violet
    haze, and shader packs that read LabPBR materials make its face glow. Hang it one to three
    blocks above your plants: every plant in the 3×3 below that grows up under it harvests **two
    extra buds** and an extra leaf, gives a second leaf every time you trim it, and grows a little
    faster while young.
  - **Other lights help too, less.** A lit redstone lamp, copper bulb or modded lamp directly above
    a plant is worth one extra bud and a leaf; glowstone, sea lanterns, lanterns and other full-
    brightness blocks, an even chance of one. Torches and campfires do nothing.
  - **The plant remembers its light.** What counts is the light it grew under the whole way, and the
    weakest of it — hanging a lamp over a finished plant does nothing, and one lamp cannot be
    carried from plant to plant. **Lose the light while a plant is flowering and it stresses**: a
    bud short at harvest, and two seeds in its place; a lamp-grown plant that stresses, for any
    reason, loses the lamp's extra buds as well. Plants grown under any lamp give charas half as
    often; charas is a field craft, and a stressed plant gives it half as often too. A lamp-grown
    plant looks a shade deeper green, and a **stressed one is drawn differently**: its colour drains
    — Purple Kush's purple fades to a sickly green — the oldest leaves yellow and die back brown,
    and yellow anthers show in the flowers, which is where the seeds come from.
- **More than the light can stress a flowering plant**, and the beds carry most of the risk — it is
  what indoor growing pays for its extra buds. Each of these is a chance, never a certainty, and
  only while the plant flowers, which is its last four growth steps: a ripe plant waiting for the
  shears is past all of them. The odds for the ground are rolled at every one of those steps, so
  they add up over a flowering.
  - **Bone meal on a flowering plant in a fed bed** overfeeds it: one in nine. Feed the soil, not
    the plant. The bone meal still grows it.
  - **A second bottle into a pot that is still wet** drowns the roots: one in four. Water a pot when
    its soil looks dry.
  - **A dry bed** — a pot with no water, a tray run dry: one in three each time the plant grows, so
    four plants in five that flower in one.
  - **A tray with water in it and the pump off**: the water goes stale round the roots, one in six
    each time the plant grows — about half the plants.
  - **Bone-dry farmland**: one in twenty each time the plant grows — about one plant in five. Rain
    or water within reach keeps a field safe.
  - A bee's pollination counts as the plant growing, so it reads the light and takes the same
    chances — and a plant a bee ripens in a pot or a tray drinks and eats from it like any other.
- **A Hydro Tray, for growing at twice the pace.** Craft it from a Grow Pot, four copper ingots and
  a redstone dust. Fill it with a **water bucket**, mix in **fertiliser**, and give it a **redstone
  signal** — that is the pump — and hemp in it grows **twice as fast as the best field** (about 12
  minutes for Purple Kush, 16 for Lemon Haze), with trays packed wall to wall. You can see all
  three at a glance: the sight tube on its front shows the water level and turns from blue to
  green once it is fed, and the pump's light comes on and bubbles rise through the clay pebbles while
  it runs. A dispenser can fill it with water, and a dispenser
  of bone meal can feed it.
  - **Each plant that ripens drinks a third of the water**, and the fertiliser drains with the last
    of it — so the rhythm is: fill, feed, three plants.
  - **It is unforgiving.** Plain water or a stopped pump grows at an ordinary field's pace; a dry
    tray grows like dry farmland. A dry tray, or a stopped pump over water, can stress a flowering
    plant. **Nothing ever dies of neglect** — that is vanilla's rule for farmland too. A full tray
    keeps your bucket. A plant in a tray harvests one stem short, like one in a pot, and a tray you
    pick up comes back empty.
  - **No hydroponics in the Nether.** Water boils away there — pour it in and it hisses off as usual.
  - **Any fertiliser feeds either bed.** Bone meal, or whatever your modpack tags as fertiliser —
    pot and tray both read the shared `#c:fertilizers` tag.
- **Bongs in every colour of glass.** Craft a bong from stained glass and the matching stained pane
  for any of the sixteen colours, or from tinted glass and a plain pane for a smoked-glass one. They
  pack, smoke and wear out exactly like the clear bong, repair with the glass they are made of, and
  share one button in the recipe book. A packed one is still called "Purple Kush Bong" — the colour
  is right there on it.
- **Set a bong down.** Right-click a block with an empty bong and it stands there, like a flower
  pot; sneak and right-click to put down a packed one, bowl and all. It breaks in one hit and always
  drops back exactly as it went down — packed, worn, enchanted or named. It is for show: to smoke
  it, pick it back up. A packed bong's tooltip says to sneak, and JEI and REI give every bong an
  information page.
- **The bong is 3D in your hand**, and stays the familiar flat icon in your inventory, on the ground
  and in item frames — the way the trident and the spyglass do it.
  - For resource packs: every glass has its own item sprite (`textures/item/<colour>_bong.png`) and
    block texture (`textures/block/<colour>_bong.png`), and the placed and held bong is one model,
    `models/block/bong_template.json`.
  - *Bong Voyage* and *Burnout* count a bong of any colour.
- **A cannabis leaf banner pattern.** Put a hemp leaf in the loom's pattern slot — you keep it — and
  paint a seven-leaflet leaf onto a banner or a shield, in any of the sixteen colours.
- **A new painting, *Marley***, 2×2, hand-drawn like the six before it. It hangs from any
  painting, as they do.
- **A Hemp Bed.** Three hemp wool over three planks, like any bed, in undyed hemp cloth with a white
  pillow. It works like every other bed — sleep in it, set your spawn, and villagers take it as
  their home — with one difference: **it burns**, at the rate of the hemp wool it is made of. Dye
  it any colour to turn it into that vanilla bed.
- **A Hemp Shelf**, the shelf every vanilla wood got in 1.21.9: six hemp planks make six, and it holds
  and swaps items exactly like an oak one. Fireproof, like the rest of the hemp planks. *Minecraft
  1.21.11 only — there are no shelves before 1.21.9.*
- **A Hemp Harness** for the happy ghast: three leather, two glass and hemp wool, like the sixteen
  vanilla harnesses, in undyed hemp cloth. Dye it to turn it into that vanilla harness.
- **Hemp turns up where people kept it.** Now and then a few hemp seeds in a plains or taiga village
  house — a rare find, as a book or an emerald is there; as rarely, Beldía seeds in a desert house; toasted hemp seed in a
  fisher's chest, the old coarse-fishing bait; hemp canvas beside the rope in a shipwreck's stores —
  sailcloth; and now and then a length of hemp fibre on your line when you fish up junk.
- **Bundles from canvas.** String over hemp canvas makes a bundle, where vanilla uses leather — a
  bundle is a sack, and hemp is what sacks were made of.
- **Hemp Parquet**, with stairs and a slab: two hemp plank slabs stacked make a block of it, laid as a
  basket weave. Decoration only, the way bamboo mosaic is — it makes no chests or sticks — and
  fireproof.
- **The hemp outfit is worth wearing.**
  - **The Hemp Beanie keeps you from freezing** in powder snow, as any piece of leather armour
    does. It is the one warm piece of the outfit; the flip-flops still sink.
  - **The Hemp Shirt and the Hemp Harem Pants take dye**, in the crafting grid like leather armour,
    and a water cauldron washes it back out. The beanie keeps its stripes and the flip-flops stay
    as they are.
  - **The beanie and the flip-flops look like what they are.** Worn, the beanie is a slouchy striped
    tam that hangs at the back of your head, and the flip-flops are a sole under each foot with a
    strap between the toes — no longer armour-shaped boxes.
  - **All four pieces worn together halve your chances of coughing and of nausea** when you smoke.
    Not of greening out.
- **Eighteen new advancements**, so every 2.1 feature has a place in the tree. The tree has 42
  now.
  - **Growing:** *Kif Country* for Beldía, *Sticky Fingers* for charas, *Well Done* for scorched
    hemp, and an indoor chain under *Hemp Builder* — *Pothead* (a Grow Pot), *Sea of Green* (a
    harvest from a Hydro Tray), *Midnight Sun* (a harvest grown under a Grow Lamp) and ***Top
    Shelf***, a goal: a plant trimmed twice, under a Grow Lamp it never lost, in a Hydro Tray.
  - **Smoking:** *Vapor Trail* for the Vaporizer, and *Down to Seeds and Stems* for getting hold of
    schwag, with a hidden one under it for smoking it.
  - **Extraction**, a branch of its own under *Green Threads*: kief, the hashish bar, cutting it,
    filtered hashish, rosin, the moon rock and bubble hash each get a node, and ***Around the
    World in 80 Grams*** is a challenge for holding all five resins — not at once.
- **JEI and REI pages for all of it.** Beside the Sifting Box, Ice-o-lator and Hemp Press pages, an
  **In the World** page covers everything that has no recipe to show: trimming a plant for a leaf,
  rubbing a ripe one for charas, cutting a hash bar with a blade, the scorched hemp a vaporizer
  hands back, and the schwag a stressed plant spoils into. The Grow Pot, Hydro Tray and Grow Lamp
  each get an information page. Packing rows show a real moon rock in its strain's colour, one row
  per coat, and look up from a bong of any colour of glass.

### Changed

- **A smoking device no longer breaks with hits left in its bowl.** One that repairs, Unbreaking or
  Mending have put out of step holds on at its last point of durability and breaks on the hit that
  empties the bowl, so the rest of a bowl is never lost with it.
- **Hempcrete burns as long as the hemp stem it is crushed from**, 50 ticks rather than 200, and a
  **Block of Hempcrete Powder is no fuel at all**, as vanilla's concrete powder is not. Turning stems
  into Hempcrete had quadrupled their fuel, and the powder was the best fuel in the mod.
- **The hemp plank and brick sets' smaller pieces are as hard and blast-proof as vanilla's.** Stairs,
  slabs, the wall and the fence match the block they are cut from, and the door, trapdoor and gate
  match oak's; a creeper no longer takes the stairs and slabs of a Hemp Bricks wall and leaves the
  wall. The button breaks as fast as a wooden one and stays pressed for 30 ticks like one (it was
  2); it and the pressure plate pop off when a piston pushes them. The whole set now sits in
  vanilla's stairs, slab, wall and wooden tags, block and item, and stays fireproof.
- **When an edible hits depends far more on the batch.** The worse the butter, the wider the wait
  and the later it most likely ends: Perfect still hits at about a minute and a half, give or take
  three seconds; Clean between 1:05 and 2:15, most often around 1:30; Standard between 0:55 and
  3:15, most often around 1:40; Rough anywhere from 0:45 to 4:20, most often around two minutes —
  early enough to catch you out, late enough to make you think it is not working. Every moment of
  each window can come up now; before, a tenth of rough edibles hit at exactly thirty seconds and
  none in the last fifteen of their window.
- **Hemp armour lasts as long as leather armour.** It still protects less than leather, and still
  enchants better.
- **The Hemp Harem Pants are undyed hemp now**, the colour of the shirt, so they can take dye. For
  the olive they were before, dye them with green and light grey dye together.
- **The Hemp Beanie and the Flip-Flops can no longer be trimmed**, now that they have shapes of their
  own. A trim already on one stays on the item but is not drawn. The shirt and the harem pants still
  take trims.
- **The Decarboxylator, the Infuser and the Hemp Press keep an anvil name**, like a furnace: it
  titles the machine's screen, a broken machine drops with it, and it comes along when a world moves
  from Minecraft 1.21.1 to 1.21.11.
- **Three hemp wool over three planks makes a Hemp Bed now, not a white bed.** Dye the Hemp Bed white
  for the white bed.
- **A bong hit is drawn, not clicked.** Hold use with a packed bong and it comes up to your mouth
  for a second and a half: the water bubbles, smoke gathers in the chamber and climbs the neck, a
  wisp rises from the bowl, and the hit lands when the draw is done. Let go early and nothing is
  spent — no charge, no durability — and the bubbling stops when you do. You walk slowly while you
  draw, as you do while eating. The pipe and the vaporizer still hit on a single click.
- **Creepers are drawn to hemp.** Now and then a creeper wanders into a grown field under open sky,
  prowls it for a while and moves on — only some creepers ever do, and only one to a field at a
  time. A creeper standing in a grown field is very hard to see, so a big farm is worth walling and
  lighting. Seedlings and roofed farms draw nothing. `creepersSeekHemp` in the config's `world`
  section turns it off.
- **Purple Kush's colour is a brighter violet**, so a packed Purple Kush load shows up on every
  device.
- **Level III is back, but only by pairing.** 2.0.1 stopped every helpful effect at level II. In
  2.1.0 a bud smoked together with a concentrate — a pinch of hashish, filtered hashish or charas in
  a spliff, or a moon rock — lifts that bud's helpful effects one level, and the cap with them: two
  buds and a pinch, or any moon rock, reach III; one bud and a pinch, II. A pipe or a bong packed by
  hand holds one material only. Only once: two concentrates do not make IV, and the concentrate's
  own effects are not lifted. The price is the green-out: a load of three is at the top of its odds,
  and a green-out at three is the full one, not the spins.
- **Fields you already have can stress, and spoil.** A flowering plant on bone-dry farmland can
  stress, one growth step in twenty; one ripe plant in fifty gives one of its buds as schwag; and a
  bee's pollination is a growth step like any other, so it takes the same chances.
- **A full green-out also ends Night Vision, Invisibility and Slow Falling**, whatever gave them, a
  potion included, now that hash and Beldía grant them. As in 2.0 it ends every helpful effect the
  mod can give, and only those.
- **The munchies scale on hash too.** Every hash, rosin, Beldía and scorched hemp now gives Hunger
  that grows with the dose, as the plants do since 2.0.1.
- **The Sifting Box says why it refused something.** A filled box with no ice around it tells you
  the wash needs ice on all four sides, and a dry screen tells you it will not mix plant matter with
  kief. Shears on a plant already rubbed for charas say so.

### Fixed

- **Turning effects off turns green-outs off too.** With `"effects": { "enabled": false }` a strong
  hit could still green you out: no effects arrived, but it stripped potion and beacon buffs of the
  kinds the mod grants and your saturation, and locked smoking for a minute.
- **When two strains share the same buds**, as a datapack strain may, packing them always gives the
  mod's own strain, then the lowest id; before, it could change from one world load to the next.
- **Paintings show their title and author again.** On Minecraft 1.21.11 a painting's name lives in
  its own data, and ours had been carried over from 1.21.1 without it, so all six hung with no title
  and no author on their tooltip.
- **An edible eaten just before leaving still hits.** What is still on its way is saved with the
  player now, so logging out, or a server restarting, during the wait no longer loses it; the wait
  picks up where it left off when you come back. Dying still loses it, as it always did.
- **With the Villager Trade Rebalance experiment on, the desert temple, mineshaft and pillager
  outpost chests hold the mod's loot**: Beldía in the temple, hemp seeds in the other two, on both
  loaders. The experiment's chests are the game's own and were taken for a datapack's (a known issue
  since 2.0.1-beta). A chest that a datapack replaces is still left exactly as its author wrote it.

### Notes for pack makers

- **The Hemp Shirt and Hemp Harem Pants are drawn in two layers**, as leather is: a grey
  `textures/item/<id>_dyeable.png` that takes the dye, under `textures/item/<id>.png`, which is drawn
  as it is. The worn armour does the same with `entity/equipment/humanoid/hemp_fiber_dyeable.png` and
  `humanoid_leggings/hemp_fiber_dyeable.png` under the `hemp_fiber.png` it always had. A pack that
  redrew the old textures still works and shows its own art, undyed. The beanie joins
  `#minecraft:freeze_immune_wearables`, and the shirt and harem pants `#minecraft:dyeable`.
- **The worn beanie and flip-flops have new art files.** The beanie is drawn by an item model,
  `models/item/hemp_beanie_worn.json` with `textures/item/hemp_beanie_worn.png`; the flip-flops by
  `textures/entity/equipment/flip_flops.png`. Their areas of `humanoid/hemp_fiber.png` are no longer
  drawn, so a pack that redrew them there needs to move that art. Both leave
  `#minecraft:trimmable_armor`, and with it `#minecraft:head_armor` and `#minecraft:foot_armor`,
  which vanilla builds trimmable armour from; they take armour's enchantments through the
  `#minecraft:enchantable/*` tags directly.
- **The crops' blockstates are multipart now**, with two new properties beside `age` and `half`:
  `condition` (`natural`, `ambient`, `lamp`, `grow_lamp` or `stressed` — how the plant grew: the
  light it kept, or stressed by any cause) and `rubbed`. A stressed
  flowering plant is drawn from `textures/block/<crop>_stage<N>_stressed.png`, Lemon Haze's per
  segment (`_bottom_stressed`, `_middle_stressed`, `_top_stressed`).
- **The level-III cap is a knob.** `maxBuffLevel` in the config's `effects` section (default 2) is
  the plain cap; pairing a bud with a concentrate goes one past it. Raise it for a stronger mod.
- **How each smokeable smokes, what an edible does and what a green-out costs are data.**
  `data/hempdustry/hempdustry/device/` has a file per smokeable — `wooden_pipe`, `bong` (all
  eighteen bongs), `vaporizer` and `spliff` — with the length of its high, its cooldown, its cough
  and nausea odds (1 in N, 0 for never), a `green_out_factor`, and for the three you pack, a `bowl`:
  `hits`, `max_dose` and `spent_yield`. The spliff has no bowl; how big one rolls is its crafting
  recipes. `edible/default.json` is the one bundle every edible gives: each quality's onset — the
  earliest, likeliest and latest tick it can hit, `onset_ticks` `min`, `mode` and `max` — and its
  length, each tier's share of it, and the effects with an amplifier per tier
  and the moment each lands. `green_out/default.json` is the odds per dose, the spins, the full
  green-out and the lockout. The mod's own files are the numbers it played with before, to the tick
  (bar the edible onsets above), so copy one into your datapack and edit it. Only the `hempdustry` namespace is read, so a
  datapack overrides a file by writing to the same path. A missing file falls back to the built-in
  numbers; a malformed one stops the world loading, as any broken datapack entry does. They are
  read when the world opens, like strains, so a change needs a restart: `/reload` does not re-read
  them. The config's multipliers, caps and switches still have the last word, and durability and
  enchantability stay with the item, as for vanilla's tools.
- **Hash is data.** Hashish, filtered hashish, charas and rosin are strains with no seeds and no
  flower, so a datapack rebalances them — or adds a resin of its own — in
  `data/<namespace>/hempdustry/strain/` like any other strain. Strains gain three optional fields,
  `dose_per_item`, `green_out_factor` and `cough_factor`, and each effect four more,
  `duration_factor`, `on_exhale`, `chance` and `max_amplifier`; `seeds` and `flower` are optional now. Every strain
  file written for 2.0 loads unchanged.
- **A loot entry type, `hempdustry:spoiling`**, turns some of what another entry drops into a
  different item — it is how a crop's buds become schwag, and every number is in the crop's loot
  table: `child`, the entry it wraps; `into`; an optional `enchantment`; and `one_item_chances`
  (one item, once) and `each_item_chances` (every item, each) listed per level of that enchantment,
  the way vanilla's `table_bonus` lists its `chances`. What comes out always adds up to what the wrapped entry made.
- **A new recipe type, `hempdustry:pressing`**: one item in, one out. All five Hemp Press recipes
  are ordinary JSON. The Infuser's `infusing` recipe gains an optional `scorched_hemp` field, and a
  recipe written for 2.0 still loads.
- **New tags.** `#hempdustry:siftable/flower`, `siftable/trim`, `siftable/resinous` and
  `siftable/kief` decide what the Sifting Box takes and how fast it fills.
  `#hempdustry:hash_cutters` is what cuts a bar — swords, and `#c:tools/knife` for modded knives.
  `#hempdustry:grow_lamps` (a block tag) is what counts as a Grow Lamp, and
  `#hempdustry:not_grow_lights` is what is bright but never lights a plant — fire, campfires and
  lava. The biome tag `#hempdustry:beldia_gen` is where wild Beldía grows, and the block tag
  `#hempdustry:beldia_soil` is the ground it grows on, planted or wild — sand, red sand and any
  mod's `#c:sands`, never suspicious sand. The leaf's banner
  pattern hangs off `#hempdustry:pattern_item/hemp_leaf`, so a datapack can add another. Both beds
  are fed from `#c:fertilizers`.
- **A placement modifier, `hempdustry:in_beldia_biome`**, checks every plant of a patch rather than
  the patch's centre, because a patch spreads past the edge of its biome.
- **Two advancement triggers learn new filters**, all optional, so a 2.0 advancement still loads.
  `hempdustry:harvest_hemp` takes `condition` — the record the plant kept (`natural`, `ambient`, `lamp`,
  `grow_lamp` or `stressed`) — and `bed`, a vanilla block predicate tested against the block under
  the plant. `hempdustry:smoke` takes `strain`, a strain id matched against every strain in the load.
- **For addon authors:** a strain's optional seeds and flower are `Strain.seedItem()` and
  `Strain.wildFlower()`. 2.0's `seeds()` and `flower()` (air for a strain with no plant), its
  seven-argument constructor, `Strain.effects(int, int)` and `SmokeContents.effects(int)` are still
  there, deprecated, so an addon built against 2.0 keeps working.
- **For addon authors on NeoForge:** the four addon events are NeoForge events in
  `com.warlonmhite.hempdustry.api`, posted on `NeoForge.EVENT_BUS`: `AllowSmokeEvent` (cancel it to
  refuse the hit), `AfterSmokeEvent`, `AfterEatEvent` and `AfterInfuseEvent`, carrying what Fabric's
  `HempdustryEvents` carry. Nothing changes on Fabric.
- **On NeoForge, compost chances, furnace fuel and the wild patches are data**, as NeoForge keeps
  them: the `neoforge:compostables` and `neoforge:furnace_fuels` data maps, and one
  `neoforge:add_features` biome modifier per wild patch under `data/hempdustry/neoforge/biome_modifier/`,
  reading the same biome tags as on Fabric. A datapack can change any of them there.

### Known issues

- **Russian is not finished**: most of 2.1's new text shows in English there for now.
- **A hash spliff's name reads one level low**: a spliff of two buds and a pinch says II and gives
  III.

## [2.0.3] — 2026-10-05

### Fixed

- **Packing counts one bud per slot.** Crafting takes one item from each slot, but packing counted
  the whole stack: three buds stacked in one slot beside an empty bong packed a level-III bowl and
  used up one bud, in a crafting table or a Crafter alike. A bowl's level is now the number of slots
  holding buds.
- **Breaking a running Infuser gives back its batch.** A broken Infuser dropped only what was still
  in its slots: the hemp already drawn into the batch, up to 24 of it, was lost, and a finished tub
  dropped its cannabutter rather than handing back its hemp. Breaking the Infuser or the
  Decarboxylator also updates a comparator beside it again.
- **A world moved from Minecraft 1.21.1 keeps the items inside its machines.** Minecraft upgrades
  every item in a world that changes version, but it skipped the ones in a Decarboxylator or an
  Infuser, so an enchanted bow left in an oven's fuel slot arrived with no enchantments.
- **Hemp fibre repairs the hemp outfit on an anvil.** Nothing repaired it at all.
- **A datapack strain that reuses another strain's items no longer crashes the creative
  inventory.** The tab added those seeds, buds and flower a second time, which the game refuses:
  pressing E crashed the client, and the whole Hempdustry tab vanished from JEI. Each shows once now.
- **The bong and the smoke come from the smoker.** Both sounds were stereo, which Minecraft plays at
  full volume with no position, so everyone within 16 blocks heard every hit as if it were their
  own. They are mono now, and fade with distance like any other sound.
- **Bookmarking a Hempdustry page in JEI works.** It did nothing.
- **A very small `greenOutChanceMultiplier` no longer makes every hit a green-out.** A value just
  above 0 overflowed into certainty; it now means almost never, as it should.
- **`/hempdustry reload` no longer sends you to `/reload` for strains**, which never re-read them:
  strains are read once, when the world opens, so changing one takes a restart. The 2.0.0 notes below
  said `/reload` applies an edited strain; it does not.

## [2.0.2] — 2026-09-29

The first stable release. From here on, a world made with any version of Hempdustry 2 opens on every
later one, with nothing for you to do: nothing is renamed or removed, and a datapack or resource pack
that works keeps working.

### Breaking

- **The two potted hemp flowers no longer register an item.** `hempdustry:potted_indica_flower` and
  `hempdustry:potted_sativa_flower` were items absent from the creative tab and obtainable only with
  `/give`, though they showed in recipe viewers' item lists — vanilla has no item for any potted
  plant, because the plant is the item. If you gave yourself one it is gone. **Potted hemp flowers
  already placed in your world are untouched**, planting a wild flower in a pot works as before, and
  middle-clicking one still hands you the flower. Done now because 2.0.2 is the first stable release,
  after which no id can be removed.

### Fixed

- **Llamas wear hemp carpet.** On Minecraft 1.21.11 a llama refused it: the carpet was missing
  what the game now asks a carpet before a llama may wear it. It goes on a llama or a trader llama
  like any other carpet, and draws in hemp cloth.
- **Hemp trapdoors and potted hemp flowers drop when broken.** Breaking either gave back nothing
  at all; a trapdoor now drops itself, and a pot gives back the pot and the plant, as vanilla's do.

## [2.0.1-beta] — 2026-09-23

### Breaking

- **The two crop blocks no longer register an item.** `hempdustry:indica_crop` and
  `hempdustry:sativa_crop` were items with no model, absent from the creative tab and obtainable only
  with `/give` — vanilla wheat has no such item either, because the seeds are the item. If you gave
  yourself one it is gone. **Planted crops, the seeds and everything the plants drop are untouched**,
  and middle-clicking a growing plant still hands you its seeds. Done now rather than later because
  removing a registry id stops being allowed at 2.0.0 stable.
- **Hoppers and pipes can no longer put milk into the Infuser.** Its milk slot and bucket-return
  slot are gone (see *Changed*), so a hopper line that fed it milk buckets stops doing so. Point a
  **dispenser** at the tub instead: it pours the milk in and keeps the empty bucket, and a
  comparator behind the tub reads 0 once a batch is collected, so the dispenser can refill it on
  its own. Hemp still goes in by hopper exactly as before, and the spout still pours the
  cannabutter out. **Nothing in your world is lost** — a bucket a beta world left in either old slot
  pops out of the top of the tub the first time it loads.

### Added

- **A Russian translation**, by **MargoxaTheGamer** — the whole mod, translated by hand.
- **A German translation**, by **Gülps'sch420** — German, and Swiss German for Switzerland,
  translated by hand, with an Austrian locale adapted from her German. Twelve locales now ship:
  five English variants, three French, three German and Russian.
- **Recipe pages in [REI](https://modrinth.com/mod/rei)**, alongside the JEI ones the mod already
  had. Both viewers show the same three pages — Decarboxylator, Infuser and the cauldron's retting
  and washing — and the same packing rows in the crafting tab, because both read one description of
  what the mod does rather than two. Install either, neither, or the other one; nothing in the mod
  loads a line of viewer code unless the viewer is there.
  - The cauldron page is the one worth having: retting and washing are not recipes, so the recipe
    book cannot show them and no datapack can list them.
- **Three advancements for the kitchen**, which had foods the tree never mentioned. **Hemp Hearts**
  for eating anything made from hemp seed, **Got Bhang?** for drinking bhang, and **Club des
  Hashischins** for eating dawamesk — named after the 1840s Paris club whose members, Gautier and
  Baudelaire among them, ate exactly that. The seed foods share a new item tag,
  `#hempdustry:hemp_seed_foods`, so a datapack can add its own.
- **Shears tell you why they did nothing.** On a plant too young to trim, or one already trimmed in
  its current window, the action bar says so.
- **A ripe plant smells.** Now and then a faint wisp curls up off the top of a plant that is ready to
  harvest, so a finished field can be told from a growing one from across the farm. The ripe art
  still says the same thing on its own; the wisps are a second cue. They follow vanilla's Particles
  setting (Decreased thins them, Minimal hides them), and `ripeAroma: false` in the `client` section
  of `config/hempdustry.json` turns off just these. A plant with a block on its head gives off
  nothing. They cost the server nothing at all, and a client the same frame rate with or without
  them, even standing in a field of 26,000 ripe plants.
- **A Block of Hemp Leaves.** Nine hemp leaves pack into a block and come back out of it, the
  storage block the leaf never had; it sits beside the hemp bale in the creative tab. It behaves like
  leaves: quick to break with shears, a hoe or a sword, it burns, a piston pops it, and it composts.
  Like any leaves, a sapling or a huge mushroom that grows into it takes its place.
- **The bong sounds like a bong.** It bubbles on the hit and the inhale follows once the water
  clears, where it used to share the pipe's sound.

### Changed

- **Smoking and edibles are rebalanced so the strongest thing in the mod no longer arrives in the
  first hour.** A bong of three Lemon Haze used to give Speed III and Haste III, more than a full
  beacon, from some glass and three buds.
  - **No helpful effect goes above level II** — Speed, Haste, Resistance, Absorption and the rest,
    from smoking and from edibles alike. That is where a beacon stops.
  - **A third bud now makes the high last longer instead of stronger.** A bong or spliff of three
    lasts half as long again as one of two.
  - **The price still grows with the dose.** A bong of three is still Weakness III on Lemon Haze and
    Mining Fatigue III on Purple Kush, and **Hunger now grows with the dose too**, from I to III. It
    used to stay at I, which cost about one food point that a fed player never saw.
  - **A green-out at a dose of three is now a real one.** It ends every effect of a kind the mod
    hands out as a buff — Speed, Haste, Resistance, Absorption, Regeneration, and any buff a
    datapack strain adds — **whatever gave it to you**, a golden apple or a potion included. Effects
    the mod never gives, such as Fire Resistance, are left alone. It also empties your saturation,
    knocks you down for thirty seconds and keeps you from smoking for a minute. A green-out at a dose
    of two is the short dizzy spell it always was.
  - **Edibles last longer as they get stronger, rather than hitting harder.** Absorption stops at II,
    Resistance and Regeneration are level I, and a stronger butter makes the effect last longer.
    **Perfect cannabutter's edibles only ever slow you to Slowness I.** The munchies now last the
    whole high instead of a minute.
  - Server owners and modpack makers can raise the ceiling again: the new `maxBuffLevel` setting in
    `config/hempdustry.json` (default 2) caps only the helpful effects, and the strains are still a
    datapack.
- **Milk is poured into the Infuser by hand, like water into a cauldron.** Right-click the tub with
  a bucket of milk or hemp milk: it fills, and you get the empty back. Right-click with anything
  else — or with milk while it is already full — and the screen opens as before, so the pour and
  the screen share one button without getting in each other's way. In the screen, the two bucket
  slots are replaced by a milk indicator beside the flame, and the recipe pages in JEI and REI now
  say the milk is poured in. The tub still holds one milk and makes one cannabutter per batch.
- **Wild hemp is much harder to find.** Wild Purple Kush and Lemon Haze now turn up about a fifth as
  often as before, and a find is usually one to four plants rather than a field. Every so often you
  will still stumble on a big patch of six to eight. Only newly explored land is affected; wild
  plants already standing in your world stay where they are.
  - Bone meal on grass could also grow wild hemp, anywhere it grows wild — an endless free supply
    of seeds. It grows only vanilla flowers now.
  - Wild Purple Kush now really does grow on the moss of lush caves, a plant here and there. It was
    meant to from the start, but it was being planted before the moss was laid and never took.
- **Minecraft 1.21.11 is now the main line.** 2.0.0-beta shipped a 1.21.11 build beside the 1.21.1
  one; from here on, 1.21.11 is where new work lands. **Your world comes with you**: every item,
  block, recipe, tag, advancement and saved machine keeps the id and the save key it had, so a world
  made with either `2.0.0-beta` build opens on this one as itself.
  - **Still on 1.21.1?** That build is not going anywhere. The last version of that line is kept on
    its own `1.21.1` branch, can still be built and played, and gets anything that costs nothing to
    give it — the REI pages above landed on both. It is simply not where the mod is going.
  - Requires **Fabric Loader 0.18.2** and **Fabric API 0.139.4** or newer.
- **Purple Kush and Lemon Haze seeds no longer look alike.** Both strains shipped the same picture,
  so a hotbar could not tell one from the other. They keep the same scatter of seeds, each leaning
  towards its strain's colour: Purple Kush a cool violet-grey, Lemon Haze a warm olive.
- **Lava heats the Infuser.** Lava underneath works like a campfire, and a lava cauldron is the tidy
  way to do it: a full block that lasts for ever. `#hempdustry:heat_sources` had the magma block but
  not the lava itself.
- **The hemp bale composts now**, at hay's rate, as does the new Block of Hemp Leaves.
- **Every player gets the in-game update notice now, wherever they got the mod.** Updates on
  CurseForge, NexusMods and GitHub were always there to download, but the notice only asked Modrinth,
  where the mod is still in review, and its chat line only mentioned Modrinth, so it never fired. It
  now reads a small update file published with the mod, tells you once when a newer version is out,
  and its link opens the download page. `client.updateCheck: false` still turns it off.

### Removed

- **No EMI recipe pages on 1.21.11**, as in the 2.0.0-beta build for it, and not by choice: EMI has
  never been released for any Minecraft version past 1.21.1, so there is nothing for the plugin to
  attach to. **JEI is unaffected** and shows the same Decarboxylator, Infuser and cauldron pages it
  always did. The EMI plugin is kept intact on the `1.21.1` branch and comes straight back the day
  EMI ships for a version this mod targets.

### Fixed

- Hemp milk drank in complete silence, and bhang made an eating noise rather than a drinking one.
  Both now sound and animate like the drinks they are.
- The advancement tab drew its background as missing-texture magenta.
- Every block from the mod showed a raw id like `item.hempdustry.decarboxylator` in hand and in the
  creative tab instead of its name.
- The in-game update checker was asking Modrinth for builds for the wrong Minecraft version, so it
  would have quietly never found one. It now asks about the version you are actually running.

*(All four were introduced by the port and fixed before it shipped; none of them ever reached a
release build.)*

- **`cropGrowthMultiplier` did not do what it said.** Small settings were rounded away — 1.2 grew
  Purple Kush no faster at all — 1.5 and 2.0 grew it at the same speed, and some settings grew
  Lemon Haze faster than asked. It now scales the growth chance itself, so 2.0 really is twice as
  fast. **At the default of 1.0 nothing changes.**
- **Hemp plants floated a pixel above farmland.** They now sit in it, the way vanilla crops do.
- **JEI's recipe pages had lost every note under their recipes**: the fuel and cooking time,
  the Infuser's pouring, heat and batch notes, and the cauldron's counts per water level. On
  1.21.11 they were being drawn fully transparent. They show again, and each page is now wide
  enough to hold them in any language. REI always drew its notes, but ran them off the recipe and
  under its own corner button the same way; its pages widen to fit too.
- **Two hemp planks made six sticks from the recipe book, but four when laid in the grid by hand.**
  Hemp planks now make four sticks like any other planks, however they are crafted. For more sticks
  out of hemp, make them from stems.
- **A typo in `config/hempdustry.json` no longer wipes the file.** A file the mod could not read —
  broken JSON, or a word where a number goes — was written over with every default, taking all your
  other settings with it, and `/hempdustry reload` still said it had worked. Now the file is left
  exactly as it is, the settings already running stay, the log says what is wrong, and the reload
  command says it failed.
- **A hemp boat no longer spoils Minecraft's upgrade of the entities around it.** When a world moves
  to a newer Minecraft, the game rewrites every saved entity into the new format, and it could not
  read a hemp boat or hemp chest boat — so it skipped every entity in that chunk. Moving a world from
  1.21.1 to 1.21.11, an armour stand beside a hemp boat came out with no armour. The game now knows
  both boats, the entities around them are upgraded like any others, and what a hemp chest boat
  carries is upgraded too. Move a 1.21.1 world to 1.21.11 with this version or later, not with
  2.0.0-beta's 1.21.11 build.

### Known issues

- **With the Villager Trade Rebalance experiment turned on, five chest types hold nothing of ours.**
  That experiment ships as a datapack and replaces the desert pyramid, mineshaft, outpost, ancient
  city and jungle temple tables, and this mod deliberately never injects into a datapack's table —
  a pack that replaces a chest meant to replace it. So in such a world the mineshaft and outpost
  carry no hemp seeds. Every other chest, and tall grass, are unaffected, and the experiment is off
  by default.
- **A player's first join after updating may log
  `Tried to load unrecognized recipe: hempdustry:stick_from_planks removed now.`**, and a warning
  about the advancement that unlocked it. That is the six-stick recipe removed above; the game drops
  it from the recipe book and never mentions it again. It is harmless.

## [2.0.0-beta] — 2026-09-03

The first public build of the rewrite, and a beta because most of it has never been played. The
feature list below is what 2.0.0 will be; what the beta is asking for is whether it holds up with a
player in it.

**What "beta" means for your world.** The intent is that a beta world opens on 2.0.0, and the mod
already ships compatibility shims it did not strictly owe anyone. But the promise that a world always
survives an update starts at **2.0.0 stable**, not here — if play-testing turns up something that
should have been built differently, the beta is when it is still cheap to fix. Any build that does
break something will say so under an explicit **Breaking** heading, naming what you lose. Keep a
backup of a world you care about, as with any beta.

**Hempdustry 2 — the Fabric rewrite.** The mod was originally a Forge 1.16 mod built with MCreator;
this is a hand-written rewrite for Fabric, and this was the first release on that line
(Minecraft 1.21.1, with a build for 1.21.11 beside it). The version
number marks the rewrite rather than feature parity: some of the original's content has been
reimagined, and some has not been ported yet.

If you played the original, the plant, the smoking gear and the building materials will be familiar;
almost everything else is new or works differently.

### Added — the plant

- **Two strains, Purple Kush and Lemon Haze**, each with its own crop, seeds, buds and wild flower.
  They differ in plant shape and in what they drop, not in a claimed difference of feeling: Purple
  Kush is a short, leafy two-block plant; Lemon Haze is three blocks tall, grows slower, needs
  headroom, and pays out in stems where the other pays in leaves.
- **Wild flowers generate** across a curated set of biomes — jungle, swamp and lush caves for Purple
  Kush; savanna through to badlands for Lemon Haze, thinning out as the ground gets harsher. Shears
  or Silk Touch lift one intact for a flower pot.
- **Hemp seeds turn up in tall grass** and in a handful of exploration chests, so the mod can be
  stumbled into rather than sought out.
- **Defoliation.** A growing plant can be sheared twice, in two windows during its life. Each cut
  gives a hemp leaf immediately and shifts that plant's harvest one step towards buds and away from
  leaves. Ignoring it is a perfectly good way to play.
- Bees pollinate hemp; parrots and chickens eat the seeds; goats eat the leaves.

### Added — smoking

- **A spliff, a wooden pipe and a bong.** What is loaded is data on the item rather than a separate
  item per combination, the same way a potion carries its contents.
- **The device sets the duration, the dose sets the strength.** Packing more buds raises the effect
  level; the bong's bowl simply holds more than the pipe's.
- **Every strain is a bundle of good and bad**, and dosing raises both halves. Purple Kush trades
  mining speed for damage resistance; Lemon Haze trades melee damage for movement and mining speed.
- **Green out** — a big dose carries a real chance of losing the hit entirely and spending a while
  nauseous and useless instead. A single-bud hit never can.
- Pipes and bongs are damageable, enchantable and anvil-repairable, packed or empty.

### Added — the cannabutter chain

- **Decarboxylator**, the mod's first machine: a hemp-brick oven with three trays that cook on their
  own timers. Deliberately expensive; edibles are meant to be a goal rather than a first-day crop.
- **A water cauldron** does two jobs — rinsing decarboxylated hemp, which decides how good the
  result can get, and **retting** hemp stems, which then break into more fibre in the crafting grid
  than dry ones.
- **Infuser**, a hempcrete tub that takes its heat from whatever is burning underneath it. A batch
  carries two independent axes — strength and quality — and pours itself into an adjacent container
  through a visible spout once it peaks.
- **Cannabutter**, carrying both axes into whatever you cook with it.

### Added — food

- **Edibles:** Space Cookies, Space Brownies, Space Cake, Cannabutter Toast, Dawamesk and a Bucket
  of Bhang. One batch of butter spreads across eight cookies or concentrates into a single dawamesk,
  and that dilution is what separates the tiers.
- **Edibles do not hit straight away.** Thirty seconds to three minutes pass before anything
  happens, the first thing you feel is your legs getting heavy, and the good part arrives after
  that. A better batch of butter narrows the wait and makes the effects last longer.
- **Food with nothing psychoactive in it:** toasted hemp seeds, a hemp seed bar, a bucket of hemp
  milk, and siemieniotka, the Silesian hemp-seed soup eaten at Christmas Eve.
- **Hemp milk works anywhere milk does.** It clears effects the way cow's milk does, and it is
  accepted by the Infuser, by Space Cake and bhang, and by vanilla's cake — so the whole cannabutter
  chain, and a cake, can be had without ever finding a cow.

### Added — materials and building

- **A cloth chain** — stems → fibre → canvas → hemp wool → hemp carpet, reversible one step at a
  time. Canvas stands in where vanilla uses leather, hemp wool where vanilla uses wool; between them
  you can reach books, item frames, paintings and a bed without a cow or a sheep.
- **Hempcrete**, including a powder form that sets on contact with water like concrete.
- **Hemp bricks** and a full **hemp plank set** — stairs, slabs, doors, trapdoors, fences, signs,
  hanging signs, boats — fireproof, the way Crimson and Warped are.
- **A hemp armour set**: beanie, shirt, harem pants and flip-flops. It is not good armour, but it
  takes enchantments and armour trims like any other.

### Added — everything else

- **Twenty-one advancements** covering cultivation, smoking, the cannabutter chain and the edibles.
- **Two music discs** with original tracks by [Nefuß](https://nefu1.bandcamp.com/) — *Moonlight* and
  *Robadob* — droppable by creepers and findable in dungeon and mansion chests.
- **Six paintings.**
- **Eight locales**, kept 1:1 — five English variants and three French, with regional vocabulary
  rather than copy-paste.
- **The Infuser simmers audibly.** A looping simmer plays while and only while a batch is actually
  cooking — milk in the tub and heat underneath. Subtitled in all eight locales.
- **An update checker** that tells you once, on your first world join, if a newer release exists.
  Client-side only, silent on any failure, and switched off with `client.updateCheck: false` in
  `config/hempdustry.json` — which is what a pack with pinned versions generally wants.

### Notes for pack makers

- **Fabric API is required.**
- The mod is required on **both client and server**.
- **`config/hempdustry.json` is written on first run**, commented, with every knob at its default —
  effect duration and strength, the effect master switch (an "industrial hemp only" mode), green-out
  and nausea toggles, cooldowns, crop and machine speed, the Infuser's two timings, the mod's
  additions to vanilla loot tables, and `client.updateCheck`. Everything but that last one is applied
  server-side, so a client needs no matching file. `/hempdustry reload` re-reads it. A knob added in a
  later version appears in an existing file at its default; there is no migration step.
- **Listing the mod in a pack is fine, monetised or not** — the launcher downloads it from Modrinth,
  so no licence is engaged at all. **Embedding, mirroring, modifying and forking are also permitted**,
  non-commercially, with credit and share-alike on anything adapted; the art and music are
  CC BY-NC-SA 4.0 and the code is AGPL-3.0-only, which does not restrict commercial use at all.
  **Only a commercial use needs to ask.** Full table in [CREDITS.md](CREDITS.md), inside the jar.
- **EMI and JEI plugins are included.** Both show the Decarboxylator, the Infuser and the two water-
  cauldron soaks, and both list every way to pack a pipe or a bong in the ordinary crafting category,
  where "move ingredients into the grid" works on them. REI is not supported.
- Both directions of item automation work with Fabric storage mods: the machines can be extracted from
  by any pipe, and **the Infuser's spout pours into anything that exposes a storage** — an AE2
  interface, a Modern Industrialization pipe — as well as ordinary chests, hoppers and minecarts.

#### Saves and updates

**From 2.0.0 onward a world opens on every later version, with no migration script and nothing for
the player to do.** Registry ids, item components, block entity data, blockstates, advancement ids and
the datapack formats below are all treated as frozen after this release; anything that has to change
ships a fallback that keeps reading the old form. If an update ever cannot honour that, it will be a
major version and it will say so here.

#### For datapack and resource-pack authors

- **Strains are a datapack registry.** `data/<your_pack>/hempdustry/strain/<id>.json` — note the
  `hempdustry` directory inside your namespace; a file without it is silently ignored. Fields:
  `translation_key`, `color`, `seeds`, `buds`, `flower`, optional `model_index` and `effects`. Edit a
  shipped strain by writing the same id, and `/reload` applies it.
- **A strain you add gets its own look for free.** Leave `model_index` at `0` and the spliff tip and
  device bowls are tinted with your `color`. Colours multiply, so pick the *brightest* point of the
  range you want rather than the middle. `model_index` 1–99 is reserved for this mod; use 100+ only if
  you are also shipping textures.
- **Resource packs**: the smoking gear draws as base art on `layer0` plus a tinted mask on `layer1`.
  Keep that split when replacing the art. Item properties are `hempdustry:packed` (0/1) and
  `hempdustry:strain` (a `model_index`).
- **Convention tags joined**, so recipes elsewhere find hemp without either side knowing about the
  other: `c:crops/hemp`, `c:bricks/hemp`, `c:storage_blocks/hemp`, `c:concretes`,
  `c:concrete_powders`, `c:strings`, `c:leathers`, `c:buckets/milk`, `c:armors`, `c:music_discs` and
  the `c:foods` family.
- **`#hempdustry:heat_sources`** — add a modded forge or crucible and it will heat an Infuser.
  **`#hempdustry:milk_buckets`** — add another mod's milk and the Infuser will take it.
- **Both machines run on datapack recipes.** `hempdustry:decarboxylating` takes `ingredient` and
  `result`, one file per input — that is how another mod's buds get into the oven, and how a pack
  changes a yield. `hempdustry:infusing` is a single file describing the whole tub: `container`,
  `hemp`, `washed_hemp`, `result`. Strength and Quality are measured by the machine and are not part
  of the recipe. Both are rebalanceable with KubeJS and CraftTweaker.

#### For mod authors

- **There is an API package**, `com.warlonmhite.hempdustry.api`, with four Fabric events:
  `ALLOW_SMOKE` (veto a hit — a sober zone, a jail plugin, an accessibility mod), `AFTER_SMOKE` and
  `AFTER_EAT` (your own effect, a tolerance system, a quest task) and `AFTER_INFUSE` (a batch of
  cannabutter collected, with its strength and grade). All fire on the server thread.
- **Counting consumption means listening to two events, not one.** A hit is `AFTER_SMOKE`, an edible
  is `AFTER_EAT`; an addon watching only the first sees half the traffic.
- **That package is frozen from this release**, along with the types its signatures name. New events
  may be added; none will be removed or re-shaped. Everything outside it is internal.
- Compile against it from Modrinth's maven:

  ```gradle
  repositories { maven { url = "https://api.modrinth.com/maven" } }
  dependencies { modImplementation "maven.modrinth:hempdustry:2.0.0-beta+1.21.1" }
  ```

[Unreleased]: https://github.com/warlon-mhite/hempdustry-java/compare/v2.2.1%2B26.4.1...HEAD
[2.2.1+26.4.1]: https://github.com/warlon-mhite/hempdustry-java/releases/tag/v2.2.1%2B26.4.1
[2.2.1+26.3]: https://github.com/warlon-mhite/hempdustry-java/releases/tag/v2.2.1%2B26.3
[2.2.0+26.3]: https://github.com/warlon-mhite/hempdustry-java/releases/tag/v2.2.0
[2.1.2+26.3]: https://github.com/warlon-mhite/hempdustry-java/releases/tag/v2.1.2
[2.1.1+26.3]: https://github.com/warlon-mhite/hempdustry-java/releases/tag/v2.1.1
[2.1.0+26.3]: https://github.com/warlon-mhite/hempdustry-java/releases/tag/v2.1.0
[2.1.0+26.2]: https://github.com/warlon-mhite/hempdustry-java/releases/tag/v2.1.0
[2.1.0]: https://github.com/warlon-mhite/hempdustry-java/releases/tag/v2.1.0
[2.0.3]: https://github.com/warlon-mhite/hempdustry-java/releases/tag/v2.0.3
[2.0.2]: https://github.com/warlon-mhite/hempdustry-java/releases/tag/v2.0.2
[2.0.1-beta]: https://github.com/warlon-mhite/hempdustry-java/releases/tag/v2.0.1-beta
[2.0.0-beta]: https://github.com/warlon-mhite/hempdustry-java/releases/tag/beta
