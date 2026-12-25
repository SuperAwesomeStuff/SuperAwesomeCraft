# Research: Judging and Improving Generated Designs

**Status:** background for improving generated structures over many rounds. Gathered December 2026. *(abstract)* means only the summary was read. *(inference)* is our conclusion, not a source's.

## How people judge generated buildings

**The Minecraft settlement contest (GDMC)** scores four things from 0 to 10: adaptation to the land, functionality, evocative story and aesthetics. 5 means a beginner could have built it. The organisers avoid computed scores because entrants would build to the metric ([first-year report][gd1]).

- **Judges only partly agree.** The average correlation between two judges was 0.51, yet 7 of 8 picked the same winner.
- **Looks leak into other scores.** Aesthetics tracked the overall score, and one author suspected it swayed functionality ([entrants and judges][gd2]).
- **One run per map hides variety** ([first-year report][gd1]).
- **Variety isn't always good.** Some features should differ per building, some should be as good as possible, and some should be chosen once and kept ([study of judges' comments][gd3]).
- **Expectations move.** Matching blocks to the biome was innovative in year one and boring by year four.

**To check a generator,** make many outputs, measure a few features and plot them ([expressive range][era], *from a search summary*).

## AI models as judges

No study was found that tests AI judges on Minecraft buildings or generated game levels. These are the nearest:

| Study | Result |
|---|---|
| [Robot videos][robot], 3,879 pairs | A cheap model agreed with people on 77.5% of decided votes. The best agreed on 86.8% of a smaller set, and people re-voting on 93% |
| Same study, close calls | Agreement fell to 57% when people scored the two nearly equal, against 94% for clear gaps |
| Same study, order | Swapping the order changed 16 to 39% of verdicts |
| [3D models][mesh], 24 views each | 26% of verdicts flipped on a swap. Agreement with people wasn't measured |
| [Network diagrams][graph], pick 1 of 8 | Two people agreed 38% of the time. General AI models managed 12 to 28% with the same setup; random picking gets 11.5% |

**What helped:**

- **Score each one, then compare the scores.** This beat asking "which is better?" by 12.5 points, averaged over both orders ([robot videos][robot]).
- **Show both orders** and keep only verdicts that survive ([3D models][mesh]).
- **Give more views, within limits.** Going from 2 to 24 frames raised agreement from 70% to 82% ([robot videos][robot]). One smaller model given too many images answered by position alone ([3D judging][judge3d], *from a search summary*).

**What goes wrong:**

- **Chasing the score.** Pushing hard on an imperfect judge first helps, then hurts what you wanted ([overoptimisation][gao], *abstract*). In an AI-judged writing search, scores stopped matching people's views near the top of the scale ([QDAIF][qdaif]).
- **Clean but wrong.** Without a reference, one 3D judge rewarded tidy results that didn't match the request. Improving against it only matched the starting model, on 8 objects ([3D judging][judge3d], *abstract*).
- **Judging variety.** One team dropped an image model for sorting pictures into kinds, as "not sufficiently nuanced or consistent" ([WANDER][wander]). Measure kinds in code instead.

**Repeating a judge** that's right 77% of the time gives 87% for best of three and 92% for best of five, by calculation. That holds only if its mistakes are independent. A shared taste or blind spot doesn't average out.

## Keeping variety

Hillclimbing keeps whatever scores best, so it stops at the nearest peak and forgets the rest.

| Method | How it works | Evidence |
|---|---|---|
| [MAP-Elites][me] | A grid of kinds you choose. Each cell keeps its best, and a new design competes only in its own cell | Good designs often descend from other cells. Usually thousands of tests; the smallest example used 64 cells and a few hundred |
| Novelty search | Rewards being different and ignores quality | Escapes traps, but gave the worst quality alone in the creature test below |
| [Novelty with local competition][nslc] | Rewards being different and beating your 15 nearest neighbours | Kept more kinds than global competition, but its best was weaker. 1,000 creatures for 500 generations |
| Islands | Separate groups that rarely mix. [FunBO][funbo], based on FunSearch, reseeds the worst half every 4 hours | Mixing helps, but too much [lowers variety][ce] (*from a search summary*) |
| [QDAIF][qdaif] | MAP-Elites with an AI writing and judging | 20 to 25 cells and 200 to 2,000 rounds. AI and people agreed on 73% of labels |
| [Surrogate models][sail] | A cheap prediction chooses what to test | Orders of magnitude fewer tests, on a smooth 2D wing shape (*abstract*) |

At a minute a test, the published sizes don't fit. Few cells, big changes and few rounds do.

## A procedure for about 50 designs

All *(inference)*, sized for one minute per build and one AI look per comparison.

1. **Write the brief and the hard checks.** Code tests reachability, headroom, floating blocks, light, size and dead ends. A failure is never shown to the judge.
2. **Pick two measures of kind, both computed.** For example plan type (spine, ring, courtyard, stacked) by low or tall: 8 cells. Neither should be a stand-in for quality.
3. **Start with 8 designs made separately,** one per cell, from different ideas rather than different settings.
4. **Build each on 3 seeds** with the same cameras, time and light: outside, a plan cut, the main room, a typical room and a corridor. Judge the weakest seed too.
5. **Each round, make 4 new designs.** Pick parents at random from filled cells. Make one a big change of structure, one a mix of two cells and two small fixes. Run about 10 rounds: 48 designs, or roughly 2.5 hours of building at 3 seeds each.
6. **Compare a new design only with the holder of its cell.** Use a judge that didn't make it and isn't told which is new. Score 4 or 5 concrete questions from 0 to 100, in both orders. Replace the holder only if it wins both. A tie keeps the holder.
7. **Every 3 rounds, check the judge.** Compare current holders with those from 3 rounds ago using a fresh judge, and show a person one sheet of all cells. Include a few pairs the person has already ranked. If the judge gets fewer than about 8 in 10 clear pairs right, stop and fix the questions.
8. **Stop** a cell after 4 failed challenges, and the search after 2 rounds with no replacement, when the budget ends, or when the person can't tell new from old.
9. **A person picks** from the best 3 or 4, after walking through them in game.

With fewer than about 20 designs, skip the grid. Make 6 to 8 different ones, let a person pick 2, and polish those.

## When hillclimbing won't work

*(inference)*

- **The plan is wrong.** Small changes to colours and trim can't fix massing or layout. Start again.
- **Steps are smaller than the judge can see.** Near-equal pairs are close to a coin toss, so the design just drifts.
- **Pictures don't show it.** Fights, getting lost, pacing and surprise need play.
- **The brief is wrong.** The search gets better at the wrong thing.
- **The maker and judge are the same model.** Shared taste looks like progress.
- **One seed is tuned.** The generator gets worse everywhere else.

It works best on visible faults with a clear fix, such as flat walls or dark rooms.

[gd1]: https://ar5iv.labs.arxiv.org/html/2103.14950
[gd2]: https://ar5iv.labs.arxiv.org/html/2108.02955
[gd3]: https://uhra.herts.ac.uk/id/eprint/10728/1/Minecraft_Judge_Comments_1_.pdf
[era]: https://arxiv.org/pdf/2504.05334
[robot]: https://arxiv.org/pdf/2612.02846
[mesh]: https://arxiv.org/html/2606.18451
[judge3d]: https://arxiv.org/abs/2606.20364
[graph]: https://arxiv.org/html/2604.03417v1
[gao]: https://arxiv.org/abs/2210.10760
[qdaif]: https://arxiv.org/html/2310.13032v4
[wander]: https://ar5iv.labs.arxiv.org/html/2511.00686
[me]: https://ar5iv.labs.arxiv.org/html/1504.04909
[nslc]: https://groups.csail.mit.edu/EVO-DesignOpt/gecco2011Proceedings/proceedings/p211.pdf
[funbo]: https://arxiv.org/pdf/2406.04824
[ce]: https://arxiv.org/html/2510.14150v3
[sail]: https://arxiv.org/abs/1702.03713
