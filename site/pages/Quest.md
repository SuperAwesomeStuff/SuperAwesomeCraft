group: Villages
icon: minecraft:map
redirects: Quests, Village quests

**Quests** are tasks that a [[village]] offers through its [[Steward]]. They pay [[mc:Emerald|emeralds]] and [[standing]], and a village needs them to [[Village#Levels|level up]].

A quest belongs to the village, not to a player. Any player can work on any quest without accepting it first.

{{picture steward-hand-in.webp|Handing in flint at a Steward.}}

## Quest board

A village offers up to 6 new quests at a time, of at least 4 types. There are never more than 2 of any type, including quests in progress. They are replaced every hour of real time, and a completed quest is replaced immediately.

Once a player has worked on a quest, it stays until it is complete. Up to 6 quests can be in progress at once. The last 8 kinds of quest that were completed aren't offered again right away.

From village level 3 there are always 1 or 2 quests for the Nether or the End. If the village's next level needs quests from one of those dimensions, at least one of them is from there.

### Rerolling

Any player can replace a quest for 2 emeralds with the button next to the quest's reward. It has to be clicked twice. Players keep what they were already paid, but the bonus is lost, and the quest doesn't count toward the next level.

## Rewards

Half of a quest's emeralds are paid as players contribute. The other half is a bonus when the quest is complete, divided by how much each player contributed. Each player's standing with the village rises by the number of emeralds they earn.

For a quest that pays *E* emeralds in total, a player who did *c* of the *a* that it asks for has earned:

{{formula
while contributing = ⌊⌊{E / 2}⌋ × {c / a}⌋
bonus = ⌊(E − ⌊{E / 2}⌋) × {c / a}⌋
}}

Emeralds of the bonus that are left over after rounding go to the player who contributed the most. Players who are offline receive their share when they return.

## Types

- **Gathering and crafting** quests ask for items, which are handed to a Steward like a trade. Items the player already had count. The quest to catch fish counts catches instead. Quests never ask for ores or for anything villagers sell.
- **Combat** quests count kills anywhere. Outpost quests name a [[pillager outpost]] and count kills within 48 blocks of it. The quest to hunt monsters at night counts kills on the Overworld's surface.
- **Exploration** quests ask a player to visit a kind of place, and any place of that kind counts. They are offered if there is one within 1,500 blocks of the bell, or 400 blocks in the Nether. The tooltip gives the distance and direction, and the Steward has a free [[map]] to places in the Overworld. [[Stronghold]]s and places in the End are offered without a direction or a map.
- **Animal** quests count breeding, taming and riding as the player does them.

Kills, breeding and visits count for any village the player has been to in the last 7 days. Each one counts once, for the nearest village that wants it.

## List of quests

A quest is offered from its own level up. For each village level above that, it asks for 50% more of its original amount and pays 50% more:

{{formula
amount = original amount × (1 + 0.5 × (village level − quest level)), rounded
emeralds = original emeralds × {amount / original amount}, rounded, at least 1
}}

Quests for a single thing, such as a visit, don't change. In the tables, "16 for 6" means that the quest asks for 16 and pays 6 emeralds in total. Quests marked (Nether) count toward the Nether quests that [[Village#Levels|level 4]] needs. Quests marked (End) count toward the End quests that level 5 needs, and include preparations for the End.

{{quests}}
