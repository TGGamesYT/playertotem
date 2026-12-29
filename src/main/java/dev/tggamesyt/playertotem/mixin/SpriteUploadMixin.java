package dev.tggamesyt.playertotem.mixin;

import dev.tggamesyt.playertotem.SpriteUpload;
import java.util.List;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** Since 1.21.11. */
@Mixin(TextureAtlas.class)
abstract class SpriteUploadMixin implements SpriteUpload {
    @Shadow private List<TextureAtlasSprite> sprites;

    @Shadow private void uploadInitialContents() {
    }

    @Override
    public void playertotem$upload(Object sprite) {
        List<TextureAtlasSprite> all = sprites;
        sprites = List.of((TextureAtlasSprite) sprite);
        try {
            uploadInitialContents();
        } finally {
            sprites = all;
        }
    }
}
