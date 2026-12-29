package dev.tggamesyt.playertotem;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.spongepowered.asm.service.MixinService;

/** Picks the copy of the mod with the names that the mod loader uses for Minecraft's code, see build.gradle. */
public class MixinSelector implements IMixinConfigPlugin {
    @Override
    public List<String> getMixins() {
        ClassNode image = find("com.mojang.blaze3d.platform.NativeImage");
        String names;
        if (find("net.minecraft.class_1011") != null) names = "fabric.";
        else if (image == null) return List.of(); // a dedicated server
        else if (image.methods.stream().noneMatch(method -> method.name.equals("getWidth"))) names = "forge.";
        else if (find("net.minecraft.client.gui.GuiGraphicsExtractor") == null) names = "before26.";
        else names = "";
        List<String> mixins = new ArrayList<>(List.of(names + "NativeImageMixin", names + "SpriteContentsMixin", names + "TextureAtlasMixin"));
        // These are for things that Minecraft only does since 1.21.11 and 1.21.6
        if (has(names.equals("fabric.") ? "net.minecraft.class_1059" : "net.minecraft.client.renderer.texture.TextureAtlas",
                "uploadInitialContents", "method_76314")) mixins.add(names + "SpriteUploadMixin");
        if (has(names.equals("fabric.") ? "net.minecraft.class_11228" : "net.minecraft.client.gui.render.GuiRenderer",
                "invalidateItemAtlas", "method_70896")) mixins.add(names + "GuiRendererMixin");
        return mixins;
    }

    private static boolean has(String name, String... methods) {
        ClassNode found = find(name);
        return found != null && found.methods.stream().anyMatch(method -> List.of(methods).contains(method.name));
    }

    private static ClassNode find(String name) {
        try {
            // Doesn't load the class, which would be too early for mixins
            return MixinService.getService().getBytecodeProvider().getClassNode(name);
        } catch (ClassNotFoundException | IOException e) {
            return null;
        }
    }

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return true;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}
