package dev.tggamesyt.playertotem.mixin;

import com.mojang.blaze3d.platform.NativeImage;
import dev.tggamesyt.playertotem.SkinTotem;
import dev.tggamesyt.playertotem.TotemSprite;
import dev.tggamesyt.playertotem.TotemTexture;
import net.minecraft.client.renderer.texture.SpriteContents;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Paints over the totem of undying as soon as the game has read its texture, before anything is made from it. */
@Mixin(SpriteContents.class)
abstract class SpriteContentsMixin implements TotemSprite {
    @Shadow @Final private NativeImage originalImage;
    @Shadow NativeImage[] byMipLevel;

    @Unique private TotemTexture playertotem$totem;

    @Shadow public abstract int width();

    @Shadow public abstract int height();

    @Inject(method = "<init>*", at = @At("TAIL"))
    private void playertotem$paint(CallbackInfo info) {
        // The name itself is of a class that was renamed in 1.21.11. Constructors can call each other
        if (playertotem$totem == null && toString().startsWith("SpriteContents{name=minecraft:item/totem_of_undying,")) {
            playertotem$totem = new TotemTexture(originalImage, width(), height(), SkinTotem.get());
        }
    }

    @Override
    public TotemTexture playertotem$totem() {
        return playertotem$totem;
    }

    @Override
    public Object[] playertotem$images() {
        return byMipLevel;
    }
}
