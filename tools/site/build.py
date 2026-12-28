"""Builds the wiki, a static site in the style of the Minecraft Wiki, from site/pages.

    python -I tools/site/build.py             # writes site/out, and fails on anything broken
    python -I tools/site/build.py --links     # first asks minecraft.wiki which titles exist, and updates site/vanilla.txt

site/README.md explains how to write a page. Recipes, trades and quests are read from the mod, so they are always the
ones in the game.
"""
import concurrent.futures
import html
import json
import os
import re
import shutil
import sys
import urllib.parse
import urllib.request

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
SITE = os.path.join(ROOT, 'site')
OUT = os.path.join(SITE, 'out')
REPO = 'https://github.com/SuperAwesomeStuff/SuperAwesomeCraft'
VANILLA = 'https://minecraft.wiki/w/'
DATA = os.path.join(ROOT, 'mod', 'src', 'main', 'resources', 'data')
GROUPS = ['Getting started', 'Gameplay', 'Villages', 'The Nether', 'Blocks', 'Items', 'Mobs']

sys.path.insert(0, os.path.join(ROOT, 'tools', 'villages'))
import quests_page
import trades_page


def read(*path):
    with open(os.path.join(*path), encoding='utf-8') as f:
        return f.read()


def slug(text):
    return urllib.parse.quote(text.replace(' ', '_'), safe="_()',")


def key(title):
    return title.replace('_', ' ').strip().lower()


class Page:
    def __init__(self, path):
        self.file = os.path.basename(path)
        lines = read(path).split('\n')
        self.title = self.file[:-3]
        self.fields = {}
        while lines and (m := re.match(r'(group|icon|redirects|summary): (.+)$', lines[0])):
            self.fields[m[1]] = m[2]
            lines.pop(0)
        self.unknown = re.match(r'(\w+):', lines[0]) if lines else None
        self.lines = lines
        self.group = self.fields.get('group')
        self.icon = self.fields.get('icon')
        self.redirects = [r.strip() for r in self.fields.get('redirects', '').split(',') if r.strip()]
        self.headings = []   # (level, text, anchor)

    @property
    def url(self):
        return 'index.html' if self.title == 'Main Page' else slug(self.title) + '.html'


class Wiki:
    def __init__(self):
        folder = os.path.join(SITE, 'pages')
        self.pages = [Page(os.path.join(folder, f)) for f in sorted(os.listdir(folder)) if f.endswith('.md')]
        self.problems = []
        self.icons, self.images = set(), set()
        self.vanilla_wanted, self.vanilla_maybe = set(), set()
        self.anchors = []   # (page, target page, anchor) to check once every page is read
        self.titles = {}
        for page in self.pages:
            for name in [page.title] + page.redirects:
                name, _, anchor = name.partition(' > ')
                if key(name) in self.titles:
                    self.problems.append('%s: "%s" is already another page' % (page.file, name))
                self.titles[key(name)] = (page, anchor)
                if anchor:
                    self.anchors.append((page, page, anchor))
        path = os.path.join(SITE, 'vanilla.txt')
        self.vanilla = {key(t): t for t in read(path).splitlines() if t} if os.path.exists(path) else {}
        self.page = None

    def problem(self, text):
        self.problems.append('%s: %s' % (self.page.file, text))

    # Links

    def vanilla_link(self, title, text, needed=True):
        name, _, anchor = title.partition('#')
        (self.vanilla_wanted if needed else self.vanilla_maybe).add(name)
        if key(name) not in self.vanilla:
            if needed:
                self.problem('minecraft.wiki has no page "%s", it only lists other pages, or it hasn\'t been checked yet (run with --links)' % name)
            return text
        name = self.vanilla[key(name)]
        url = VANILLA + slug(name) + ('#' + slug(anchor) if anchor else '')
        return '<a class="vanilla" href="%s" title="Minecraft Wiki: %s">%s</a>' % (url, html.escape(name), text)

    def link(self, target, text):
        if target.startswith('mc:'):
            return self.vanilla_link(target[3:], text)
        if re.match(r'https?:', target):
            return '<a class="external" href="%s">%s</a>' % (html.escape(target), text)
        name, _, anchor = target.partition('#')
        if not name or key(name) in self.titles:
            page, default = self.titles[key(name)] if name else (self.page, '')
            anchor = anchor or default
            if anchor:
                self.anchors.append((self.page, page, anchor))
            if page is self.page and not anchor:
                return '<b>%s</b>' % text
            return '<a href="%s%s" title="%s">%s</a>' % ('' if page is self.page else page.url, '#' + slug(anchor) if anchor else '', html.escape(page.title), text)
        return self.vanilla_link(target, text)

    def inline(self, text):
        out = html.escape(text, quote=False)
        out = re.sub(r'`([^`]+)`', lambda m: '<code>%s</code>' % m[1].replace('*', '&#42;').replace('[', '&#91;'), out)

        def link(m):
            target, _, label = m[1].partition('|')
            return self.link(html.unescape(target), (label or target.replace('mc:', '').replace('#', ' § ').lstrip(' § ')) + m[2])
        out = re.sub(r'\[\[([^\]]+)\]\]([a-z]*)', link, out)
        out = re.sub(r'\{\{icon ([\w:]+)\}\}', lambda m: self.icon_html(m[1], 'inline'), out)
        out = re.sub(r'\*\*(.+?)\*\*', r'<b>\1</b>', out)
        return re.sub(r'(?<![\w*])\*([^*]+)\*(?![\w*])', r'<i>\1</i>', out)

    # Pictures

    def icon_html(self, item, cls=''):
        item = item if ':' in item else 'minecraft:' + item
        self.icons.add(item)
        flat = os.path.exists(icon_path(item)) and png_width(icon_path(item)) == 16
        return '<img class="icon %s%s" src="icons/%s.png" alt="" loading="lazy">' % ('flat ' if flat else '', cls, item.replace(':', '/'))

    def picture(self, name, cls=''):
        self.images.add(name)
        path = os.path.join(SITE, 'images', name)
        if not os.path.exists(path):
            self.problem('no picture site/images/%s' % name)
            return ''
        width, height = webp_size(path)
        return '<a href="images/%s"><img class="%s" src="images/%s" width="%d" height="%d" alt="" loading="lazy"></a>' % (name, cls, name, width, height)

    def slot(self, item, count=1, cls=''):
        if not item:
            return '<span class="slot"></span>'
        name = item_name(item)
        page = self.titles.get(key(name))
        body = self.icon_html(item) + ('<span class="count">%d</span>' % count if count > 1 else '')
        inner = self.link(page[0].title, body) if page and page[0] is not self.page else body if page else self.vanilla_link(name, body)
        return '<span class="slot %s" data-tip="%s">%s</span>' % (cls, html.escape(name), inner)

    # Blocks of a page

    def infobox(self, lines):
        rows, head = [], ''
        title = self.page.title
        for line in lines:
            name, _, value = line.partition(': ')   # a link in the name has a colon without a space
            name, value = name.strip(), value.strip()
            if name == 'title':
                title = value
            elif name == 'picture':
                head += '<div class="infobox-picture">%s</div>' % self.picture(value)
            elif name == 'icon':
                head += '<div class="infobox-picture">%s</div>' % self.icon_html(value, 'big')
            else:
                rows.append('<tr><th>%s</th><td>%s</td></tr>' % (self.inline(name), '<br>'.join(self.inline(v.strip()) for v in value.split(';;'))))
        return '<aside class="infobox"><div class="infobox-title">%s</div>%s<table>%s</table></aside>' % (html.escape(title), head, ''.join(rows))

    def recipe(self, name):
        space, _, path = name.rpartition(':')
        file = os.path.join(DATA, space or 'superawesomecraft', 'recipe', path + '.json')
        if not os.path.exists(file):
            self.problem('no recipe "%s"' % name)
            return ''
        recipe = json.loads(read(file))
        result = recipe['result']
        if recipe['type'].endswith('crafting_shaped'):
            pattern = [row.ljust(3) for row in recipe['pattern']] + ['   '] * (3 - len(recipe['pattern']))
            grid = [recipe['key'].get(c) for row in pattern for c in row]
            shapeless = ''
        else:
            grid = recipe['ingredients'] + [None] * (9 - len(recipe['ingredients']))
            shapeless = '<span class="shapeless" title="Shapeless: the ingredients can go in any slot">⤨</span>'
        used = []
        for item in grid:
            if item and item not in used:
                used.append(item)
        names = ' +<br>'.join(self.item_link(i) for i in used)
        slots = ''.join(self.slot(i) for i in grid)
        return ('<tr><td>%s</td><td><div class="crafting"><div class="grid">%s</div><span class="arrow"></span>%s%s</div></td></tr>'
                % (names, slots, self.slot(result['id'], result.get('count', 1), 'large'), shapeless))

    def formula(self, lines):
        """{a / b} is a fraction, and a^(b) puts b in superscript."""
        out = []
        for line in lines:
            text = self.inline(line.strip())
            text = re.sub(r'\^\(([^()]*)\)', r'<sup>\1</sup>', text)
            while (more := re.sub(r'\{([^{}]*?) / ([^{}]*)\}', r'<span class="fraction"><span>\1</span><span>\2</span></span>', text)) != text:
                text = more
            text = re.sub(r'[⌊⌈](?=<span class="fraction">)|(?<=</span></span>)[⌋⌉]', r'<span class="tall">\g<0></span>', text)
            if re.search(r'[{}^]', text):
                self.problem('a formula has a fraction or power that isn\'t finished: ' + line)
            out.append('<div>%s</div>' % text)
        note = ''.join('<small>%s means %s.</small>' % (sign, does) for sign, does in (('⌊ ⌋', 'rounded down'), ('⌈ ⌉', 'rounded up')) if sign[0] in ''.join(lines))
        return '<div class="formula">%s%s</div>' % (''.join(out), note)

    def item_link(self, item):
        name = item_name(item)
        return self.link(name, name) if key(name) in self.titles else self.vanilla_link(name, name)

    def macro(self, name, args, body):
        if name == 'infobox':
            return self.infobox(body)
        if name == 'crafting':
            return '<table class="wikitable"><tr><th>Ingredients</th><th><a class="vanilla" href="%sCrafting">Crafting</a> recipe</th></tr>%s</table>' % (
                VANILLA, ''.join(self.recipe(r) for r in args.split()))
        if name == 'brewing':
            base, ingredient, result = args.split()
            return ('<table class="wikitable"><tr><th>Ingredients</th><th><a class="vanilla" href="%sBrewing">Brewing</a> recipe</th></tr><tr><td>%s +<br>%s</td><td><div class="crafting">%s<span class="plus">+</span>%s<span class="arrow"></span>%s</div></td></tr></table>'
                    % (VANILLA, self.item_link(base), self.item_link(ingredient), self.slot(base), self.slot(ingredient), self.slot(result, 1, 'large')))
        if name == 'picture':
            file, _, rest = args.partition('|')
            side = 'right'
            if rest.startswith('left|') or rest.startswith('wide|'):
                side, _, rest = rest.partition('|')
            return '<figure class="thumb %s">%s<figcaption>%s</figcaption></figure>' % (side, self.picture(file), self.inline(rest))
        if name == 'about':
            return '<div class="hatnote">%s</div>' % self.inline(args)
        if name == 'main':
            return '<div class="hatnote">Main article: %s</div>' % self.inline('[[%s]]' % args)
        if name == 'clear':
            return '<div class="clear"></div>'
        if name == 'portal':
            return ''.join('<section class="portal"><h2>%s</h2><div class="tiles">%s</div></section>' % (
                group, ''.join('<a class="tile" href="%s">%s<span>%s</span></a>' % (p.url, self.icon_html(p.icon) if p.icon else '', html.escape(p.title)) for p in self.group(group)))
                for group in GROUPS)
        if name == 'trades':
            return self.blocks(trade_lines())
        if name == 'quests':
            return self.blocks(quest_lines())
        if name == 'level-ups':
            return self.blocks(level_up_lines())
        if name == 'mob-heads':
            return self.blocks(mob_head_lines())
        if name == 'formula':
            return self.formula(body)
        self.problem('unknown {{%s}}' % name)
        return ''

    def group(self, name):
        return sorted((p for p in self.pages if p.group == name), key=lambda p: p.title)

    def blocks(self, lines):
        out, lists, i = [], [], 0

        def close(depth=0):
            while len(lists) > depth:
                out.append('</li></%s>' % lists.pop())
        while i < len(lines):
            line = lines[i]
            text = line.strip()
            i += 1
            item = re.match(r'( *)([-*]|\d+\.) (.*)', line)
            if item:
                depth, tag = len(item[1]) // 2 + 1, 'ul' if item[2] in '-*' else 'ol'
                if depth > len(lists):
                    out.append('<%s>' % tag)
                    lists.append(tag)
                else:
                    close(depth)
                    out.append('</li>')
                out.append('<li>' + self.inline(item[3]))
                continue
            close()
            if not text:
                continue
            if m := re.match(r'\{\{([\w-]+)(?: ([^{}]*))?\}\}$', text):
                out.append(self.macro(m[1], m[2] or '', []))
            elif m := re.match(r'\{\{([\w-]+)$', text):
                end = next((n for n in range(i, len(lines)) if lines[n].strip() == '}}'), None)
                if end is None:
                    self.problem('{{%s isn\'t closed' % m[1])
                    break
                out.append(self.macro(m[1], '', [l for l in lines[i:end] if l.strip()]))
                i = end + 1
            elif m := re.match(r'(#{2,4}) (.+)$', text):
                level, anchor = len(m[1]), slug(m[2])
                if any(h[2] == anchor for h in self.page.headings):
                    self.problem('two headings called "%s"' % m[2])
                self.page.headings.append((level, m[2], anchor))
                out.append('<h%d id="%s">%s</h%d>' % (level, anchor, self.inline(m[2]), level))
            elif text.startswith('|'):
                rows = [text]
                while i < len(lines) and lines[i].strip().startswith('|'):
                    rows.append(lines[i].strip())
                    i += 1
                out.append(self.table(rows))
            else:
                out.append('<p>%s</p>' % self.inline(text))
        close()
        return '\n'.join(out)

    def table(self, rows):
        # A | inside [[target|text]] doesn't split a cell.
        split = [re.split(r'\|(?![^\[]*\]\])', r.strip('|')) for r in rows]
        align = ['right' if c.strip().endswith(':') else '' for c in split[1]]
        width = len(split[0])
        for cells in split:
            if len(cells) != width:
                self.problem('a table row has %d cells, not %d: %s' % (len(cells), width, ' | '.join(cells)[:60]))

        def row(cells, tag):
            return '<tr>%s</tr>' % ''.join('<%s%s>%s</%s>' % (tag, ' class="num"' if a and tag == 'td' else '', self.inline(c.strip()), tag) for c, a in zip(cells, align))
        return '<div class="scroll"><table class="wikitable"><thead>%s</thead><tbody>%s</tbody></table></div>' % (row(split[0], 'th'), ''.join(row(r, 'td') for r in split[2:]))

    # Whole pages

    def contents(self):
        headings = [h for h in self.page.headings if h[0] <= 3]
        if len(headings) < 3:
            return ''
        items, major, minor = [], 0, 0
        for level, text, anchor in headings:
            major, minor = (major + 1, 0) if level == 2 else (major, minor + 1)
            number = str(major) if level == 2 else '%d.%d' % (major, minor)
            items.append('<li class="l%d"><a href="#%s"><span>%s</span> %s</a></li>' % (level, anchor, number, html.escape(re.sub(r'\[\[(?:[^|\]]*\|)?([^\]]*)\]\]', r'\1', text))))
        return '<nav class="toc" aria-label="Contents"><div><b>Contents</b> [<button type="button" id="toc-toggle">hide</button>]</div><ol>%s</ol></nav>' % ''.join(items)

    def navbox(self):
        rows = []
        for group in GROUPS:
            links = ' • '.join('<b>%s</b>' % html.escape(p.title) if p is self.page else '<a href="%s">%s</a>' % (p.url, html.escape(p.title)) for p in self.group(group))
            rows.append('<tr><th>%s</th><td>%s</td></tr>' % (group, links))
        return '<table class="navbox"><caption>Super Awesome Craft</caption>%s</table>' % ''.join(rows)

    def render(self, page, template):
        self.page = page
        main = page.title == 'Main Page'
        if not main and page.group not in GROUPS:
            self.problem('its group has to be one of: ' + ', '.join(GROUPS))
        if page.unknown:
            self.problem('unknown field "%s"' % page.unknown[1])
        if not main and not page.icon:
            self.problem('it needs an icon')
        body = self.blocks(page.lines)
        if not main:
            # The contents box goes above the first heading, as on the Minecraft Wiki.
            head, mark, rest = body.partition('<h2')
            body = head + self.contents() + mark + rest + self.navbox()
        if leak := re.search(r'.{0,20}(\[\[|\]\]|\{\{|\}\}|\*\*).{0,20}', body):
            self.problem('leftover markup: ' + leak[0])
        text = re.sub(r'<[^>]+>', '', re.search(r'<p>(.*?)</p>', body, re.S)[1]) if '<p>' in body else ''
        sidebar = ''.join('<details open><summary>%s</summary><ul>%s</ul></details>' % (
            group, ''.join('<li><a href="%s"%s>%s</a></li>' % (p.url, ' aria-current="page"' if p is page else '', html.escape(p.title)) for p in self.group(group))) for group in GROUPS)
        source = 'site/pages/' + urllib.parse.quote(page.file)
        values = {
            'title': 'Super Awesome Craft Wiki' if main else '%s – Super Awesome Craft Wiki' % html.escape(page.title),
            'heading': '' if main else '<h1>%s</h1>' % html.escape(page.title),
            'description': html.escape(html.unescape(text)[:200], quote=True), 'body': body, 'sidebar': sidebar, 'repo': REPO,
            'source': '%s/blob/master/%s' % (REPO, source), 'history': '%s/commits/master/%s' % (REPO, source),
            'version': re.search(r'^version=(.+)$', read(ROOT, 'mod', 'gradle.properties'), re.M)[1].strip(),
            'minecraft': re.search(r'^minecraft_version=(.+)$', read(ROOT, 'mod', 'gradle.properties'), re.M)[1].strip(),
        }
        return re.sub(r'\{\{(\w+)\}\}', lambda m: values[m[1]], template)

    def build(self):
        template = read(SITE, 'template.html')
        pages = {page.url: self.render(page, template) for page in self.pages}
        for source, target, anchor in self.anchors:
            if slug(anchor) not in [h[2] for h in target.headings]:
                self.problems.append('%s: "%s" has no heading "%s"' % (source.file, target.title, anchor))
        for item in sorted(self.icons):
            if not os.path.exists(icon_path(item)):
                self.problems.append('no icon for %s (run tools/site/icons.py)' % item)
        unused = set(os.listdir(os.path.join(SITE, 'images'))) - self.images
        self.problems += ['site/images/%s isn\'t used' % name for name in sorted(unused)]
        search = [[name.partition(' > ')[0], page.url + ('#' + slug(anchor) if anchor else ''), page.title]
                  for page in self.pages for name in [page.title] + page.redirects for anchor in [name.partition(' > ')[2]]]
        search += [[text, '%s#%s' % (page.url, anchor), page.title] for page in self.pages for level, text, anchor in page.headings
                   if level < 4 and '[[' not in text and page.group not in (None, 'Getting started')]
        pages['search.js'] = 'const PAGES=%s;' % json.dumps(search, ensure_ascii=False, separators=(',', ':'))
        return pages


def trade_lines():
    lines = []
    trades = trades_page.parse()
    if not any(e[1] == 'buy' for _, entries in trades for e in entries):
        WIKI.problem('no "buy" trades found in the code')
    for profession, entries in trades:
        if not any(e[1] == 'sell' for e in entries):
            WIKI.problem('no "sell" trades found in the code for the %s' % profession)
        # Trades that differ only in the item share a row.
        rows = {}
        for level, kind, name, count, emeralds, extra in sorted(entries, key=lambda e: e[0]):
            if kind == 'sell':
                price, note = emeralds, '50%% more from %s villagers' % ' and '.join(extra) if extra and count > 1 else ''   # half of 1 is rounded down to nothing
            elif kind == 'buy':
                price, note = emeralds, 'Demand: %d per day' % extra
            else:
                price, note = None, 'Some biomes only' if 'Jungle' in name or 'Swamp' in name else ''
            rows.setdefault((level, 'Buys' if kind == 'buy' else 'Sells', count or 1, price, note), []).append(maybe(name))
        lines += ['### ' + profession, '| Level | Trade | Amount | Emeralds | Notes |', '| ---: | --- | ---: | ---: | --- |']
        for (level, verb, count, price, note), names in rows.items():
            lines.append('| %d | %s %s | %d | %s | %s |' % (level, verb, ', '.join(names), count, price or 'As in vanilla', note))
        lines.append('')
    return lines


def maybe(name):
    """A trade's name, linked if the Minecraft Wiki has a page for it."""
    book = re.match(r'(.+) I book$', name)
    if book:
        name = item_name('minecraft:' + book[1].lower().replace(' ', '_'))
        return '[[mc:Enchanted Book]] ([[%s]] I)' % name
    if not name.endswith(' map'):
        name = item_name('minecraft:' + name.lower().replace(' ', '_'))
    WIKI.vanilla_maybe.add(name)
    return '[[mc:%s|%s]]' % (name, name) if key(name) in WIKI.vanilla else name


def quest_lines():
    lines = []
    for level, (name, _) in quests_page.STAGES.items():
        columns = ['Level %d' % v for v in range(level, 6)]
        if not any(q['level'] == level for q in quests_page.parse()):
            WIKI.problem('no level %d quests found in the code' % level)
        lines += ['### Level %d' % level, '| Quest | Type | %s |' % ' | '.join(columns), '| --- | --- |' + ' ---: |' * len(columns)]
        for quest in quests_page.parse():
            if quest['level'] == level:
                label, kind, cells = quests_page.row(quest)
                lines.append('| %s%s | %s | %s |' % (label, ' (%s)' % {'nether': 'Nether', 'end': 'End'}[quest['dimension']] if quest['dimension'] else '', kind, ' | '.join(cells)))
        lines.append('')
    return lines


def level_up_lines():
    lines = ['| Level | Employed villagers with a bed | Completed quests | Raid |', '| ---: | ---: | --- | --- |']
    levels = quests_page.requirements()
    if [row[0] for row in levels] != [2, 3, 4, 5]:
        WIKI.problem('the code doesn\'t list what levels 2 to 5 need')
    for level, villagers, quests, special, dimension, omen, waves in levels:
        lines.append('| %d | %d | %d%s | [[mc:Raid Omen]] %s%s |' % (
            level, villagers, quests, ', including %d %s quests' % (special, dimension.replace('nether', 'Nether').replace('end', 'End')) if dimension else '',
            'I II III IV V'.split()[omen - 1], ', up to %d waves' % waves if waves else ''))
    return lines


def mob_head_lines():
    """Every mob whose head can drop from any kill, grouped by its chance."""
    folder = os.path.join(DATA, 'more_mob_heads', 'loot_table', 'entities')
    rows = {}
    for file in sorted(os.listdir(folder)):
        if not file.endswith('.json'):
            continue
        heads = {}   # (chance, what each level of Looting adds) -> the names of the heads
        gather_heads(json.loads(read(folder, file)), folder, None, heads)
        main = max(heads, key=lambda c: len(heads[c]))
        for chance, names in heads.items():
            # A mob's kinds usually have the same chance. The ones that don't go by their own names.
            own = file == 'creeper.json' or len(heads) > 1 and (chance != main or len(names) <= 2)
            rows.setdefault(chance, []).extend(re.sub(r'^The | (Head|Shell)$', '', n) for n in names) if own else rows.setdefault(chance, []).append(file[:-5].replace('_', ' ').capitalize())
    lines = ['| Chance | Each level of [[Looting]] | Mobs |', '| ---: | ---: | --- |']
    for (chance, bonus), names in sorted(rows.items(), reverse=True):
        lines.append('| %s | %s | %s |' % (percent(chance), '+' + percent(bonus) if bonus else '–', ', '.join(sorted(dict.fromkeys(n[0] + n[1:].lower() for n in names)))))
    return lines


def percent(share):
    return '%g%%' % round(share * 100, 4)


def gather_heads(node, folder, chance, heads):
    if isinstance(node, list):
        for child in node:
            gather_heads(child, folder, chance, heads)
        return
    condition = node.get('condition', {})
    for term in condition.get('terms', [condition]):
        kind = term.get('type', '').removeprefix('minecraft:')
        if kind == 'random_chance':
            chance = (term['chance'], 0)
        elif kind == 'random_chance_with_enchanted_bonus':
            bonus = term['enchanted_chance']
            bonus = bonus if isinstance(bonus, dict) else {'base': bonus, 'per_level_above_first': 0}
            chance = (term['unenchanted_chance'], round(bonus['per_level_above_first'], 6))
            if abs(chance[0] + chance[1] - bonus['base']) > 1e-6 and chance[0] < 1:
                sys.exit('%s: the first level of Looting adds something else than the ones after it' % json.dumps(term))
        elif kind not in ('', 'killed_by_player', 'entity_properties'):
            sys.exit('mob heads: a condition this script doesn\'t know: ' + kind)
    # One entry is picked by weight, so each head only has its share of the chance.
    entries = [e for e in node.get('entries', []) if 'modifier' in e]
    if len(entries) > 1 and not any('condition' in e for e in entries):
        if len({e.get('weight', 1) for e in entries}) > 1:
            sys.exit('mob heads: entries with different weights')
        chance = (chance or (1, 0))
        chance = (chance[0] / len(entries), chance[1] / len(entries))
    if node.get('type', '').endswith('loot_table') and 'value' in node:
        gather_heads(json.loads(read(folder, node['value'].partition('entities/')[2] + '.json')), folder, chance, heads)
    elif 'name' in node and 'modifier' in node:
        for name in re.findall(r'"minecraft:item_name": "([^"]+)"', json.dumps(node['modifier'])):
            heads.setdefault(chance or (1, 0), []).append(name)
    for part in ('pools', 'entries', 'children'):
        gather_heads(node.get(part, []), folder, chance, heads)


def item_name(item):
    if item in NAMES:
        return NAMES[item]
    space, _, path = item.rpartition(':')
    if space == 'superawesomecraft':
        for kind in ('item', 'block'):
            if '%s.%s.%s' % (kind, space, path) in LANG:
                return LANG['%s.%s.%s' % (kind, space, path)]
    path = path.removesuffix('_smithing_template')   # the game only calls these "Smithing Template"
    return ' '.join(w if w in ('of', 'and', 'on', 'the', 'with') else w.capitalize() for w in path.split('_'))


# Names that don't follow from the item's id.
NAMES = {'superawesomecraft:potion_of_teleportation': 'Potion of Teleportation', **{'minecraft:' + k: v for k, v in {
    'comparator': 'Redstone Comparator', 'jack_o_lantern': "Jack o'Lantern", 'leather_chestplate': 'Leather Tunic', 'leather_helmet': 'Leather Cap',
    'leather_leggings': 'Leather Pants', 'map': 'Empty Map', 'potion_awkward': 'Awkward Potion', 'quartz': 'Nether Quartz', 'rabbit_foot': "Rabbit's Foot",
    'redstone': 'Redstone Dust', 'repeater': 'Redstone Repeater', 'slime_ball': 'Slimeball', 'smooth_quartz': 'Smooth Quartz Block', 'tnt': 'TNT',
    'writable_book': 'Book and Quill',
    **{b + '_block': 'Block of ' + b.capitalize() for b in ('amethyst', 'bamboo', 'copper', 'diamond', 'emerald', 'gold', 'iron', 'netherite', 'quartz', 'redstone')},
    **{m: 'Raw ' + m.capitalize() for m in ('beef', 'chicken', 'cod', 'mutton', 'porkchop', 'rabbit', 'salmon')},
}.items()}}
LANG = json.loads(read(ROOT, 'mod', 'src', 'main', 'resources', 'assets', 'superawesomecraft', 'lang', 'en_us.json'))


def icon_path(item):
    return os.path.join(SITE, 'icons', *item.split(':')) + '.png'


def png_width(path):
    with open(path, 'rb') as f:
        return int.from_bytes(f.read(20)[16:20], 'big')


def webp_size(path):
    """A lossy WebP's width and height, which the page needs so nothing jumps while pictures load."""
    with open(path, 'rb') as f:
        head = f.read(30)
    if head[12:16] != b'VP8 ':
        sys.exit('%s has to be a lossy WebP without transparency (use tools/site/pictures.py)' % path)
    return int.from_bytes(head[26:28], 'little') & 0x3FFF, int.from_bytes(head[28:30], 'little') & 0x3FFF


def icons_used():
    WIKI.build()
    return WIKI.icons


def refresh_vanilla():
    """Asks the Minecraft Wiki which of the titles we link to exist and aren't lists of other pages, 50 at a time."""
    WIKI.build()
    titles = sorted(WIKI.vanilla_wanted | WIKI.vanilla_maybe)

    def ask(batch):
        query = urllib.parse.urlencode({'action': 'query', 'format': 'json', 'redirects': 1, 'prop': 'pageprops', 'ppprop': 'disambiguation', 'titles': '|'.join(batch)})
        request = urllib.request.Request('https://minecraft.wiki/api.php?' + query, headers={'User-Agent': 'link-checker/1.0'})
        with urllib.request.urlopen(request, timeout=30) as response:
            answer = json.load(response)['query']
        steps = {s['from']: s['to'] for s in answer.get('normalized', []) + answer.get('redirects', [])}
        missing = {p['title'] for p in answer['pages'].values() if 'missing' in p or 'invalid' in p or 'pageprops' in p}
        found = []
        for title in batch:
            end = title
            while end in steps:
                end = steps[end]
            if end not in missing:
                found.append(title[0].upper() + title[1:])
        return found
    batches = [titles[i:i + 50] for i in range(0, len(titles), 50)]
    with concurrent.futures.ThreadPoolExecutor(3) as pool:
        found = sorted({t for batch in pool.map(ask, batches) for t in batch})
    with open(os.path.join(SITE, 'vanilla.txt'), 'w', encoding='utf-8', newline='\n') as f:
        f.write('\n'.join(found) + '\n')
    print('minecraft.wiki has %d of %d titles' % (len(found), len(titles)))


WIKI = Wiki()


def main():
    global WIKI
    if '--links' in sys.argv:
        refresh_vanilla()
        WIKI = Wiki()
    pages = WIKI.build()
    if WIKI.problems:
        sys.exit('\n'.join(sorted(set(WIKI.problems))) + '\n%d problems' % len(set(WIKI.problems)))
    shutil.rmtree(OUT, ignore_errors=True)
    os.makedirs(OUT)
    for folder in ('icons', 'images'):
        shutil.copytree(os.path.join(SITE, folder), os.path.join(OUT, folder))
    for file in ('style.css', 'script.js', 'header.png', 'stone.png'):
        shutil.copy(os.path.join(SITE, file), OUT)
    for url, text in pages.items():
        with open(os.path.join(OUT, urllib.parse.unquote(url)), 'w', encoding='utf-8', newline='\n') as f:
            f.write(text)
    print('%d pages in %s' % (len(WIKI.pages), os.path.join(OUT, 'index.html')))


if __name__ == '__main__':
    main()
