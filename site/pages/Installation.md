group: Getting started
icon: superawesomecraft:blueprint
redirects: Installing, Download, Modpack, Hosting a server > Hosting a server

**Super Awesome Craft** is installed as a modpack for *Minecraft: [[Java Edition]]*. Every version is on the [[https://github.com/SuperAwesomeStuff/SuperAwesomeCraft/releases|releases page]] with two downloads:

- `SuperAwesomeCraft-<version>.mrpack` is the modpack, for playing.
- `SuperAwesomeCraft-<version>-server.zip` has everything needed to host a [[server]].

## Playing

1. Install [[https://prismlauncher.org/|Prism Launcher]] or the [[https://modrinth.com/app|Modrinth App]].
2. Download the `.mrpack` from the latest release.
3. In Prism Launcher, select **Add Instance**, then **Import**, and choose the file. In the Modrinth App, select **+**, then **From File**, and choose the file.
4. Launch the new instance. [[Singleplayer]] and [[multiplayer]] both work.

To update, import the new version's `.mrpack` the same way. Worlds and settings have to be copied across from the old instance.

## Hosting a server

1. Install Java 25, for example from [[https://adoptium.net/|Adoptium]].
2. Download the `-server.zip` and unzip it into an empty folder.
3. Read the [[https://aka.ms/MinecraftEULA|Minecraft EULA]]. If you agree to it, open `eula.txt` and change `eula=false` to `eula=true`.
4. Run `start.bat` on Windows, or `start.sh` on macOS or Linux.

The server uses port 25565. `README.txt` in the zip has more details, and [[Server settings]] lists what can be changed.
