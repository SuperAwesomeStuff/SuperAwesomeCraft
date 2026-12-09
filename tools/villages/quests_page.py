"""Builds the Village quest tables from QuestTemplates.java, so the docs never drift from the code.

    python -I tools/villages/quests_page.py docs   # writes docs/season-1/villages/quests.md
    python -I tools/villages/quests_page.py wiki   # writes wiki/Village-Quests.md

The numbers it reads (growth per level, reroll fee, board size, Prosperity requirements) are the defaults in
VillageConfig.java; servers can change them in config/superawesomecraft/villages.json.
"""
import io
import math
import os
import re
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
JAVA = os.path.join(ROOT, 'mod', 'src', 'main', 'java', 'com', 'superawesomestuff', 'craft', 'village')
TEMPLATES = os.path.join(JAVA, 'quest', 'QuestTemplates.java')
CONFIG = os.path.join(JAVA, 'VillageConfig.java')

STAGES = {
    1: ('Passing through', 'things you could do in your first hours, or while exploring, with what\'s around a village'),
    2: ('Settling in', 'some mining, a small base and a farm, a trip to a nearby structure'),
    3: ('The Nether', 'getting ready for the Nether and starting to explore it'),
    4: ('Getting ready for the End', 'Blaze Rods, Ender Pearls and finding a stronghold'),
    5: ('After the dragon', 'the End\'s outer islands'),
}
CATEGORIES = {'GATHERING': 'Gathering', 'CRAFTING': 'Crafting', 'COMBAT': 'Combat', 'EXPLORATION': 'Exploration', 'ANIMALS': 'Animals'}
PLACES = {'VILLAGE': 'near the Village', 'OUTPOST': 'near a named outpost', 'ANYWHERE': '',
          'VILLAGE_AT_NIGHT': 'near the Village at night', 'SURFACE_AT_NIGHT': 'on the surface at night'}


def read(path):
    return io.open(path, encoding='utf-8').read()


def java_round(x):
    return int(math.floor(x + 0.5))


def constant(text, name):
    return re.search(r'\b%s\s*=\s*([\d.]+);' % name, text).group(1)


def parse():
    body = read(TEMPLATES)
    body = body[body.index('static {'):body.index('private QuestTemplates()')]
    quests = []
    for match in re.finditer(r'(hand|kill|breed|structure|biome|stat|tame|cure)\(([^;]*)\);', body):
        kind = match.group(1)
        parts = [p.strip() for p in re.findall(r'"[^"]*"|[^,]+', match.group(2))]
        unq = lambda p: None if p == 'null' else p.strip('"')
        q = {'id': unq(parts[0]), 'kind': kind}
        if kind == 'hand':
            q.update(category=parts[1].split('.')[-1], amount=int(parts[3]), emeralds=int(parts[4]), level=int(parts[5]),
                     dimension=unq(parts[6]), place='ANYWHERE', title=unq(parts[7]))
        elif kind == 'kill':
            q.update(category='COMBAT', amount=int(parts[2]), emeralds=int(parts[3]), level=int(parts[4]), dimension=unq(parts[5]),
                     place=parts[6].split('.')[-1], title=unq(parts[7]))
        elif kind == 'stat':
            q.update(category=parts[1].split('.')[-1], amount=int(parts[3]), emeralds=int(parts[4]), level=int(parts[5]),
                     dimension=unq(parts[6]), place='ANYWHERE', title=unq(parts[7]))
        elif kind in ('tame', 'cure'):
            q.update(category='ANIMALS' if kind == 'tame' else 'COMBAT', amount=1, emeralds=int(parts[1]), level=int(parts[2]),
                     dimension=None, place='ANYWHERE', title=unq(parts[3]))
        elif kind == 'breed':
            q.update(category='ANIMALS', amount=int(parts[2]), emeralds=int(parts[3]), level=int(parts[4]), dimension=None,
                     place='ANYWHERE', title=unq(parts[5]))
        else:
            q.update(category='EXPLORATION', amount=1, emeralds=int(parts[2]), level=int(parts[3]), dimension=unq(parts[4]),
                     place='ANYWHERE', title=unq(parts[5]))
        quests.append(q)
    return quests


GROWTH = float(constant(read(CONFIG), 'growthPerLevel'))


def amount_at(q, village_level):
    if q['amount'] <= 1:
        return q['amount']
    return java_round(q['amount'] * (1 + GROWTH * max(0, village_level - q['level'])))


def emeralds_for(q, asked):
    if q['amount'] <= 1:
        return q['emeralds']
    return max(1, java_round(q['emeralds'] * asked / q['amount']))


def title(q, amount):
    text = q['title'].replace('%1$s', str(amount)).replace('%2$s', 'X, Z')
    return text


def requirements():
    text = read(CONFIG)
    rows = re.findall(r'new Level\((\d+), (\d+), (\d+), (\d+), (null|"\w+"), (\d+), (\d+)\)', text)
    return [(int(l), int(v), int(qs), int(d), None if dim == 'null' else dim.strip('"'), int(omen), int(w))
            for l, v, qs, d, dim, omen, w in rows]


def main():
    target = sys.argv[1] if len(sys.argv) > 1 else 'docs'
    plain = target == 'wiki'
    quests = parse()
    config = read(CONFIG)
    offers, in_progress, fee = constant(config, 'offers'), constant(config, 'maxInProgress'), constant(config, 'rerollFee')
    growth_pct = int(GROWTH * 100)
    reqs = requirements()
    out = []
    if plain:
        out.append('# Village Quests\n')
        out.append('**Status:** In the build. The numbers will change once we\'ve playtested.\n')
        out.append('Every quest a Village can offer, when it starts appearing, how much it asks for and what it pays. This page is made from the mod\'s code, so it\'s always up to date. How quests work in general is on [Villages and Raids](Villages-and-Raids).\n')
        out.append('## How quests work\n')
        out.append('- **The board** shows %s fresh quests, swapped for new ones every real hour. When a quest is finished, a new one appears straight away. The board never shows more than 2 quests of one kind (gathering, crafting, fighting, exploring, animals), and from level 3 it always has 1 or 2 Nether or End quests, never more.' % offers)
        out.append('- **Anyone can work on any quest.** Up to %s quests can be in progress at once.' % in_progress)
        out.append('- **Pay:** half of a quest\'s Emeralds are paid as you contribute (handing items in, kills, breeding). The other half is a bonus when the quest is finished, split by how much each person did. Your standing with the Village goes up by the same number.')
        out.append('- **Reroll:** don\'t like a quest? Anyone can swap any quest on the board for a new one for **%s Emeralds**. If people already worked on it, they keep what they were paid, but the finished-quest bonus is lost. A rerolled quest doesn\'t count toward the next level.' % fee)
        out.append('- **Visits** count once per person. The first player to stand in the place finishes the quest. The board only offers a visit if there\'s such a place within about 1,500 blocks of the bell (400 in the Nether), and the quest says roughly where ("About 700 blocks north-east of the bell"). For places in the Overworld, the Steward gives you a free map to it (an Abandoned Camp Map for the camp quest).')
        out.append('- **Kills** of zombies, skeletons and spiders count anywhere. **Hunt monsters at night** counts monsters anywhere on the surface at night. Outpost quests name an outpost, and kills within 48 blocks of it count.')
        out.append('- **Riding and fishing quests** count blocks ridden and fish caught. **Recently finished quests wait their turn:** the last 8 kinds finished aren\'t offered again straight away.')
        out.append('- **Server owners can change every number on this page** in `config/superawesomecraft/villages.json` (see [Playing the Test Build](Playing-the-Test-Build)). This page shows the defaults.\n')
        out.append('## Bigger villages ask for more\n')
        out.append('A quest starts appearing at its own level and keeps appearing at every level after. For each level the village is above the quest\'s own, the quest asks for **%d%% more** and pays %d%% more, so the Emeralds you get per item stay the same. Visits are always one visit for the same pay. The tables below show the amount and pay at each village level.\n' % (growth_pct, growth_pct))
        out.append('## What levelling up needs\n')
        out.append('| To reach level | Villagers with a bed and a job | Quests finished | Of which | Raid |')
        out.append('| ---: | ---: | ---: | --- | --- |')
        for l, v, qs, d, dim, omen, w in reqs:
            which = ('%d %s quests (marked below)' % (d, {'nether': 'Nether', 'end': 'End'}[dim])) if dim else ''
            waves = (', at most %d waves' % w) if w else ''
            out.append('| %d | %d | %d | %s | Raid Omen %s%s |' % (l, v, qs, which, 'I II III IV V'.split()[omen - 1], waves))
        out.append('')
    else:
        out.append('# Season 1 Village quests\n')
        out.append('**Status: Decided** as the first pass to tune in the playtest. Generated from `QuestTemplates.java` by `tools/villages/quests_page.py`; don\'t edit by hand. Rules: [Season 1 Villages](README.md#quests).\n')
        out.append('- The board: %s fresh offers every real hour, covering at least 4 categories, at most 2 of one category, and from level 3 at least 1 and at most 2 Nether or End quests (the next level\'s dimension first); a fresh quest whenever one finishes. At most %s in progress. Any quest can be rerolled for %s Emeralds.' % (offers, in_progress, fee))
        out.append('- Pay: half the Emeralds as people contribute, half as the completion bonus split by contribution. Standing equals Emeralds earned.')
        out.append('- **Growth:** amount = base x (1 + %s x (Village level - quest level)), rounded; pay grows in proportion, so Emeralds per unit stay the same. Visits stay at 1.' % GROWTH)
        out.append('- Marked quests count toward the next level\'s dimension requirement (Nether quests for level 4, End quests for level 5).')
        out.append('- Visits are only offered for a place of that kind within 1,500 blocks of the bell (400 Nether blocks from the bell\'s spot), with a direction in the tooltip and, in the Overworld, a free map from the Steward. The last 8 finished kinds wait their turn. Stat quests count blocks ridden or fish caught.')
        out.append('- The tests check: every level 1 category is covered, no quest asks for ores or for anything a Villager sells.')
        out.append('- These are the defaults. Servers can change every number (and turn quests off) in `config/superawesomecraft/villages.json`, read by `VillageConfig.java`.\n')
    for level in range(1, 6):
        name, blurb = STAGES[level]
        out.append('## Level %d: %s\n' % (level, name))
        out.append('**For:** ' + blurb + '.\n')
        cols = ['Quest', 'Type']
        cols += ['At village level %d' % v if plain else 'At level %d' % v for v in range(level, 6)]
        out.append('| ' + ' | '.join(cols) + ' |')
        out.append('| --- | --- |' + ' ---: |' * (6 - level))
        for q in quests:
            if q['level'] != level:
                continue
            label = title(q, q['amount'])
            label = re.sub(r'^(Bring|Make|Bake|Cook|Brew|Kill|Breed) \d+ ', r'\1 ', label)
            if q['dimension']:
                label += ' (counts toward level %d)' % (level + 1) if plain else ' (%s)' % q['dimension']
            kind = CATEGORIES[q['category']]
            place = PLACES[q['place']]
            if place:
                kind += ', ' + place
            cells = []
            for v in range(level, 6):
                asked = amount_at(q, v)
                pay = emeralds_for(q, asked)
                cells.append(('%d Emerald%s' % (pay, '' if pay == 1 else 's')) if q['amount'] <= 1 else '%d for %d' % (asked, pay))
            out.append('| %s | %s | %s |' % (label, kind, ' | '.join(cells)))
        out.append('')
        if level == 1:
            out.append('"16 for 3" means it asks for 16 and pays 3 Emeralds in total.\n' if plain else '"16 for 3": asks for 16, pays 3 Emeralds in total.\n')
    path = os.path.join(ROOT, 'wiki', 'Village-Quests.md') if plain else os.path.join(ROOT, 'docs', 'season-1', 'villages', 'quests.md')
    io.open(path, 'w', encoding='utf-8', newline='\n').write('\n'.join(out))
    print(path)


if __name__ == '__main__':
    main()
