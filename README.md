# PlayerTotem

Turns the totem of undying into a small version of you, made from your skin. In your hand, in the inventory, on the
ground and when it saves you.

It looks the same as the ones from https://tggamesyt.dev/totem, but you don't have to do anything: the mod gets your
skin from Mojang while the game starts. Changed your skin? Restart the game. Without internet you get your last one.

Only you see it, and servers don't need the mod.

## Settings

Open them from the list of mods. Forge and NeoForge have one, on Fabric you need
[Mod Menu](https://modrinth.com/mod/modmenu) for it (optional). There you can turn the skin off, or choose another one than
your own. Type or paste one of these, and the preview shows how the totem will look:

- the name or UUID of a Java Edition player
- the link or id of a texture from textures.minecraft.net
- a link to an image of a skin
- the path of an image on your computer, or click **Choose File...**, or drop the file into the window

They are saved in `config/playertotem.json`.

## Versions

One jar for all of them: Minecraft 1.20 and above, on Fabric, Forge and NeoForge. It doesn't need Fabric API.

Older versions of this mod made a resource pack called `player_totem_pack`. It isn't used anymore, so you can delete it.

## Building

You need Java 25.

- `./gradlew build` makes `build/libs/playertotem-<version>.jar`
- `./gradlew runClient` starts the newest Minecraft with the mod

<3
