package dev.tggamesyt.playertotem.mixin;

import com.mojang.blaze3d.platform.NativeImage;
import dev.tggamesyt.playertotem.ImageMemory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(NativeImage.class)
abstract class NativeImageMixin implements ImageMemory {
    @Shadow private long pixels;

    @Shadow public abstract int getWidth();

    @Shadow public abstract int getHeight();

    @Override
    public long playertotem$address() {
        return pixels;
    }

    @Override
    public int playertotem$width() {
        return getWidth();
    }

    @Override
    public int playertotem$height() {
        return getHeight();
    }
}
