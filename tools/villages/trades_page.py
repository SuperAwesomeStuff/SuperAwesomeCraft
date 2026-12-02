"""Builds the Village trades tables from Catalogue.java, so the docs never drift from the code.

    python -I tools/villages/trades_page.py docs   # writes docs/season-1/villages/trades.md
    python -I tools/villages/trades_page.py wiki   # writes wiki/Village-Trades.md
"""
import io
import os
import re
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
SOURCE = os.path.join(ROOT, 'mod', 'src', 'main', 'java', 'com', 'superawesomestuff', 'craft', 'village', 'trade', 'Catalogue.java')

PROFESSIONS = {
    'VillagerProfession.MASON': 'Mason', 'VillagerProfession.CARTOGRAPHER': 'Cartographer', 'VillagerProfession.FLETCHER': 'Fletcher',
    'VillagerProfession.SHEPHERD': 'Shepherd', 'VillagerProfession.LEATHERWORKER': 'Leatherworker', 'VillagerProfession.ARMORER': 'Armorer',
    'VillagerProfession.TOOLSMITH': 'Toolsmith', 'VillagerProfession.WEAPONSMITH': 'Weaponsmith', 'VillagerProfession.CLERIC': 'Cleric',
    'Engineers.KEY': 'Engineer', 'VillagerProfession.FARMER': 'Farmer', 'VillagerProfession.BUTCHER': 'Butcher',
    'VillagerProfession.FISHERMAN': 'Fisherman', 'VillagerProfession.LIBRARIAN': 'Librarian',
}
JOB_BLOCKS = {'Engineer': 'Crafter'}
MAPS = {
    'explorer_jungle_map': 'Jungle explorer map', 'explorer_swamp_map': 'Swamp explorer map', 'ocean_monument_map': 'Ocean explorer map',
    'buried_trial_chambers_map': 'Trial explorer map', 'woodland_mansion_map': 'Woodland explorer map',
}
TYPES = {'desert': 'desert', 'savanna': 'savanna', 'snow': 'snowy', 'taiga': 'taiga', 'jungle': 'jungle', 'swamp': 'swamp', 'plains': 'plains'}


def nice(item_id):
    name = item_id.split(':')[-1].replace('_', ' ')
    return name[0].upper() + name[1:]


def parse():
    text = io.open(SOURCE, encoding='utf-8').read()
    body = text[text.index('static {'):text.index('private Catalogue()')]
    # Expand the colour loops: COLOURS lists colours by the level their dye unlocks.
    colours_src = text[text.index('COLOURS = List.of('):]
    colours_src = colours_src[:colours_src.index(';')]
    tiers = [re.findall(r'"([a-z_]+)"', group) for group in re.findall(r'List\.of\(([^()]*)\)', colours_src)]

    def expand_colours(match):
        out = []
        for tier, names in enumerate(tiers):
            for colour in names:
                for call in re.finditer(r'sell\(([^;]*?), colour \+ "(\w+)", (\d+), (\d+)\);', match.group(1)):
                    level_expr = call.group(1).replace('tier', str(tier))
                    level = eval(level_expr.replace('Math.max', 'max'))
                    out.append('sell(%d, "%s%s", %s, %s);' % (level, colour, call.group(2), call.group(3), call.group(4)))
        return ' '.join(out)
    body = re.sub(r'for \(int tier = 0; tier < COLOURS\.size\(\); tier\+\+\) \{\s*for \(String colour : COLOURS\.get\(tier\)\) \{(.*?)\}\s*\}', expand_colours, body, flags=re.S)

    # Expand simple loops over a list of names, such as armour trims and coral blocks.
    def expand_list(match):
        names = re.findall(r'"([a-z_]+)"', match.group(2))
        var, call = match.group(1), match.group(3)
        return ' '.join(re.sub(r'\b%s \+ "' % var, '"' + n, call) for n in names)
    body = re.sub(r'for \(String (\w+) : List\.of\(([^)]*)\)\) \{\s*(sell\([^;]*\);)\s*\}', expand_list, body)
    catalogue = []
    current = None
    for match in re.finditer(r'profession\(([\w.]+)\)|(sell|buy|book|vanilla)\(([^;]*)\);', body):
        if match.group(1):
            current = (PROFESSIONS[match.group(1)], [])
            catalogue.append(current)
            continue
        kind, args = match.group(2), match.group(3)
        parts = [a.strip() for a in re.findall(r'"[^"]*"|[^,]+', args)]
        level = int(parts[0])
        if kind == 'sell':
            item, count, emeralds = parts[1].strip('"'), int(parts[2]), int(parts[3])
            bonus = [TYPES[p.strip('"')] for p in parts[4:]]
            current[1].append((level, 'sell', nice(item), count, emeralds, bonus))
        elif kind == 'buy':
            item, count, emeralds, demand = parts[1].strip('"'), int(parts[2]), int(parts[3]), int(parts[4])
            current[1].append((level, 'buy', nice(item), count, emeralds, demand))
        elif kind == 'book':
            enchantment, emeralds = parts[1].strip('"'), int(parts[2])
            current[1].append((level, 'sell', nice(enchantment) + ' I book', 1, emeralds, []))
        else:
            trade = parts[1].strip('"')
            label = next((v for k, v in MAPS.items() if trade.endswith(k)), nice(trade))
            current[1].append((level, 'map', label, 1, 0, []))
    return catalogue


def table(entries, plain):
    rows = []
    for level in range(1, 6):
        for entry in entries:
            if entry[0] != level:
                continue
            _, kind, name, count, emeralds, extra = entry
            if kind == 'sell':
                price = ('%d for %d Emerald%s' % (count, emeralds, '' if emeralds == 1 else 's')) if count > 1 else '%d Emerald%s' % (emeralds, '' if emeralds == 1 else 's')
                note = ('more per Emerald in %s villages' if plain else 'half again as many in %s Villages') % ', '.join(extra) if extra else ''
                rows.append('| %d | %s | %s | %s |' % (level, name, price, note))
            elif kind == 'buy':
                note = ('buys %d a day at this price' if plain else 'daily demand %d') % extra
                rows.append('| %d | %s | **buys** %d for %d Emerald | %s |' % (level, name, count, emeralds, note))
            else:
                rows.append('| %d | %s | vanilla price (Emeralds and a Compass) | %s |' % (level, name, 'only some biomes' if 'Jungle' in name or 'Swamp' in name else ''))
    return '\n'.join(['| Level | Item | Price | Note |', '| ---: | --- | --- | --- |'] + rows)


def main():
    target = sys.argv[1] if len(sys.argv) > 1 else 'docs'
    catalogue = parse()
    plain = target == 'wiki'
    out = []
    if plain:
        out.append('# Village Trades\n')
        out.append('**Status:** Decided for the test builds. The prices will change once we\'ve playtested.\n')
        out.append('Every villager of a job sells the same things at the same prices. A village\'s level decides how far down each list its villagers go: a level 3 village sells everything marked level 1 to 3. Villagers outside a village only sell level 1.\n')
        out.append('- **Discounts for helping** (up to 50% better prices as a Legend) and **crowding** (up to 50% worse) change what villagers sell you. On things sold by the stack you get more (or fewer) items for the same Emerald: at the top discount, 16 Cobblestone becomes 23. On single items, like tools and books, the Emerald price changes instead. What villagers pay you never changes, except that Hero of the Village works as in vanilla.')
        out.append('- **Buying from you:** villagers only buy farmed and hunted stuff. Each village buys a set amount of each thing per day at the listed price (pick the trade and the bar under the villager\'s name shows how much more it wants today). After that it pays almost nothing until the next day. A day here is a Minecraft day: every 20 minutes of play.')
        out.append('- **Never sold:** blaze rods, wither skeleton skulls, shulker shells, ancient debris, netherite, elytra, dragon\'s breath, the dragon egg, chorus fruit, diamonds, ingots and ores, combat or loot enchanted books, and enchanted gear.')
        out.append('- **The Engineer** is a new villager who sells redstone. His job block is the Crafter.\n')
        out.append('See [Villages and Raids](Villages-and-Raids).\n')
    else:
        out.append('# Season 1 Village trades\n')
        out.append('**Status: Decided** as the first pass to tune in the playtest. Generated from `Catalogue.java` by `tools/villages/trades_page.py`; don\'t edit by hand. Rules: [Season 1 Villages](README.md#trades).\n')
        out.append('- Every Villager of a profession at a level offers the same trades at the same prices; a Village offers every level up to its own, a Villager with no Village level 1.')
        out.append('- Prices follow the Super Awesome Villagers ladder: stackables cost 1 Emerald and the quantity carries the value ([research](../../research/super-awesome-villagers.md)).')
        out.append('- Standing bands discount, and crowding raises, only what Villagers sell for Emeralds; vanilla\'s Hero of the Village discounts every trade. A stackable offer changes its item count (16 for 1 Emerald at 30% off is 23, at +50% is 11); a single item, or a stack too small to move, changes its Emerald price instead, never below 1. Buy trades pay the listed price up to their daily demand, shared by the Village, then a full stack for the same pay until the next Market day: one Minecraft day of play (20 minutes, `trades.market_day_minutes`).')
        out.append('- The tests check: nothing on the never-sold list, no ores, ingots, Diamonds or Netherite; buy trades only take farmed and hunted goods; nothing is both bought and sold; no quest asks for anything a Villager sells; at most 25 trades per profession.')
        out.append('- **Biome variety:** trades marked with Villager types give half again as many per Emerald in Villages of that type.\n')
    for name, entries in catalogue:
        out.append('## %s%s\n' % (name, (' (job block: %s)' % JOB_BLOCKS[name]) if name in JOB_BLOCKS else ''))
        out.append(table(entries, plain) + '\n')
    path = os.path.join(ROOT, 'wiki', 'Village-Trades.md') if plain else os.path.join(ROOT, 'docs', 'season-1', 'villages', 'trades.md')
    io.open(path, 'w', encoding='utf-8', newline='\n').write('\n'.join(out))
    print(path)


if __name__ == '__main__':
    main()
