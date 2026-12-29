package dev.tggamesyt.playertotem;

/** Minecraft's images. The methods to change their pixels are different in almost every version, so the mod uses the memory. */
public interface ImageMemory {
    /** 0 if the image was closed. */
    long playertotem$address();

    int playertotem$width();

    int playertotem$height();
}
