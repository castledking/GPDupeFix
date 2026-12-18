# GPDupeFix

A small server-side addon for GriefPrevention 16.x that prevents [End portal block duplication](https://github.com/GriefPrevention/GriefPrevention/issues/2684) at claim boundaries.

When an Eye of Ender would complete a portal, GPDupeFix asks GriefPrevention whether the player can build at each of the nine blocks in the opening. If GP denies any of them, the addon stops the interaction before Minecraft changes the blocks. The player sees GP's denial message and keeps the eye.

GP still checks the clicked frame. Incomplete rings, incorrectly oriented frames and portals the player has permission to open are left alone.

## Installation

1. Install a GriefPrevention 16.x build compatible with your server.
2. Download [GPDupeFix.jar](https://github.com/castledking/GPDupeFix/releases/latest/download/GPDupeFix.jar) and place it beside GriefPrevention in the server's `plugins` folder.
3. Restart the server and check that GPDupeFix enabled after GriefPrevention.

No configuration, commands or additional permissions are needed. Keep your server software updated. This addon only addresses GP's checks when an End portal opens. It cannot recover previously duplicated items.

**GriefPrevention3D 19.3.1 and newer already include equivalent protection.** You don't need this addon on those servers.

## Verification

| Server tested | GriefPrevention |
| --- | --- |
| Sugarcane 26.2 build 13 (Paper fork) | 16.18.7 |
| Sugarcane 26.3 build 13 (Paper fork) | 16.18.8 |

On both servers a test plugin invoked the registered listener with a simulated player, real portal frame blocks and GP claims. It verified denial at a partially claimed opening and allowed activation in the wilderness and with Build Trust. These checks did not use a connected Minecraft client.

## Building

Run `mvn clean verify` with JDK 21 and Maven 3.9 or newer. The versioned addon JAR is in `target/`. Spigot and GriefPrevention are provided by the server.

Authors — castledking and RoboMWM. Licensed under [GPL-3.0-or-later](LICENSE).
