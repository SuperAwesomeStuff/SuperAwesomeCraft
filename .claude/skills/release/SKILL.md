---
name: release
description: Publish a GitHub release of the modpack with the client .mrpack and a ready-to-run server zip.
disable-model-invocation: true
---

# Release

Publishes `v<version>` on GitHub with two assets built by `tools/release.sh`: the client modpack (`SuperAwesomeCraft-<version>.mrpack`) and the server (`SuperAwesomeCraft-<version>-server.zip`). The version is `version=` in `mod/gradle.properties`. Running this skill is the user's go-ahead to publish; the repo and its releases are public.

## Steps

1. **Check the ground.** On `master`, working tree clean, `master` pushed (`git status -sb` shows no ahead/behind after `git fetch`). The tag `v<version>` doesn't exist locally or on GitHub (`gh release view v<version>` fails). If the tag exists, stop and ask the user whether to bump the version. Done when all four hold.
2. **Test.** `cd mod && ./gradlew runGametest` prints "All N required tests passed". A failure stops the release; report it with the output.
3. **Build.** `bash tools/release.sh`. Done when it prints both paths and the zip lists `fabric-server-launch.jar`, `start.sh`, `start.bat`, `eula.txt` (`eula=false`), `README.txt` and every mod in `mods/`.
4. **Write the notes.** Read `git log <previous tag>..HEAD` (or the whole history for the first release) and the matching docs and wiki pages. Write plain-language, player-facing notes:
   - a one-line summary of the build;
   - **What's new** and **What changed**, grouped by system (Enchanting, Durability, …), each item one line;
   - **Installing**: import the `.mrpack` into Prism Launcher or the Modrinth App; for a server, unzip, set `eula=true`, run `start.bat` or `start.sh` (Java 25); link the wiki page [Installation](https://superawesomestuff.github.io/SuperAwesomeCraft/Installation.html);
   - **Settings changes**, only if a config option changed since the previous tag. Check with `git diff <previous tag>..HEAD -- 'mod/src/main/java/**/*Config.java' mod/src/main/java/com/superawesomestuff/craft/enchanting/EnchantingRecipes.java`. A change means a default value, an option added, renamed or removed, or a new settings file. For each, one line: the file under `config/superawesomecraft/`, what changed, and what a server owner updating should do (nothing, because `villages.json` migrates itself or a missing option takes its default; edit the value; or delete the file to get the new defaults). If nothing changed, leave the section out entirely: no "your config can stay" line.
   - a last line: `Thanks to the mods and games this builds on: [Credits](https://superawesomestuff.github.io/SuperAwesomeCraft/Credits.html).`

   If the log adds behaviour adapted from another project, or an idea taken from one, it must already be in `CREDITS.md` (adapted behaviour also in `mod/src/main/resources/credits.txt`); if not, stop and add it before publishing.

   Player names and anything from `docs/private/` stay out: the notes are public. Done when every player-visible change in the log appears in the notes.
5. **Publish.** `gh release create v<version> --target master --title "Super Awesome Craft <version>" --notes-file <notes> <mrpack> <server zip>`. Done when `gh release view v<version> --json assets` lists both assets.
6. **Publish the wiki.** `gh workflow run site.yml`, so it describes this version. Done when the run succeeds (`gh run list --workflow site.yml --event workflow_dispatch --limit 1`) and the sidebar of <https://superawesomestuff.github.io/SuperAwesomeCraft/> shows the new version.
7. **Report** the release URL, the two asset names and the wiki to the user.
