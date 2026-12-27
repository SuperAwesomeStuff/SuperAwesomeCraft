"""Summarise the mod's playtest log into the Season 1 playtest measures.

The mod writes one JSON line per event to <world>/superawesomecraft/playtest/<date>.jsonl (see PlaytestLog.java).
`tools/devserver.sh pull <date>` copies them to serverdata/world/superawesomecraft/playtest/.

    python -I tools/playtest/events.py docs/private/playtest-<date>/serverdata          # print the measures
    python -I tools/playtest/events.py docs/private/playtest-<date>/serverdata --json   # the same as JSON
    python -I tools/playtest/events.py docs/private/playtest-<date>/serverdata --tests  # count fights that /arena commands touched too

It covers every Season 1 system's "What counts as fixed" goals:
  - enchanting: the six measures in docs/season-1/enchanting/README.md#playtest-measures
  - villages: Emerald income and spending by player and source, who took part, quest categories, levels, raids and jobs taken
  - graves: how many were collected, how fast, which were left, and who stopped playing soon after a death
  - beacons: who placed them, whether they grew, and time spent at someone else's beacon
  - teleportation: home and player trips, who visits whom, and how many players visit someone each week
  - getting around: time riding and horse breeding from the log; riding versus walking and rails placed, from the vanilla stats files
  - Nether Stronghold: who found one and whether they had used an Eye, tries per win by group size, where groups got stuck, and how often he was brought back
  - day and night: mob kills an hour from the vanilla stats files, and Protection by the time players reach the Nether
"""
import glob
import json
import os
import sys
from collections import Counter, defaultdict
from datetime import datetime

WEEK_MS = 7 * 24 * 3600 * 1000


def load(root):
    events = []
    for f in sorted(glob.glob(os.path.join(root, 'world', 'superawesomecraft', 'playtest', '*.jsonl'))):
        with open(f, encoding='utf8') as fh:
            for line in fh:
                line = line.strip()
                if line:
                    events.append(json.loads(line))
    events.sort(key=lambda e: e['t'])
    return events


def played_hours(events):
    """Hours each player had played at each event, from join and leave events."""
    joined, total, at = {}, defaultdict(float), []
    for e in events:
        p = e.get('player')
        if p is None:
            at.append(0)
            continue
        if e['type'] == 'join':
            joined[p] = e['t']
        elif e['type'] == 'leave' and p in joined:
            total[p] += (e['t'] - joined.pop(p)) / 3_600_000
        now = total[p] + ((e['t'] - joined[p]) / 3_600_000 if p in joined else 0)
        at.append(round(now, 2))
    return at, total


def short(i):
    return i.replace('minecraft:', '').replace('superawesomecraft:', '')


def summarise(events, tests=False):
    if not events:
        return {}
    names = {e['player']: e['name'] for e in events if 'player' in e}
    hours_at, hours = played_hours(events)
    start = events[0]['t']
    week = lambda t: (t - start) // WEEK_MS + 1

    # 1. Pace: hours played when each player first carried a maxed item, and the most maxed items they carried at once.
    first_maxed, most_maxed = {}, Counter()
    # 3. Variety: each player's latest enchantments on each kind of item.
    latest = defaultdict(dict)
    # 2. Spending, 4. Usage, 5. Repairs, 6. Retention
    spent = defaultdict(lambda: defaultdict(Counter))  # player -> week -> material -> count
    repair_materials = defaultdict(lambda: defaultdict(int))
    picked, removed, upgrades, broken, repairs = Counter(), Counter(), Counter(), Counter(), Counter()
    transfers = Counter()  # from item -> to item
    ability = Counter()
    enchant_weeks = defaultdict(set)
    deaths = defaultdict(list)

    for e, h in zip(events, hours_at):
        p, kind = e.get('player'), e['type']
        if p is None:
            continue
        if kind == 'snapshot':
            maxed = [g for g in e.get('gear', []) if g.get('maxed')]
            if maxed and p not in first_maxed:
                first_maxed[p] = {'hours': h, 'item': short(maxed[0]['id'])}
            most_maxed[p] = max(most_maxed[p], len(maxed))
            for g in e.get('gear', []):
                if g.get('ench'):
                    latest[short(g['id'])][p] = tuple(sorted(short(k) for k in g['ench']))
        if kind in ('snapshot', 'counts'):
            ability.update({k: v for k, v in e.get('counts', {}).items() if not k.startswith(('beacon_', 'ride_seconds_'))})
        if kind in ('enchant', 'slot_upgrade') and not e.get('creative'):
            for c in e.get('cost', []):
                spent[p][week(e['t'])][short(c['item'])] += c['count']
        if kind == 'enchant':
            picked[short(e['enchantment'])] += 1
            enchant_weeks[p].add(week(e['t']))
        elif kind == 'unenchant':
            removed[short(e['enchantment'])] += 1
        elif kind == 'slot_upgrade':
            upgrades[e['upgrade']] += 1
        elif kind == 'transfer':
            transfers[f"{short(e['from']['id'])} -> {short(e['item']['id'])}"] += 1
        elif kind == 'gear_broken':
            broken[p] += 1
        elif kind == 'repair':
            repairs[p] += 1
            repair_materials[p][week(e['t'])] += e['materials']
        elif kind == 'death':
            deaths[p].append({'cause': short(e.get('cause', '?')), 'dim': short(e['dim'])})

    variety = {}
    for item, by_player in sorted(latest.items()):
        if len(by_player) >= 2:
            variety[item] = {'players': len(by_player), 'distinct_builds': len(set(by_player.values())),
                             'builds': Counter(', '.join(b) for b in by_player.values()).most_common()}

    players = sorted(names, key=lambda p: -hours[p])
    return {
        'generated': datetime.now().strftime('%Y-%m-%d %H:%M'),
        'players': [{
            'name': names[p],
            'hours': round(hours[p], 1),
            'first_maxed': first_maxed.get(p),
            'most_maxed_items': most_maxed[p],
            'spent_by_week': {w: dict(c) for w, c in sorted(spent[p].items())},
            'repair_materials_by_week': dict(sorted(repair_materials[p].items())),
            'gear_hit_zero': broken[p],
            'repairs': repairs[p],
            'enchanting_weeks': sorted(enchant_weeks[p]),
            'deaths': deaths[p],
        } for p in players],
        'enchantments_picked': picked.most_common(),
        'enchantments_removed': removed.most_common(),
        'slot_upgrades': dict(upgrades),
        'transfers': transfers.most_common(),
        'ability_use': dict(ability.most_common()),
        'variety': variety,
        'retention': {
            'players': len(names),
            'enchanting_in_week_2': sum(1 for p in names if 2 in enchant_weeks[p]),
        },
        'villages': villages(events, names),
        'graves': graves(events, names),
        'beacons': beacons(events, names),
        'riding': riding(events, names),
        'teleports': teleports(events, names),
        'nether_stronghold': nether_stronghold(events, names, tests),
        'protection': protection(events, names),
    }


def share(counter):
    """The biggest entry's share of the total, as a percentage."""
    total = sum(counter.values())
    return round(100 * max(counter.values()) / total) if total else 0


def villages(events, names):
    """Villages: who earns Emeralds and from what, who spends them, who takes part, quests, levels and raids."""
    income = defaultdict(Counter)  # player -> source -> emeralds
    sold_items = Counter()  # item sold to Villagers -> emeralds
    spent, bought_items = Counter(), Counter()
    took_part = defaultdict(set)  # player -> ways they took part
    categories, by_player_category = Counter(), defaultdict(Counter)
    rerolls, raids_lost, levels = 0, 0, []
    jobs = defaultdict(Counter)  # village -> profession -> Villagers who took that job
    started = {}
    for e in events:
        p, kind = e.get('player'), e['type']
        if kind == 'quest_contribution':
            income[p]['quests'] += e.get('emeralds', 0)
            by_player_category[p][e.get('category', '?')] += 1
            took_part[p].add('quests')
        elif kind == 'quest_completed':
            categories[e.get('category', '?')] += 1
            for who, bonus in e.get('split', {}).items():
                income[who]['quest bonuses'] += bonus
        elif kind == 'quest_rerolled':
            rerolls += 1
        elif kind == 'village_bought':
            income[p]['selling'] += e.get('emeralds', 0)
            sold_items[short(e['item'])] += e.get('emeralds', 0)
            took_part[p].add('selling')
        elif kind == 'village_sold':
            paid = sum(c['count'] for c in e.get('cost', []) if c['item'] == 'minecraft:emerald')
            spent[p] += paid
            bought_items[short(e['item'])] += paid
            took_part[p].add('buying')
        elif kind in ('builder_commissioned', 'blueprint_copied'):
            took_part[p].add('building')
        elif kind == 'level_up_started':
            took_part[p].add('raids')
        elif kind == 'village_created':
            started[e['village']] = e['t']
        elif kind == 'raid_won':
            since = started.get(e['village'])
            levels.append({'village': e.get('village_name', e['village']), 'level': e.get('level'),
                           'days_since_last': round((e['t'] - since) / 86_400_000, 1) if since else None})
            started[e['village']] = e['t']
        elif kind == 'raid_lost':
            raids_lost += 1
        elif kind == 'villager_job':
            jobs[e.get('village', 'outside any Village')][short(e.get('profession', '?'))] += 1
    total_income = Counter({p: sum(c.values()) for p, c in income.items()})
    return {
        'income_by_player': {names.get(p, p): dict(c) for p, c in sorted(income.items(), key=lambda x: -sum(x[1].values()))},
        'top_player_share_of_income': share(total_income),
        'sold_to_villagers': sold_items.most_common(15),
        'top_item_share_of_selling': share(sold_items),
        'spent_by_player': {names.get(p, p): n for p, n in spent.most_common()},
        'bought_from_villagers': bought_items.most_common(15),
        'took_part': {names.get(p, p): sorted(w) for p, w in took_part.items()},
        'players_taking_part': f"{len(took_part)} of {len(names)}",
        'quests_completed_by_category': dict(categories.most_common()),
        'quest_contributions_by_player': {names.get(p, p): dict(c.most_common()) for p, c in by_player_category.items()},
        'quest_rerolls': rerolls,
        'levels_reached': levels,
        'raids_lost': raids_lost,
        'jobs_taken_by_village': {v: dict(c.most_common()) for v, c in jobs.items()},
    }


def graves(events, names):
    """Graves: collected or left, how long collecting took, and who stopped playing within a day of a death."""
    created, failed, collected, mined, others = 0, 0, 0, 0, 0
    minutes = []
    for e in events:
        kind = e['type']
        if kind == 'grave_created':
            created += 1
        elif kind == 'grave_placement_failed':
            failed += 1
        elif kind == 'grave_collected':
            collected += 1
            mined += e.get('how') == 'mined'
            others += not e.get('own', True)
            minutes.append(e.get('seconds_since_death', 0) / 60)
    # Graves still holding items at the last server stop.
    stops = [e for e in events if e['type'] == 'grave_open']
    last_stop = max((e['t'] for e in stops), default=None)
    left = [{'owner': e.get('name', e.get('owner')), 'dimension': short(e['dimension']), 'x': e['x'], 'y': e['y'], 'z': e['z'],
             'stacks': e.get('stacks'), 'days_old': round(e.get('seconds_since_death', 0) / 86400, 1)}
            for e in stops if last_stop is not None and last_stop - e['t'] < 60_000]
    # Players whose last session ended within a day of a death, with more than a day of log after it.
    end = events[-1]['t']
    last_seen, death_times = {}, defaultdict(list)
    for e in events:
        p = e.get('player')
        if p:
            last_seen[p] = e['t']
            if e['type'] == 'death':
                death_times[p].append(e['t'])
    quit_after_death = [names.get(p, p) for p, seen in last_seen.items()
                        if end - seen > 86_400_000 and any(0 <= seen - d < 86_400_000 for d in death_times[p])]
    minutes.sort()
    return {
        'created': created,
        'placement_failed': failed,
        'collected': collected,
        'mined_instead': mined,
        'collected_by_someone_else': others,
        'left_at_last_stop': left,
        'median_minutes_to_collect': round(minutes[len(minutes) // 2], 1) if minutes else None,
        'collected_within_20_minutes': f"{sum(1 for m in minutes if m <= 20)} of {len(minutes)}",
        'stopped_playing_within_a_day_of_a_death': quit_after_death,
    }


def beacons(events, names):
    """Beacons: who placed them, how their power grew, how they were set up, and time spent at someone else's."""
    by_place = {}
    seconds, others = Counter(), Counter()
    changes = Counter()
    for e in events:
        p, kind = e.get('player'), e['type']
        if kind in ('beacon_placed', 'beacon_power', 'beacon_changed'):
            key = (short(e['dimension']), e['x'], e['y'], e['z'])
            b = by_place.setdefault(key, {'placer': None, 'powers': [], 'effects': {}})
            if kind == 'beacon_placed':
                b['placer'] = names.get(p, p)
            if e.get('placer') and not b['placer']:
                b['placer'] = names.get(e['placer'], e['placer'])
            if kind == 'beacon_power':
                b['powers'].append(e.get('power', 0))
            if kind == 'beacon_changed':
                changes[p] += 1
            if 'effects' in e:
                b['effects'] = {short(k): v for k, v in e['effects'].items()}
                b['range'] = e.get('range')
                b['layers'] = e.get('layers')
        if kind in ('snapshot', 'counts'):
            seconds[p] += e.get('counts', {}).get('beacon_seconds', 0)
            others[p] += e.get('counts', {}).get('beacon_seconds_others', 0)
    built = []
    for (dim, x, y, z), b in by_place.items():
        powered = [n for n in b['powers'] if n > 0]
        built.append({'where': f"{dim} {x} {y} {z}", 'placer': b['placer'], 'first_power': powered[0] if powered else 0,
                      'top_power': max(powered, default=0), 'grew': len(powered) > 1 and max(powered) > powered[0],
                      'layers': b.get('layers'), 'range': b.get('range'), 'effects': b['effects']})
    return {
        'built': built,
        'active': sum(1 for b in built if b['top_power'] > 0),
        'grew': sum(1 for b in built if b['grew']),
        'setup_changes_by_player': {names.get(p, p): n for p, n in changes.most_common()},
        'hours_in_range_by_player': {names.get(p, p): round(n / 3600, 1) for p, n in seconds.most_common()},
        'hours_at_others_beacons_by_player': {names.get(p, p): round(n / 3600, 1) for p, n in others.most_common()},
        'players_at_others_beacons': f"{sum(1 for n in others.values() if n > 0)} of {len(names)}",
    }


def riding(events, names):
    """Time riding each kind of thing (the ride_seconds_* counters) and horse breeding (mount_bred events)."""
    hours = defaultdict(Counter)  # player -> ride kind -> seconds
    bred = defaultdict(list)  # player -> foal speeds in order
    kinds = Counter()
    for e in events:
        p, kind = e.get('player'), e['type']
        if kind in ('snapshot', 'counts'):
            for k, n in e.get('counts', {}).items():
                if k.startswith('ride_seconds_'):
                    hours[p][k[len('ride_seconds_'):]] += n
        elif kind == 'mount_bred':
            bred[p].append(e['foal']['speed'])
            kinds[short(e['kind'])] += 1
    return {
        'hours_riding_by_player': {names.get(p, p): {k: round(n / 3600, 1) for k, n in c.most_common()} for p, c in hours.items()},
        'foals_bred_by_kind': dict(kinds),
        'breeding_by_player': {names.get(p, p): {'foals': len(s), 'first_foal_speed': s[0], 'best_foal_speed': max(s)} for p, s in bred.items()},
    }


def teleports(events, names):
    """Potion of Teleportation: home and player trips per player, who visits whom, and players visiting someone each week."""
    by_player = defaultdict(Counter)
    visits = Counter()
    weekly = defaultdict(set)
    start = events[0]['t'] if events else 0
    for e in events:
        if e['type'] != 'teleport_used':
            continue
        p = e.get('player')
        by_player[p][e.get('to', '?')] += 1
        if e.get('to') == 'player':
            visits[(names.get(p, p), e.get('target_name', '?'))] += 1
            weekly[(e['t'] - start) // WEEK_MS + 1].add(p)
    return {
        'by_player': {names.get(p, p): dict(c) for p, c in by_player.items()},
        'visits': [f"{a} -> {b}: {n}" for (a, b), n in visits.most_common()],
        'players_visiting_someone_by_week': {w: len(ps) for w, ps in sorted(weekly.items())},
    }


def nether_stronghold(events, names, tests):
    """Forts found with and without an Eye of Nether, and every try at the necromancer. Fights that a command touched only count with --tests."""
    forts = {}
    for e in events:
        if e['type'] == 'stronghold_found':
            forts.setdefault((e['x'], e['z']), []).append(e)
    found = []
    for (x, z), visits in forts.items():
        first = visits[0]
        # Whoever comes along in the next ten minutes is in the same group, and one Eye leads them all.
        group = [v for v in visits if v['t'] - first['t'] < 600_000]
        found.append({'where': f'{x} {z}', 'first': names.get(first['player'], first['player']), 'group': len(group), 'with_eye': any(v['used_eye'] for v in group)})

    fights = [e for e in events if e['type'].startswith('necromancer_')]
    skipped = [e for e in fights if e.get('test')]
    tries, now, summons = [], None, 0
    for e in fights:
        kind = e['type'].removeprefix('necromancer_')
        if kind == 'summoned':
            summons += tests or not e.get('test')
            continue
        if e.get('test') and not tests:
            # A command changed this try halfway. A new start leaves the last try alone, since that one was real.
            if now in tries and kind != 'fight_started':
                tries.remove(now)
            now = None
            continue
        if kind == 'beaten':
            continue
        if kind == 'fight_started':
            # If the server stopped or a command started the fight over during the last one, it has no end.
            now = {'t': e['t'], 'group': 0, 'wave': e['wave'], 'health': e['health'], 'minutes': None, 'ended': 'cut off', 'again': e.get('again', False)}
            tries.append(now)
        if now is None:
            continue
        # Never drops during a try, so this ends as the most players who were there at once.
        now['group'] = max(now['group'], e['scaled_for'])
        now['wave'], now['health'] = e['wave'], e['health']
        if kind in ('fight_stopped', 'fight_won'):
            now['minutes'] = round((e['t'] - now['t']) / 60_000, 1)
            now['ended'] = 'won' if kind == 'fight_won' else e['how']
            now['phase'] = e.get('phase')
            now = None
    # Fighting him again says nothing about learning the fight.
    learning = [t for t in tries if not t['again']]
    repeats = [t for t in tries if t['again']]
    by_group = {}
    for size in sorted({t['group'] for t in learning}):
        same = [t for t in learning if t['group'] == size]
        wins = sum(t['ended'] == 'won' for t in same)
        by_group[size] = {'tries': len(same), 'wins': wins, 'tries_per_win': round(len(same) / wins, 1) if wins else None,
                          'ended_in_wave': dict(sorted(Counter(t['wave'] for t in same if t['ended'] != 'won').items()))}
    first_win = next((i + 1 for i, t in enumerate(learning) if t['ended'] == 'won'), None)
    return {
        'forts_found': found,
        'forts_with_eye': sum(f['with_eye'] for f in found),
        'forts_without_eye': sum(not f['with_eye'] for f in found),
        'tries': [{k: v for k, v in t.items() if k != 't'} for t in tries],
        'by_group_size': by_group,
        'tries_until_first_win': first_win,
        'summons': summons,
        'repeat_fights': len(repeats),
        'repeat_wins': sum(t['ended'] == 'won' for t in repeats),
        'winners': sorted({names.get(e['player'], e['player']) for e in fights if e['type'] == 'necromancer_beaten' and (tests or not e.get('test'))}),
        'test_events': len(skipped),
        'tests_counted': tests,
    }


ARMOUR = ('_helmet', '_chestplate', '_leggings', '_boots')


def protection(events, names):
    """Whether any armour a player carried had a Protection when they first reached the Nether. Snapshots are five minutes apart, so what they enchanted since the last one counts too."""
    carried, reached = {}, {}  # player -> pieces with a Protection, or whether one had it when they arrived
    guards = lambda item: item['id'].endswith(ARMOUR) and any(short(k).endswith('protection') for k in item.get('ench', {}))
    for e in events:
        p, kind = e.get('player'), e['type']
        if p is None or p in reached:
            continue
        if kind == 'snapshot':
            carried[p] = sum(guards(g) for g in e.get('gear', []))
        elif kind == 'enchant' and guards(e['item']):
            carried[p] = max(1, carried.get(p, 0))
        elif kind == 'change_dimension' and e['dim'] == 'minecraft:the_nether':
            reached[p] = carried.get(p)
    return {
        'reached_the_nether': len(reached),
        'with_protection': sum(1 for n in reached.values() if n),
        'unknown': sum(1 for n in reached.values() if n is None),
        'players': {names[p]: n for p, n in reached.items()},
    }


SOLO_KILLS, SOLO_HOURS = 390, 11


def mob_kills(root):
    """Vanilla's count of mob kills for each player, next to the solo run's (docs/season-1/day-and-night.md)."""
    players, kills, hours = {}, 0, 0
    for name, stats in vanilla_stats(root):
        custom = stats.get('minecraft:custom', {})
        n, h = custom.get('minecraft:mob_kills', 0), custom.get('minecraft:play_time', 0) / 72_000
        players[name] = {'kills': n, 'hours': round(h, 1), 'kills_an_hour': round(n / h, 1) if h else None}
        kills, hours = kills + n, hours + h
    if not players:
        return None
    return {'players': players, 'kills': kills, 'hours': round(hours, 1), 'kills_an_hour': round(kills / hours, 1) if hours else None,
            'solo_kills_an_hour': round(SOLO_KILLS / SOLO_HOURS, 1)}


def vanilla_stats(root):
    """Every player's name and vanilla stats."""
    cache = os.path.join(root, 'usercache.json')
    names = {u['uuid']: u['name'] for u in json.load(open(cache, encoding='utf8'))} if os.path.exists(cache) else {}
    for f in sorted(glob.glob(os.path.join(root, 'world', 'players', 'stats', '*.json'))):
        u = os.path.basename(f)[:-5]
        yield names.get(u, u), json.load(open(f, encoding='utf8'))['stats']


RAILS = ('rail', 'powered_rail', 'detector_rail', 'activator_rail')


def getting_around(root):
    """Getting around, from the vanilla stats files: kilometres by each way of travel, and rails placed."""
    players, totals = {}, Counter()
    for name, stats in vanilla_stats(root):
        custom = stats.get('minecraft:custom', {})
        km = lambda k: custom.get('minecraft:' + k, 0) / 100_000
        row = {'walk_and_sprint_km': round(km('walk_one_cm') + km('sprint_one_cm'), 1), 'horse_km': round(km('horse_one_cm'), 1),
               'minecart_km': round(km('minecart_one_cm'), 1), 'boat_km': round(km('boat_one_cm'), 1), 'elytra_km': round(km('aviate_one_cm'), 1),
               'rails_placed': sum(stats.get('minecraft:used', {}).get('minecraft:' + r, 0) for r in RAILS),
               'animals_bred': custom.get('minecraft:animals_bred', 0)}
        players[name] = row
        totals.update(row)
    if not players:
        return None
    on_foot = totals['walk_and_sprint_km']
    return {
        'players': players,
        'riding_vs_on_foot_percent': round(100 * (totals['horse_km'] + totals['minecart_km']) / on_foot) if on_foot else None,
        'players_riding_horses_over_2km': f"{sum(1 for r in players.values() if r['horse_km'] > 2)} of {len(players)}",
        'rails_placed': totals['rails_placed'],
    }


def show(s):
    if not s:
        print('No playtest log events found.')
        return
    print('# Pace (hours played)')
    for p in s['players']:
        fm = p['first_maxed']
        print(f"  {p['name']:<16} {p['hours']:>6}h played  first maxed item: "
              + (f"{fm['item']} at {fm['hours']}h" if fm else 'none') + f"  most maxed at once: {p['most_maxed_items']}")
    print('\n# Spending (materials per week, enchanting and slot upgrades)')
    for p in s['players']:
        for w, c in p['spent_by_week'].items():
            print(f"  {p['name']:<16} week {w}: " + ', '.join(f"{n} {m}" for m, n in sorted(c.items(), key=lambda x: -x[1])))
    print('\n# Variety (items two or more players enchanted)')
    for item, v in s['variety'].items():
        print(f"  {item}: {v['distinct_builds']} builds across {v['players']} players")
        for build, n in v['builds']:
            print(f"      {n}x {build}")
    print('\n# Usage')
    print('  picked:  ' + ', '.join(f"{e} {n}" for e, n in s['enchantments_picked']))
    print('  removed: ' + ', '.join(f"{e} {n}" for e, n in s['enchantments_removed']))
    print('  slot upgrades: ' + ', '.join(f"{u} {n}" for u, n in s['slot_upgrades'].items()))
    print('  moved: ' + ', '.join(f"{t} {n}" for t, n in s['transfers']))
    print('  abilities: ' + ', '.join(f"{a} {n}" for a, n in s['ability_use'].items()))
    print('\n# Repairs')
    for p in s['players']:
        print(f"  {p['name']:<16} gear hit 0: {p['gear_hit_zero']}  repairs: {p['repairs']}  "
              f"materials by week: {p['repair_materials_by_week']}")
    r = s['retention']
    print(f"\n# Retention\n  {r['enchanting_in_week_2']} of {r['players']} players enchanted in week 2")

    v = s['villages']
    print('\n# Villages')
    print(f"  taking part: {v['players_taking_part']} players")
    for name, ways in v['took_part'].items():
        print(f"    {name:<16} {', '.join(ways)}")
    print(f"  Emerald income (top player has {v['top_player_share_of_income']}%):")
    for name, sources in v['income_by_player'].items():
        print(f"    {name:<16} " + ', '.join(f"{n} from {src}" for src, n in sources.items()))
    print(f"  sold to Villagers (top item is {v['top_item_share_of_selling']}%): " + ', '.join(f"{i} {n}" for i, n in v['sold_to_villagers']))
    print('  Emeralds spent: ' + ', '.join(f"{n} {e}" for n, e in v['spent_by_player'].items()))
    print('  bought from Villagers: ' + ', '.join(f"{i} {n}" for i, n in v['bought_from_villagers']))
    print('  quests completed by category: ' + ', '.join(f"{c} {n}" for c, n in v['quests_completed_by_category'].items()))
    for name, cats in v['quest_contributions_by_player'].items():
        print(f"    {name:<16} " + ', '.join(f"{c} {n}" for c, n in cats.items()))
    print(f"  rerolls: {v['quest_rerolls']}  raids lost: {v['raids_lost']}")
    for lv in v['levels_reached']:
        print(f"    {lv['village']} reached level {lv['level']}" + (f" after {lv['days_since_last']} days" if lv['days_since_last'] is not None else ''))
    for village, profs in v['jobs_taken_by_village'].items():
        print(f"  jobs taken in {village}: " + ', '.join(f"{p} {n}" for p, n in profs.items()))

    g = s['graves']
    print('\n# Graves')
    print(f"  created {g['created']}, collected {g['collected']} (mined {g['mined_instead']}, by someone else {g['collected_by_someone_else']}), "
          f"no room {g['placement_failed']}")
    print(f"  median minutes to collect: {g['median_minutes_to_collect']}  within 20 minutes: {g['collected_within_20_minutes']}")
    for left in g['left_at_last_stop']:
        print(f"    left: {left['owner']} {left['dimension']} {left['x']} {left['y']} {left['z']}, {left['stacks']} stacks, {left['days_old']} days old")
    print('  stopped playing within a day of a death: ' + (', '.join(g['stopped_playing_within_a_day_of_a_death']) or 'nobody'))

    b = s['beacons']
    print('\n# Beacons')
    print(f"  active {b['active']}, grew after being built {b['grew']}, players at someone else's beacon {b['players_at_others_beacons']}")
    for beacon in b['built']:
        print(f"    {beacon['where']} placed by {beacon['placer'] or '?'}: power {beacon['first_power']} -> {beacon['top_power']}, "
              f"range {beacon['range']}, " + ', '.join(f"{e} {n}" for e, n in beacon['effects'].items()))
    print('  hours in range: ' + ', '.join(f"{n} {h}" for n, h in b['hours_in_range_by_player'].items()))
    print('  hours at others\' beacons: ' + ', '.join(f"{n} {h}" for n, h in b['hours_at_others_beacons_by_player'].items()))

    tp = s['teleports']
    print('\n# Teleportation')
    for name, c in tp['by_player'].items():
        print(f"  {name:<16} home {c.get('home', 0)}, to a player {c.get('player', 0)}")
    for v in tp['visits']:
        print('    ' + v)
    print(f"  players visiting someone, by week: {tp['players_visiting_someone_by_week']}")
    rd = s['riding']
    print('\n# Getting around')
    for name, kinds in rd['hours_riding_by_player'].items():
        print(f"  {name:<16} hours riding: " + ', '.join(f"{k} {h}" for k, h in kinds.items()))
    print('  foals bred: ' + (', '.join(f"{k} {n}" for k, n in rd['foals_bred_by_kind'].items()) or 'none'))
    for name, b in rd['breeding_by_player'].items():
        print(f"    {name:<16} {b['foals']} foals, first {b['first_foal_speed']} blocks/s, best {b['best_foal_speed']} blocks/s")
    t = s.get('getting_around')
    if t:
        print(f"  riding is {t['riding_vs_on_foot_percent']}% of distance on foot; horse over 2 km: {t['players_riding_horses_over_2km']}; "
              f"rails placed: {t['rails_placed']}")
        for name, row in t['players'].items():
            print(f"    {name:<16} " + ', '.join(f"{k} {v}" for k, v in row.items()))
    else:
        print('  no vanilla stats files found')

    n = s['nether_stronghold']
    print('\n# Nether Stronghold')
    print(f"  forts found with an Eye {n['forts_with_eye']}, without {n['forts_without_eye']}")
    for f in n['forts_found']:
        print(f"    {f['where']} by {f['first']}, {f['group']} in the first ten minutes, {'with' if f['with_eye'] else 'without'} an Eye")
    print("  This only sees each player's first fort, and only Eyes that someone in the group used themselves.")
    for size, g in n['by_group_size'].items():
        stuck = ', '.join(f"{c} in wave {w}" for w, c in g['ended_in_wave'].items())
        print(f"  {size} player{'s' if size > 1 else ''}: {g['tries']} tr{'y' if g['tries'] == 1 else 'ies'}, {g['wins']} won" + (f", {g['tries_per_win']} for each win" if g['wins'] else '')
              + (f"; the others ended {stuck}" if stuck else ''))
    for i, x in enumerate(n['tries'], 1):
        print(f"    try {i}{' (again)' if x['again'] else ''}: {x['group']} player{'' if x['group'] == 1 else 's'}, {x['ended']} in wave {x['wave']}" + (f" ({x['phase']})" if x.get('phase') else '')
              + f" with {x['health']:.0%} of his health left" + (f", after {x['minutes']} minutes" if x['minutes'] is not None else ''))
    if any(x['ended'] == 'cut off' for x in n['tries']):
        print('    A try is cut off when the server stopped or an /arena command started the fight over.')
    if not n['tries']:
        print('  no tries at the necromancer')
    print(f"  tries until the first win: {n['tries_until_first_win'] or 'not beaten yet'}  winners: " + (', '.join(n['winners']) or 'nobody'))
    print(f"  after the first win: summoned {n['summons']} time{'' if n['summons'] == 1 else 's'}, repeat fights {n['repeat_fights']}, repeat wins {n['repeat_wins']}")
    if n['test_events']:
        print(f"  {n['test_events']} events are from fights that an /arena command started or changed, and are "
              + ('counted here' if n['tests_counted'] else 'left out (--tests counts them)'))

    print('\n# Day and night')
    k = s.get('mob_kills')
    if k:
        print(f"  {k['kills']} mob kills in {k['hours']} hours played, {k['kills_an_hour']} an hour. The solo run had {SOLO_KILLS} in {SOLO_HOURS} hours, {k['solo_kills_an_hour']} an hour")
        for name, row in k['players'].items():
            print(f"    {name:<16} {row['kills']} in {row['hours']}h, {row['kills_an_hour']} an hour")
        print("  Vanilla doesn't say where a kill happened. This counts caves, the Nether, the necromancer's horde and farm animals too, so more kills don't prove that players fight on the surface.")
    else:
        print('  no vanilla stats files found')
    a = s['protection']
    print(f"  reached the Nether with a Protection on armour they carried: {a['with_protection']} of {a['reached_the_nether']}" + (f" ({a['unknown']} unknown)" if a['unknown'] else ''))
    for name, pieces in a['players'].items():
        print(f"    {name:<16} " + ('no snapshot before they arrived' if pieces is None else f"{pieces} piece{'' if pieces == 1 else 's'}"))


if __name__ == '__main__':
    summary = summarise(load(sys.argv[1]), '--tests' in sys.argv)
    if summary:
        summary['mob_kills'] = mob_kills(sys.argv[1])
        summary['getting_around'] = getting_around(sys.argv[1])
    if '--json' in sys.argv:
        print(json.dumps(summary, indent=1))
    else:
        show(summary)
