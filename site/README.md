# The wiki

The player-facing wiki, in the style of the [Minecraft Wiki](https://minecraft.wiki/). It is published at <https://superawesomestuff.github.io/SuperAwesomeCraft/>.

```sh
python -I tools/site/build.py                          # builds site/out; open site/out/index.html
python -I tools/site/build.py --links                  # after linking to a new Minecraft Wiki article
uv run --with pillow python tools/site/icons.py        # after using a new item icon
uv run --with pillow python tools/site/pictures.py shot.png name [left,top,right,bottom]   # adds site/images/name.webp
```

The build fails and lists every problem if a link, heading, recipe, icon or picture is missing, or if a picture isn't used. Every pull request runs it.

`gh workflow run site.yml` publishes `master`. The `release` skill does this, so the wiki always matches the build people can download. Run it between releases only to fix a page, and only if `master` has no unreleased change that a page describes.

## What goes in

- **Only what is in the build.** Nothing planned, considered or retired, not even as a mention. Those belong in `docs/`.
- **Only what a player or server owner can use.** Reasons, playtest results and notes for developers belong in `docs/`.
- **What the mod adds or changes.** For everything else, link to the Minecraft Wiki.
- No player names, and nothing from `docs/private/`.

## Style

Write like the Minecraft Wiki:

- The first sentence says what the thing is, with its name in bold: "A **crate** is a container with 9 slots…"
- Third person and present tense: "the player", not "you". Only [Installation](pages/Installation.md) gives instructions.
- Sections in the usual order: Obtaining, Usage, then details. Sentence-case headings.
- American spelling. Item and block names in lowercase in a sentence, except for the mod's own proper names, as in the game.
- Exact numbers instead of "faster" or "more", with vanilla's number beside ours if it changed. If something is calculated, give the formula from the code with `{{formula}}`, and an example or a table if it isn't obvious.
- A picture on every article that has something to show.
- No version history.

## A page

A page is `site/pages/<Title>.md`. It starts with its fields:

```
group: Blocks
icon: superawesomecraft:crate
redirects: Crates, Boxes > Usage
```

`group` is a sidebar group and `icon` is an item id. `redirects` are other names for links and search. `Boxes > Usage` leads to the heading "Usage".

| Markup | Gives |
| --- | --- |
| `[[Crate]]`, `[[Crate]]s`, `[[Crate\|text]]`, `[[Crate#Usage\|text]]` | A link to our page or redirect if there is one, or to the Minecraft Wiki |
| `[[mc:Beacon]]` | A link to the Minecraft Wiki even though we have a page with that name |
| `[[https://example.com\|text]]` | Any other link |
| `{{icon minecraft:redstone}}` | A small item icon |
| `{{about text}}` | A note at the top, such as where vanilla's article is |
| `{{picture file.webp\|caption}}` | A picture on the right. `{{picture file.webp\|wide\|caption}}` puts it in the page |
| `{{crafting crate minecraft:bell}}` | Recipes, read from the mod's files |
| `{{brewing base ingredient result}}` | A brewing recipe |
| `{{trades}}`, `{{quests}}`, `{{level-ups}}`, `{{mob-heads}}` | Tables read from the mod's code and data |

An infobox is a block of its own. `;;` starts a new line in a value:

```
{{infobox
icon: superawesomecraft:crate
Hardness: 2
}}
```

A formula is a block too, with one formula on each line. `{a / b}` is a fraction and `x^(2)` a power. A note explains ⌊ ⌋ and ⌈ ⌉ under formulas that use them:

```
{{formula
working levels = min(total levels, ⌊{power / 100}⌋ + 1)
}}
```

Bold, italics, code, lists, tables and headings (`##` to `####`) are ordinary Markdown.

## Pictures

`tools/clienttest.sh wiki` takes most of them. Add a set for a new one to `WikiScenes`. Other client tests' screenshots work too. `icons.py` draws the item icons from the game's own files, which it finds in Gradle's cache after `./gradlew build`.
