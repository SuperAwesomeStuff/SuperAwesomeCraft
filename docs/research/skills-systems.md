# Research: Skill and Levelling Systems

**Status:** background. A skills system is not planned. This note goes with [tool levelling](tool-levelling.md), which is parked. Gathered November 2026 from plugin wikis, default config files, game wikis and server forums.

## Why skills plugins go wrong

- **Rich get richer.** Double drops make the next gear tier cheaper, which makes the next level faster. On [MassiveCraft](https://forums.massivecraft.com/threads/removing-mcmmo.40319) players argued that newcomers couldn't join a fight without "1k axes, 1k acro and 600 unarmed". They proposed boosting new players instead of nerfing veterans.
- **Non-combat skills leak into combat.** AuraSkills' Mining makes you take less damage. mcMMO's Acrobatics reduces damage. Miners gain Power, and fighters grind gathering.
- **Level gaps beat player skill in PvP.** Servers add [level-based protection](https://pika-network.net/threads/level-based-pvp-protection-system.579795), which players then abuse at level 0 in the best gear.
- **XP for repetition becomes a farm.** Examples are AFK fishing, cobble generators, mob grinders and autoclickers. Every fix patches a design that rewards repetition. Both major plugins ship their strongest anti-AFK tools disabled, because of false positives.
- **Long curves are time sinks.** With 100 to 1000 levels, most of the time goes into the tail. See "slower is not harder" in [The Bottom Dweller](bottom-dweller-and-matcha-flavoured.md).
- **Small numbers are invisible.** Nobody notices "+5% double drop chance". Players remember the actives that change how they play, such as Tree Feller and auto-replanting. Those are Convenience.
- **Capped lines die.** [Hypixel SkyBlock](https://hypixel.net/threads/my-issue-with-skyblocks-progression-lines.5887815/latest) players describe lines that "completely lose a purpose" at the end. Uncapped systems only avoid that by becoming endless grinds.

## Patterns that avoid this

- **Short ladders with hard caps**, about ten ranks. The cap limits the gap between the leader and a newcomer.
- **Each rank unlocks something:** a recipe, a tool mode or a service. It adds no damage, protection, health or yield.
- **XP for firsts and finished projects.** Repetition pays little, so AFK farming is pointless without detecting it.
- **A daily allowance at full rate**, then a small floor. mcMMO keeps a 5% minimum so it never feels like a wall.
- **Rested XP as a bonus.** Time offline builds a pool that doubles XP.
- **Faster XP toward a level someone else has reached.**
- **Status past the cap:** titles, trophies and cosmetics.
- **Rewards for breadth**, for doing many things once.
- **Cheap respec, or no exclusive choices.**

Two problems were never solved here. "Built something large" is hard to score without dictating how people build. And if basic comfort sits behind ranks, the ranks become the new grind.

## Minecraft systems

**[AuraSkills](https://wiki.aurelium.dev/auraskills)** (Paper plugin):

- 11 skills, each capped at level 100. A level costs `100 * (level - 2)^2 + 100`.
- Each skill raises stats such as Strength, Health and Toughness, which is where the combat leak comes from.
- Five passives per skill, mostly percentage chances. Lucky Miner starts at 5% and nears 100% double ore by level 100.
- One active per skill from level 6, on mana and a cooldown: Treecapitator, Speed Mine, Terraform, Replenish.
- Placed blocks give no XP (`check_block_replace`).

**[mcMMO](https://github.com/mcMMO-Dev/mcMMO):**

- 14 skills on a 1 to 1000 scale by default, with no caps.
- Its `ExploitFix` list exists because players found each exploit first: over-fishing, generators, bone-mealed plants, piston tricks, Enderman farms. Fishing detection was [tightened and loosened](https://speedgot.ajg0702.us/resources/64348/updates) over several rounds.
- Diminished returns exist but ship disabled.

**[Pufferfish's Skills](https://modrinth.com/mod/skills)** (Fabric and Forge, client and server) is a framework with no fixed skills, and the closest to these patterns:

- Categories give points to spend in a connected skill tree.
- XP can come from advancement criteria, so from milestones instead of repetition.
- `level_limit` caps each category.
- Each XP source has its own [limit](https://puffish.net/skillsmod/docs/creators/configuration/experience-sources/anti-farming/per-chunk), such as 15 kills per chunk per 300 seconds.

## Other games

- **RuneScape.** [Skills](https://runescape.wiki/w/Skills) cap at 99, on an exponential curve where [level 92](https://oldschool.runescape.wiki/w/Experience) is almost exactly half of level 99's XP. It works because levels unlock access: ores, recipes, shortcuts, quests. The [Collection Log](https://oldschool.runescape.wiki/w/Collection_log) (1,925 unique drops, with rank rewards) became a main goal system through collecting alone.
- **[Stardew Valley](https://stardewvalleywiki.com/Skills).** Five skills capped at level 10. Most levels unlock a crafting recipe. Levels 5 and 10 offer a [profession](https://stardewvalleywiki.com/Professions) that can be swapped for gold.
- **[Valheim](https://www.gosunoob.com/valheim/death-penalty/).** Death drains 5% of each skill. The drain is widely disliked, and servers commonly turn it down.
- **[Origins](https://origins.readthedocs.io/en/latest/).** You pick powers and drawbacks at the start, with no grind. Locked choices can feel bad on a small server.
- **[Guild Wars 2 Masteries](https://wiki.guildwars2.com/wiki/Mastery).** Account-wide unlocks such as gliding and mounts, with no stats. Criticized when story content requires them.
- **[World of Warcraft rested XP](https://warcraft.wiki.gg/wiki/Rested).** Blizzard first tested it as a penalty for long sessions, and players hated it. The same numbers framed as a bonus felt generous.
