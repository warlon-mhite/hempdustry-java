# Hempdustry

*Minecraft for stoners and hemprepreneurs.*

A hemp and cannabis mod for **Minecraft 26.3** on **Fabric** and **NeoForge**. Grow it, harvest it, smoke it, cook with
it or use it as a building material, because that is most of what hemp has
actually been for over the last five thousand years.

[![Minecraft](https://img.shields.io/badge/Minecraft-26.3-brightgreen)](https://www.minecraft.net/)
[![Fabric](https://img.shields.io/badge/Loader-Fabric-lightgrey)](https://fabricmc.net/)
[![NeoForge](https://img.shields.io/badge/Loader-NeoForge-lightgrey)](https://neoforged.net/)
[![Java](https://img.shields.io/badge/Java-25-orange)](https://adoptium.net/)
[![Code](https://img.shields.io/badge/Code-AGPL--3.0-blue)](LICENSE)
[![Art & music](https://img.shields.io/badge/Art%20%26%20music-CC%20BY--NC--SA%204.0-blue)](https://creativecommons.org/licenses/by-nc-sa/4.0/)

**Download:** [GitHub releases](https://github.com/warlon-mhite/hempdustry-java/releases)

**Needs:** on Fabric, [Fabric Loader](https://fabricmc.net/use/) and [Fabric API](https://modrinth.com/mod/fabric-api);
on NeoForge, [NeoForge](https://neoforged.net/) and nothing else. Each loader has its own download,
named for it (`hempdustry-fabric-…`, `hempdustry-neoforge-…`). JEI or REI (REI on Fabric only, for now) is optional, and with either one the mod adds pages for its machines, for packing a pipe
or bong, and for the cauldron steps. On a dedicated server, JEI shows Hempdustry's crafting recipes
only if JEI is installed on the server too: since Minecraft 1.21.2 a server no longer sends players
its recipes. The machine and packing pages show either way.

> **Status: version 2.2.2, stable**
> This is a rewrite, for Fabric and NeoForge on 26.3, of an older Forge 1.16 mod (GanjaCraft) built with
> MCreator. "Hempdustry 2" is the marker of that rewrite, not a claim that everything from the
> original is back. Some features have been reimagined and the mod is a bit different from the original.
>
> **Stable** is a promise about your worlds, not a claim that nothing is left to find: from 2.0.2 on,
> a world made with any version of Hempdustry 2 opens on every later one, with nothing for you to do.
> It builds, it loads on a dedicated server without a warning, its data all validates, and it has
> been through a real client on both Minecraft versions. Bug reports are still welcome.

---

## What's in it

### The plant

Three strains, **Purple Kush**, **Lemon Haze** and **Beldía**, each with its own crop, seeds and
buds, and a wild flower for the first two (wild Beldía is the ripe crop itself). They differ in shape and in what they give you rather than in some claimed
difference of feeling: Purple Kush is a short, leafy two-block plant, Lemon Haze is a three-block one
that grows slower, wants headroom, and pays out in stems instead of leaves, and Beldía, the old
landrace of Morocco's Rif, grows on watered sand rather than farmland.

Wild flowers generate across a curated set of biomes — jungle, swamp and lush caves for Purple Kush,
savanna through to badlands for Lemon Haze, desert riverbanks for Beldía — and the first two can be
sheared up intact for a flower pot. Hemp
seeds also turn up in tall grass and in a handful of exploration chests, so you can stumble into the
mod without looking for it.

**Defoliation.** A growing plant can be sheared twice, in two windows during its life. Each cut hands
you a hemp leaf on the spot and shifts that plant's eventual harvest one step towards buds and away
from leaves. Ignoring it entirely is a perfectly good way to play — the plant matures either way, it
just finishes leaf-heavy instead of bud-heavy.

Bees will pollinate hemp. Parrots and chickens eat the seeds; goats eat the leaves.

**Growing indoors.** A **Grow Pot** you water with a bottle and feed with bone meal, a **Hydro Tray**
that grows hemp twice as fast while its pump runs, and a **Grow Lamp** to hang over them for extra
buds. A plant remembers the light it grew under, and one that loses it while flowering, or is
neglected in its bed, *stresses*: it looks it, it seeds, and its buds can come off as schwag.

### Smoking

Four things to smoke with — a **spliff**, a **wooden pipe**, a **bong** and a **Redstone
Vaporizer**, which never greens you out and hands the spent bud back — and what's loaded is data on
the item rather than a separate item per combination, the same way a potion carries its contents.

- **The device sets the duration, the dose sets the strength.** Pack more buds for a stronger hit;
  the bong's bowl simply takes more of them than the pipe's. A helpful effect stops at level II,
  where a beacon stops, so a third bud makes the high last longer instead — unless the bud is
  smoked with hash, which lifts it one level more.
- **Every strain is a bundle of good and bad.** Purple Kush trades mining speed for damage
  resistance; Lemon Haze trades melee damage for movement and mining speed. Dosing raises both halves.
- **Green out.** Big doses carry a real chance of losing the hit entirely and spending a while
  nauseous and useless instead; at a dose of three it also ends the high you already had and keeps
  you from smoking for a minute. A single-bud hit never does.
- Pipes and bongs are damageable, enchantable and anvil-repairable, packed or empty.
- **Bongs come in all sixteen colours of glass**, and in tinted glass too. A bong hit is *drawn*:
  hold use and it comes up to your mouth, bubbling and filling with smoke, and the hit lands when the
  draw is done. Let go early and it costs nothing.
- **Put your bong down.** Empty, a right-click stands it on the table; packed, sneak and right-click.
  Break it and it comes back exactly as it went down.

### Hash

The resin, taken off the plant the three ways the trade does it. Shake buds or trim over the
**Sifting Box** for **kief**, or fill it with water, pack ice around it and wash out **bubble hash**;
rub **charas** off a living plant with shears. The **Hemp Press**, heated from below, presses kief
into **hashish**, cleaner powder into **filtered hashish** and that into **rosin**, the strongest and
plainest thing in the mod. Hash is for smoking only: packed into a pipe or a bong, rolled into a
spliff with a bud, or as the coat on a **moon rock**.

### From crop to cannabutter

A four-step chain, and each step is a thing you can see happening:

1. **Decarboxylator** — a hemp-brick oven with three trays that cook on their own timers. It is
   expensive on purpose; edibles are meant to be a goal, not a first-day crop.
2. **A water cauldron** — rinse the decarboxylated hemp. Optional, but it decides how good the
   result can get. (The same cauldron also *rets* hemp stems, and a retted stem breaks into more
   fibre in the crafting grid than a dry one: six against four.)
3. **Infuser** — a hempcrete tub around a cauldron that takes its heat from whatever is burning
   underneath it. A campfire is cheap and always lit; a furnace only works while it is itself busy.
   The batch carries two independent axes, **strength** (how much hemp went in) and **quality** (how
   patient and how well-prepared you were), and pours itself into a chest through a visible spout
   when it peaks.
4. **Cannabutter**, and then the food.

### Edibles, and food that isn't

**Space Cookies, Space Brownies, Space Cake, Cannabutter Toast, Dawamesk** and a **Bucket of Bhang**.
One batch of butter spreads across eight cookies or concentrates into a single dawamesk, and that
dilution is what sets the tiers apart.

They do not hit straight away. There's a delay — about a minute and a half from a perfect batch,
anything from 45 seconds to 4:20 from a rough one — before anything happens, the first thing you
feel is your legs getting heavy, and the good part arrives after that. A better batch of butter
narrows how unpredictable the wait is, brings it sooner and makes the effects last longer. Eating a second one because the first "isn't working" is a mistake the game
will let you make.

Separately, and with nothing psychoactive in it at all: **toasted hemp seeds**, a **hemp seed bar**,
a **bucket of hemp milk** (which clears effects like cow's milk and works anywhere milk does — the
Infuser, Space Cake, bhang, even a plain vanilla cake — so you can skip the cow entirely) and
**siemieniotka**, the Silesian hemp-seed soup eaten at Christmas Eve.

### Materials and building

Hemp is a fibre crop first, and the mod treats it that way.

- **Cloth chain:** stems → fibre → canvas → hemp wool → hemp carpet, reversible one step at a time.
  Canvas stands in for leather where vanilla uses leather; hemp wool stands in for wool where vanilla
  uses wool. Between them you get books, item frames, bundles and paintings without a cow or a sheep,
  a **hemp bed** — which, unlike any other bed, will burn — and a hemp **harness** for a happy ghast.
- **Hempcrete**, including a powder form that sets on contact with water like concrete does.
- **Hemp bricks** and a full **hemp plank set** — stairs, slabs, doors, trapdoors, fences, signs,
  hanging signs, shelves, boats, and a basket-weave **parquet** — which is fireproof, the way Crimson
  and Warped are.
- A hemp **armour set**: beanie, shirt, harem pants and flip-flops. It is not good armour.

### Odds and ends

Eight paintings, a cannabis-leaf banner pattern, two music discs with original tracks by **Nefuß**,
forty-two advancements, **recipe pages in both JEI and REI** (including the cauldron steps, which
are not recipes and which nothing else can show you), and translations in twenty-one locales (five
English variants and three French, with regional vocabulary rather than copy-paste — Quebec gets
*gougounes* and its own slang — plus Russian, translated by **MargoxaTheGamer**, German and Swiss German, translated by **Gülps'sch420**, Spanish for Spain, Chile,
Argentina, Mexico and Uruguay, translated by **Geanator**, and Portuguese for Brazil and Portugal, translated by
**Kim.fudendo**; the Russian is still catching up
with what 2.1 adds).

---

## Building from source

Requires **JDK 25**.

```bash
./gradlew build                        # both jars: fabric/build/libs/ and neoforge/build/libs/
./gradlew :fabric:runClient            # a dev client with the mod loaded, on Fabric
./gradlew :neoforge:runClient          # ... or on NeoForge
./gradlew :fabric:runDatagen           # regenerate models, recipes, loot tables, tags, advancements
./gradlew :neoforge:runData            # regenerate the few files only NeoForge reads
./gradlew :fabric:runGametest          # boot a headless server and run the game tests, on Fabric
./gradlew :neoforge:runGameTestServer  # ... and on NeoForge
```

The mod is a `common` project, plain Minecraft with no mod loader, and one project per loader that
builds that loader's jar from it: `fabric` and `neoforge` each hold their loader's entry points and
its side of the `platform` interfaces. Code that works the same on every loader belongs in `common`;
the build refuses an import from a loader there.

The game tests live in `common/src/gametest/`, plain Minecraft like the rest of `common`, and each
loader runs them from a source set of its own, so nothing in them reaches the mod jar and every test
holds both jars. They run real server code against the real registry, and each run exits non-zero
if any of them fails.

Most of the mod's data is generated rather than hand-written; if you change a recipe, a loot table,
a tag or an advancement, run `:fabric:runDatagen` and commit what it produces. Compost chances, fuel
times and the features added to biomes are data on NeoForge, written by `:neoforge:runData` from the
same calls Fabric takes in code; run it too when you change one of those.

## Contributing

Issues and pull requests are welcome. If you are reporting a bug, the Minecraft version, the loader
and its version (Fabric Loader or NeoForge) and anything else in your mods folder are the three things
that will help most.

## Credits

The two music discs are **[Nefuß](https://nefu1.bandcamp.com/)** — *Moonlight*
([Bandcamp](https://nefu1.bandcamp.com/track/moonlight) ·
[SoundCloud](https://soundcloud.com/user-427551104/moonlight)) and *Robadob*
([Bandcamp](https://nefu1.bandcamp.com/track/robadob-2) ·
[SoundCloud](https://soundcloud.com/user-427551104/robadob)) — both written for this mod.

The Russian translation is **MargoxaTheGamer**'s, translated by hand from English.

The German translation is **Gülps'sch420**'s — German and Swiss German, translated by hand from
English.

The Spanish translation is **Geanator**'s — Spanish for Spain, Chile, Argentina, Mexico and Uruguay,
translated by hand from English and adapted to each country.

The Portuguese translation is **Kim.fudendo**'s — Portuguese for Brazil and Portugal, translated from
English.

American English and French are Warlon Mhite's. The other regional locales (British, Canadian,
Australian and New Zealand English, Canadian and Swiss French, Austrian German, and Ecuadorian
and Venezuelan Spanish) were adapted with a Large Language Model from
those, from Gülps'sch420's German and from Geanator's Spanish, and no native speaker has read them yet.

Some of the textures were drawn by a commissioned pixel artist who asked not to be credited by name.
Everything else is Warlon Mhite's.

## Licences

The mod is not all under one licence:

- **Code and data** — [GNU Affero General Public License v3.0](LICENSE) (`AGPL-3.0-only`).
- **Art and music** — [CC BY-NC-SA 4.0](https://creativecommons.org/licenses/by-nc-sa/4.0/), the
  music by Nefuß and the rest by Warlon Mhite.
- **Not covered by either**: the people depicted in the paintings, a handful of textures derived
  from Minecraft's own, and the name "Hempdustry". None of those are the author's to license.

**Pack makers: the ordinary case is fine, including a pack that earns money.** If your pack lists
Hempdustry and the launcher fetches it from Modrinth, you have not copied anything and no licence
here asks anything of you. Running it on a server, monetised or not, is the same.

**And copying it is fine too — you are allowed to redistribute, embed, mirror, modify and fork this
mod.** The licences attach conditions rather than asking you to write in: credit, keep it
non-commercial, share adaptations alike, publish source for code changes. **Permission is only
needed for a commercial use.** The AGPL on the code does not restrict commercial use at all; it asks
for source, not a share.

[CREDITS.md](CREDITS.md) has the full table, and ships inside the jar.

## AI disclaimer

Large Language Models (LLM) chiefly Anthropic's **Claude Opus** and **Claude Sonnet**, used through
Claude Code, have been used in the making of this mod. Their role is assisting with more complex
features, helping for cross-mod compatibility, helping debug, documenting the code, update locale with local slangs (fr_ca or en_gb for example) generating placeholder textures, balancing mechanics,
and challenging and improving ideas.

---

**NOT AN OFFICIAL MINECRAFT PRODUCT. NOT APPROVED BY OR ASSOCIATED WITH MOJANG OR MICROSOFT.**
Minecraft is a trademark of Mojang Synergies AB.
