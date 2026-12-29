package dev.tggamesyt.playertotem;

import java.awt.image.BufferedImage;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import org.lwjgl.system.MemoryUtil;

/** The texture of the totem of undying. It can be painted again while the game is running, without loading all textures. */
public final class TotemTexture {
    private static final Set<TotemTexture> ALL = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));
    /** What to paint, or null for the normal totem. */
    private static volatile BufferedImage totem;
    /** Whether a texture has to be painted again. */
    private static volatile boolean changed;
    /** Whether the game has pictures of items for its menus that are out of date. It does that since 1.21.6. */
    private static volatile boolean iconsOutdated;

    /** The normal totem. */
    private final int[] original;
    private final int width, height, frameWidth, frameHeight;

    /** Resource packs can make it larger than 16x16 or animated, with frames below each other. */
    public TotemTexture(Object image, int frameWidth, int frameHeight, BufferedImage newTotem) {
        ImageMemory memory = (ImageMemory) image;
        width = memory.playertotem$width();
        height = memory.playertotem$height();
        this.frameWidth = frameWidth;
        this.frameHeight = frameHeight;
        original = new int[width * height];
        for (int i = 0; i < original.length; i++) original[i] = MemoryUtil.memGetInt(memory.playertotem$address() + i * 4L);
        totem = newTotem;
        paint(memory);
        ALL.add(this);
    }

    /** @return whether all textures have to be loaded again, because the game also makes the shape of the item from the texture */
    public static boolean change(BufferedImage newTotem) {
        boolean reload = false;
        synchronized (ALL) {
            for (TotemTexture texture : ALL) reload |= !texture.hasSameShape(totem, newTotem);
        }
        totem = newTotem;
        changed = !reload;
        return reload;
    }

    /** Called often while the game is running, when it is the time to change a large texture that has these sprites. */
    public static void update(Object atlas, Iterable<?> sprites, java.util.function.Function<Object, Object> contents) throws ReflectiveOperationException {
        if (!changed) return;
        for (Object sprite : sprites) {
            if (!(contents.apply(sprite) instanceof TotemSprite texture) || texture.playertotem$totem() == null) continue;
            changed = false;
            texture.playertotem$totem().paint(texture.playertotem$images());
            upload(atlas, sprite);
            iconsOutdated = true;
            return;
        }
    }

    public static boolean clearIcons() {
        boolean clear = iconsOutdated;
        iconsOutdated = false;
        return clear;
    }

    private static void upload(Object atlas, Object sprite) throws ReflectiveOperationException {
        if (atlas instanceof SpriteUpload upload) {
            upload.playertotem$upload(sprite);
            return;
        }
        for (Method method : sprite.getClass().getMethods()) {
            if (!Set.of("uploadFirstFrame", "method_4584", "m_118416_").contains(method.getName())) continue;
            if (method.getParameterCount() == 0) { // before 1.21.5
                method.invoke(sprite);
                return;
            }
            for (Method getter : atlas.getClass().getMethods()) {
                if (getter.getParameterCount() == 0 && getter.getReturnType() == method.getParameterTypes()[0]) {
                    method.invoke(sprite, getter.invoke(atlas));
                    return;
                }
            }
        }
        throw new NoSuchMethodException("uploadFirstFrame");
    }

    private void paint(Object... images) {
        long larger = 0;
        for (int level = 0; level < images.length; level++) {
            ImageMemory image = (ImageMemory) images[level];
            long address = image.playertotem$address();
            if (address == 0) return;
            int width = this.width >> level, height = this.height >> level;
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    long pixel = address + (x + (long) y * width) * 4;
                    int color = level == 0 ? color(totem, x, y) : average(larger + (x + y * width * 2L) * 8, width * 8L, MemoryUtil.memGetInt(pixel));
                    MemoryUtil.memPutInt(pixel, color);
                }
            }
            larger = address;
        }
    }

    /** The color of a pixel of the texture, as Minecraft saves it. */
    private int color(BufferedImage totem, int x, int y) {
        if (totem == null) return original[x + y * width];
        int argb = totem.getRGB(x % frameWidth * 16 / frameWidth, y % frameHeight * 16 / frameHeight);
        return argb & 0xFF00FF00 | (argb & 0xFF) << 16 | argb >> 16 & 0xFF;
    }

    /** The average of the 2x2 pixels at an address, without the see-through ones. The shape stays as it was. */
    private static int average(long address, long row, int before) {
        int[] pixels = {MemoryUtil.memGetInt(address), MemoryUtil.memGetInt(address + 4), MemoryUtil.memGetInt(address + row), MemoryUtil.memGetInt(address + row + 4)};
        int color = before & 0xFF000000;
        for (int shift = 0; shift < 24; shift += 8) {
            int sum = 0, count = 0;
            for (int pixel : pixels) {
                if (pixel >>> 24 == 0) continue;
                sum += pixel >> shift & 0xFF;
                count++;
            }
            if (count > 0) color |= sum / count << shift;
        }
        return color;
    }

    private boolean hasSameShape(BufferedImage one, BufferedImage other) {
        for (int i = 0; i < original.length; i++) {
            int x = i % width, y = i / width;
            if ((color(one, x, y) >>> 24 == 0) != (color(other, x, y) >>> 24 == 0)) return false;
        }
        return true;
    }
}
