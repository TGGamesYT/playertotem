package dev.tggamesyt.playertotem;

import java.awt.image.BufferedImage;

/** Draws a totem from a skin. */
public final class TotemDrawing {
    private TotemDrawing() {}

    /** Skins that didn't come from an account don't say how wide their arms are. Slim ones have unused pixels instead. */
    public static boolean looksSlim(BufferedImage skin) {
        return skin.getHeight() > 32 && !hasPixels(skin, 54, 20, 2, 12);
    }

    /** Draws the front of the skin in the shape of a totem, the same way as https://tggamesyt.dev/totem. */
    public static BufferedImage draw(BufferedImage skin, boolean slim) {
        BufferedImage out = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        // Skins with a height of 32 have no second layer apart from the hat, and only one arm and leg
        boolean full = skin.getHeight() > 32;
        boolean leftLimbs = full && hasPixels(skin, 20, 52, 4, 12);

        // The head and its hat
        copy(skin, out, 8, 8, 8, 8, 4, 1, false);
        if (full || !isOpaque(skin, 40, 8, 8, 8)) copy(skin, out, 40, 8, 8, 8, 4, 1, true);
        out.setRGB(4, 1, 0);
        out.setRGB(11, 1, 0);

        // First the skin itself, then the second layer: jacket, sleeves and trousers
        for (int layer = 0; layer < (full ? 2 : 1); layer++) {
            boolean over = layer == 1;
            int down = layer * 16;
            // Body
            copy(skin, out, 20, 21 + down, 8, 1, 4, 9, over);
            copy(skin, out, 20, 23 + down, 8, 1, 4, 10, over);
            copy(skin, out, 20, 29 + down, 8, 1, 4, 11, over);
            copy(skin, out, 20, 31 + down, 8, 1, 4, 12, over);
            // Right leg and arm, which are on the left side of the totem
            copy(skin, out, 5, 20 + down, 3, 2, 5, 13, over);
            copy(skin, out, 6, 31 + down, 2, 1, 6, 15, over);
            for (int i = 0; i < 3; i++) {
                copy(skin, out, 44 + i, 20 + down, 1, 1, 3, 8 + i, over);
                copy(skin, out, 44 + i, 21 + down, 1, 1, 2, 8 + i, over);
            }
            copy(skin, out, 44, 31 + down, 1, 1, 1, 8, over);
            copy(skin, out, 45, 31 + down, 1, 1, 1, 9, over);
            // Left leg and arm
            if (leftLimbs) {
                int leg = over ? 4 : 20;
                copy(skin, out, leg, 52, 3, 2, 8, 13, over);
                copy(skin, out, leg, 63, 2, 1, 8, 15, over);
                int arm = 36 + down;
                int outside = arm + (slim ? 2 : 3); // slim arms are only 3 pixels wide
                for (int i = 0; i < 3; i++) {
                    copy(skin, out, outside - i, 52, 1, 1, 12, 8 + i, over);
                    copy(skin, out, outside - i, 53, 1, 1, 13, 8 + i, over);
                }
                copy(skin, out, arm + 1, 63, 1, 1, 14, 8, over);
                copy(skin, out, arm + 2, 63, 1, 1, 14, 9, over);
            } else if (!over) {
                copy(skin, out, 7, 20, 3, 2, 8, 13, false);
                copy(skin, out, 7, 31, 2, 1, 8, 15, false);
                for (int i = 0; i < 3; i++) {
                    copy(skin, out, 44 + i, 20, 1, 1, 12, 8 + i, false);
                    copy(skin, out, 44 + i, 21, 1, 1, 13, 8 + i, false);
                }
                copy(skin, out, 46, 31, 1, 1, 14, 8, false);
                copy(skin, out, 45, 31, 1, 1, 14, 9, false);
            }
        }
        return out;
    }

    /** Copies a part of the skin. The second layer goes over what's already there, the first one is never see-through. */
    private static void copy(BufferedImage skin, BufferedImage out, int fromX, int fromY, int width, int height, int toX, int toY, boolean over) {
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int color = skin.getRGB(fromX + x, fromY + y);
                out.setRGB(toX + x, toY + y, over ? mix(out.getRGB(toX + x, toY + y), color) : color | 0xFF000000);
            }
        }
    }

    private static int mix(int below, int above) {
        int alpha = above >>> 24;
        int color = 0xFF;
        for (int shift = 16; shift >= 0; shift -= 8) {
            color = color << 8 | ((above >> shift & 0xFF) * alpha + (below >> shift & 0xFF) * (255 - alpha)) / 255;
        }
        return color;
    }

    private static boolean hasPixels(BufferedImage skin, int x, int y, int width, int height) {
        for (int color : skin.getRGB(x, y, width, height, null, 0, width)) {
            if (color >>> 24 != 0) return true;
        }
        return false;
    }

    private static boolean isOpaque(BufferedImage skin, int x, int y, int width, int height) {
        for (int color : skin.getRGB(x, y, width, height, null, 0, width)) {
            if (color >>> 24 != 255) return false;
        }
        return true;
    }
}
