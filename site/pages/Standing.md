group: Villages
icon: minecraft:emerald
redirects: Discount, Reputation

**Standing** is how much a player has helped a [[village]]. A player has separate standing with every village, and it lowers the prices of that village's [[Trading|trades]].

## Bands

| Band | Standing | Discount |
| --- | ---: | ---: |
| Newcomer | 0 | 0% |
| Friend | 20 | 10% |
| Trusted | 60 | 20% |
| Hero | 150 | 30% |
| Champion | 400 | 40% |
| Legend | 1,000 | 50% |

The highest band whose standing the player has reached counts. A discount on items sold in stacks gives more items for the same price: 16 cobblestone for an emerald become 23 for a Hero and 32 for a Legend. If the discount is too small to add an item, or if the item doesn't stack, it costs fewer emeralds instead, but never less than 1. [[Trading#Prices|Trading]] has the full formula.

## Gaining standing

{{picture standing.webp|A Steward's screen, with where the player's standing came from.}}

| Source | Standing | Lasts |
| --- | --- | --- |
| [[Quest]]s | 1 for each emerald earned | Permanently |
| Winning a [[Village#Level-up raid|level-up raid]] | 10 times the new level | Permanently |
| Being within 64 blocks of the bell | 1 for every 10 minutes | Fades by 1 each day |
| Killing hostile mobs within 64 blocks of the bell | Up to the daily limit | Fades by 1 each day |

A player's standing is the sum of the three:

{{formula
standing = emeralds from quests + 10 × levels from raids + presence
presence = max(0, presence when the last point was gained − days since then)
}}

Presence comes from time and kills. Each kill gives 1 point. Time near the bell and kills there give no more than 5 points a day together. A day here is a real day, which starts at midnight UTC.

A Steward's screen shows a player's standing. Hovering over the village's name lists where it came from.
