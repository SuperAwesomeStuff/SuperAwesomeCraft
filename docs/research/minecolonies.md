# Research: MineColonies

**Status:** background for [Season 1 Villages](../season-1/villages/README.md), which are built. Checked November 2026 against the 1.21.1 wiki pages.

*Unverified* marks anything the sources below couldn't confirm.

## Why players get frustrated

From The Bottom Dweller's [review of Life in the Village 4](https://www.youtube.com/watch?v=FcuXRKyBplY) (November 2025, read from auto-generated subtitles). The pack is on Forge 1.20.1 and centres on MineColonies. He likes the genre, calls the mod "an amazing concept with some of the most infuriating execution I've ever seen", and stopped partway through.

- **Villagers stand idle until their own building is finished.** He suggests letting unemployed citizens work at a reduced rate, for example building at a quarter of the speed.
- **Everything waits on one Builder.** "Buildings took literal Minecraft days to complete from one Minecraft builder."
- **Basic behaviour is locked behind research.** Citizens don't work in rain until "Rainman" is researched, which is where he quit. The [wiki](https://minecolonies.com/wiki/systems/research/) confirms it.
- **The Builder's storage is too small.** The hut holds less than a small chest while builds need "90 different resources" in hundreds.
- **Materials are matched by exact item.** Slabs from the Architect's Cutter aren't accepted as vanilla Oak Slabs.
- **Unguarded citizens get attacked,** so he switched to Peaceful.
- **Lag and stuck citizens.** The build menu lagged badly on a high-end PC, and most stuck citizens needed a reload.

## The trade it makes for readable progress

- **Player-built buildings don't count.** The wiki's FAQ: "Can I just build my own buildings and get the colonists to move in? No." It calls the mod "more like an RTS than classic Minecraft building" ([Schematics](https://minecolonies.com/wiki/tutorials/schematics/)).
- **Progress is easy to read because buildings are standard.** Most huts have 5 levels, and each level is a new schematic. Level sets capacity, for example one citizen per Residence level.
- **Custom huts are heavy work.** They need a scan for every level and an admin to install them in the server's `blueprints` folder.
- **A Builder can't build above their own hut's level** ([Builder](https://minecolonies.com/wiki/buildings/builder/)).

## The request loop

- **Citizens ask for what they lack** ([Requests](https://minecolonies.com/wiki/systems/request/)). If the Warehouse has the item, a Courier brings it. If not, the colony looks for a citizen who can craft it, and that crafter requests the ingredients in turn.
- **What the colony can't make, the player must fetch.** In the wiki's words, "the citizen will wait for you, the mayor, to fulfill the request manually." Early on that is most things, so the loop is a list of chores.
- **A mature colony replaces normal play.** It supplies most materials, and the player orders them from a Postbox. This is a judgement from the documented systems and the video.

## Population, food and happiness

- **Beds cap the population.** Above 25 citizens the cap also needs research, which raises it to 50, 100, 150 and then 500. The server default maximum is 250 ([configuration](https://minecolonies.com/wiki/setup/configuration/minecolonies/)).
- **Visitors can be recruited** at the Tavern by giving them the items they ask for ([Tavern](https://minecolonies.com/wiki/buildings/tavern/)).
- **Better houses raise demands.** Citizens refuse food below the tier of their Residence, and stop working at zero saturation ([Food](https://minecolonies.com/wiki/needs/food/)).
- **Happiness needs security.** It wants at least two Guards for every three citizens and Guard Towers near homes. Citizens mourn a death for three days ([Happiness](https://minecolonies.com/wiki/needs/happiness/)).

## Guards and raids

- **Guards live in towers.** A Guard Tower patrols 80 to 200 blocks depending on level ([Guard Tower](https://minecolonies.com/wiki/buildings/guardtower/)). Knights and Archers train in their own buildings.
- **Raids come about every 14 nights** on average, at least 10 apart, at nightfall outside the colony ([Raids](https://minecolonies.com/wiki/systems/raid/)).
  - The raider type depends on the biome.
  - Citizens stop working and run home.
  - By default raiders break doors and blocks, place ladders and bridge gaps. The server can turn this off.
  - To stop turrets, "any attack that hits a raider too hard will be reflected back".
  - Difficulty rises with colony growth and raiders killed. The formula "is not publicly known".
  - A raid with no deaths gives a happiness boost.

## Ownership

- **Colonies belong to one player.** By default only the owner can build or interact inside the claim. Others need ranks ([Protection](https://minecolonies.com/wiki/systems/protection/)).
- **The Town Hall can't be moved.** The claim starts at 4 chunks in each direction and grows with buildings, up to 20 (`maxColonySize`). Colonies must be 8 chunks apart (`minColonyDistance`).

## Using the code

- **Officially Forge and NeoForge only,** up to 1.21.1. There's no official 26.x branch. The licence is GPL-3.0 ([repository](https://github.com/ldtteam/minecolonies)).
- **An unofficial Fabric port exists for 26.2 and 26.3,** GPL-3.0, with known gaps ([listing](https://moddex.gg/mod/minecolonies-unofficial-fabric)). The latest file is `minecolonies-26.3-0.0.85.jar` from September 2026. Its CurseForge page returned 404. *Unverified:* how stable it is.
