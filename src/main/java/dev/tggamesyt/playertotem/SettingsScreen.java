package dev.tggamesyt.playertotem;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.narration.NarrationTrigger;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Whether and with which skin the totem is replaced, and how it will look. */
public final class SettingsScreen extends Screen {
    private static final int WIDTH = 300, HEIGHT = 226;
    /** The size of one of the totem's pixels in the preview. */
    private static final int PIXEL = 5;

    private final Screen parent;
    private boolean enabled = SkinTotem.settings().enabled;
    private String skin = SkinTotem.settings().skin;
    private EditBox box;

    /** When the skin was last typed, or 0 if the preview is up to date. */
    private long changed = 1;
    /** Counts the previews, so that a slow one doesn't replace a newer one. */
    private volatile int request;
    private volatile BufferedImage preview;
    private volatile String message = "";
    /** Set by the file chooser. */
    private volatile String chosen;

    public SettingsScreen(Screen parent) {
        super(Component.literal("PlayerTotem"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int left = (width - WIDTH) / 2 + 10, top = (height - HEIGHT) / 2, inside = WIDTH - 20;
        addRenderableWidget(new Contents());
        addRenderableWidget(Button.builder(title(), button -> {
            enabled = !enabled;
            button.setMessage(title());
            changed = 1;
        }).bounds(left, top + 20, inside, 20).build());
        box = new EditBox(font, left, top + 58, inside - 94, 20, Component.literal("Skin"));
        box.setMaxLength(1024);
        box.setValue(skin);
        box.setResponder(text -> {
            String typed = text.strip().replaceAll("^\"|\"$", ""); // Windows copies paths with quotes
            if (typed.equals(skin)) return;
            skin = typed;
            changed = System.currentTimeMillis();
        });
        addRenderableWidget(box);
        addRenderableWidget(Button.builder(Component.literal("Choose File..."), button -> FileChooser.open(file -> chosen = file))
                .bounds(left + inside - 90, top + 58, 90, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Done"), button -> {
            if (enabled != SkinTotem.settings().enabled || !skin.equals(SkinTotem.settings().skin)) SkinTotem.apply(enabled, skin);
            onClose();
        }).bounds(left, top + HEIGHT - 28, inside / 2 - 2, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Cancel"), button -> onClose())
                .bounds(left + inside / 2 + 2, top + HEIGHT - 28, inside / 2 - 2, 20).build());
    }

    private Component title() {
        return Component.literal(enabled ? "Totem of Undying: Skin" : "Totem of Undying: Normal");
    }

    /** Files can also be dropped into the window. */
    @Override
    public void onFilesDrop(List<Path> files) {
        chosen = files.get(0).toString();
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreenAndShow(parent);
    }

    private void update() {
        if (chosen != null) {
            box.setValue(chosen);
            chosen = null;
        }
        if (changed == 0 || System.currentTimeMillis() - changed < 500) return;
        changed = 0;
        int number = ++request;
        if (!enabled) {
            preview = SkinTotem.texture("item/totem_of_undying");
            message = "The totem isn't changed";
            return;
        }
        String wanted = skin;
        message = "Loading...";
        CompletableFuture.runAsync(() -> {
            BufferedImage totem = null;
            String result = wanted.isEmpty() ? "Your own skin" : "";
            try {
                totem = SkinTotem.load(wanted);
            } catch (IOException e) {
                result = e.getMessage();
            }
            if (number != request) return;
            preview = totem;
            message = result;
        });
    }

    private void draw(GuiGraphicsExtractor graphics) {
        update();
        int left = (width - WIDTH) / 2, top = (height - HEIGHT) / 2, middle = width / 2;
        graphics.fill(left, top, left + WIDTH, top + HEIGHT, 0xD0101010);
        graphics.centeredText(font, "PlayerTotem", middle, top + 7, 0xFFFFFFFF);
        graphics.centeredText(font, "Name, UUID, texture, link or file. Empty: your own", middle, top + 46, 0xFFA0A0A0);
        BufferedImage totem = preview;
        int x = middle - 8 * PIXEL, y = top + 84;
        graphics.fill(x - 4, y - 2, x + 16 * PIXEL + 4, y + 16 * PIXEL + 2, 0xFF303030);
        for (int i = 0; totem != null && i < 256; i++) {
            int pixelX = x + i % 16 * PIXEL, pixelY = y + i / 16 * PIXEL;
            graphics.fill(pixelX, pixelY, pixelX + PIXEL, pixelY + PIXEL, totem.getRGB(i % 16, i / 16));
        }
        graphics.centeredText(font, message, middle, top + 176, 0xFFFFFFFF);
    }

    /** Everything that isn't a button. */
    private final class Contents implements GuiEventListener, Renderable, NarratableEntry {
        @Override
        public void extractRenderState(GuiGraphicsExtractor graphics) {
            draw(graphics);
        }

        /** The same method before 26.4. */
        public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float ticks) {
            draw(graphics);
        }

        @Override
        public void setFocused(boolean focused) {
        }

        @Override
        public boolean isFocused() {
            return false;
        }

        @Override
        public NarrationPriority narrationPriority(NarrationTrigger trigger) {
            return NarrationPriority.NONE;
        }

        /** The same method before 26.4. */
        public NarrationPriority narrationPriority() {
            return NarrationPriority.NONE;
        }

        @Override
        public void updateNarration(NarrationElementOutput output) {
        }
    }
}
