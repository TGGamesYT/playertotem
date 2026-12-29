package dev.tggamesyt.playertotem.mixin;

import dev.tggamesyt.playertotem.SkinTotem;
import dev.tggamesyt.playertotem.TotemTexture;
import java.util.Map;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Changes the totem at the same time as the game changes its animated textures. */
@Mixin(TextureAtlas.class)
abstract class TextureAtlasMixin {
    @Shadow private Map<?, TextureAtlasSprite> texturesByName;

    @Inject(method = {"cycleAnimationFrames", "method_4612", "m_118270_"}, at = @At("TAIL"))
    private void playertotem$update(CallbackInfo info) {
        try {
            TotemTexture.update(this, texturesByName.values(), sprite -> ((TextureAtlasSprite) sprite).contents());
        } catch (ReflectiveOperationException e) {
            SkinTotem.reload(e);
        }
    }
}
