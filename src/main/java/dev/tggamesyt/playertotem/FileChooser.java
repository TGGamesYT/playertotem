package dev.tggamesyt.playertotem;

import java.util.function.Consumer;
import org.lwjgl.PointerBuffer;
import org.lwjgl.sdl.SDLDialog;
import org.lwjgl.sdl.SDL_DialogFileCallback;
import org.lwjgl.sdl.SDL_DialogFileFilter;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.util.tinyfd.TinyFileDialogs;

/** The system's window to choose a file. Minecraft comes with SDL since 26.3 and with TinyFD before that. */
public final class FileChooser {
    private static final boolean HAS_SDL = SettingsButton.exists("org.lwjgl.sdl.SDLDialog");

    private FileChooser() {}

    /** @param chosen gets the path, on any thread */
    public static void open(Consumer<String> chosen) {
        if (HAS_SDL) Sdl.open(chosen);
        else new Thread(() -> TinyFd.open(chosen), "PlayerTotem file chooser").start(); // it waits for the window to be closed
    }

    private static final class Sdl {
        /** Used by SDL until the window is closed, so they are never freed. */
        private static SDL_DialogFileFilter.Buffer filter;
        private static SDL_DialogFileCallback callback;
        private static volatile Consumer<String> receiver;

        static void open(Consumer<String> chosen) {
            receiver = chosen;
            if (callback == null) {
                filter = SDL_DialogFileFilter.calloc(1);
                filter.get(0).set(MemoryUtil.memUTF8("PNG"), MemoryUtil.memUTF8("png"));
                callback = SDL_DialogFileCallback.create((data, files, index) -> {
                    long file = files == 0 ? 0 : MemoryUtil.memGetAddress(files); // none if it was cancelled
                    if (file != 0) receiver.accept(MemoryUtil.memUTF8(file));
                });
            }
            SDLDialog.SDL_ShowOpenFileDialog(callback, 0, 0, filter, (CharSequence) null, false);
        }
    }

    private static final class TinyFd {
        static void open(Consumer<String> chosen) {
            try (MemoryStack stack = MemoryStack.stackPush()) {
                PointerBuffer filter = stack.pointers(stack.UTF8("*.png"));
                String file = TinyFileDialogs.tinyfd_openFileDialog("Choose a skin", null, filter, "PNG", false);
                if (file != null) chosen.accept(file);
            }
        }
    }
}
