package dev.tggamesyt.playertotem;

/** Minecraft's textures of items. */
public interface TotemSprite {
    /** Null if it isn't the totem of undying. */
    TotemTexture playertotem$totem();

    /** The texture, and smaller versions of it for looking at it from far away. All of them are {@link ImageMemory}. */
    Object[] playertotem$images();
}
