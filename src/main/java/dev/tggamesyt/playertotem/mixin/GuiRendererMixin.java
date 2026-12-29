package dev.tggamesyt.playertotem.mixin;

import dev.tggamesyt.playertotem.TotemTexture;
import net.minecraft.client.gui.render.GuiRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Since 1.21.6, menus draw an item once and then use a picture of it. */
@Mixin(GuiRenderer.class)
abstract class GuiRendererMixin {
    @Shadow private void invalidateItemAtlas() {
    }

    @Inject(method = {"prepareItemElements", "method_70892"}, at = @At("HEAD"))
    private void playertotem$clearIcons(CallbackInfo info) {
        if (TotemTexture.clearIcons()) invalidateItemAtlas();
    }
}
