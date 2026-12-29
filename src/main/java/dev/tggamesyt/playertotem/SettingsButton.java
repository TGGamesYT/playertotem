package dev.tggamesyt.playertotem;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Proxy;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * Connects the settings with the lists of mods: Mod Menu's on Fabric (see {@link ModMenuEntry}), and the ones that Forge and NeoForge have.
 * Their classes are looked up by name, because they have moved a few times and are only there on one mod loader.
 */
public final class SettingsButton {
    /** Makes the settings screen for the screen before it. */
    private static Function<Object, Object> screen;

    private SettingsButton() {}

    static Object open(Object parent) {
        return screen.apply(parent);
    }

    public static synchronized void register(Function<Object, Object> newScreen) {
        if (screen != null) return;
        screen = newScreen;
        try {
            if (exists("net.minecraftforge.fml.ModList")) {
                registerRecord("net.minecraftforge", "net.minecraftforge.client.ConfigScreenHandler$ConfigScreenFactory");
            } else if (exists("net.neoforged.neoforge.client.gui.IConfigScreenFactory")) { // since 1.20.5
                Class<?> type = Class.forName("net.neoforged.neoforge.client.gui.IConfigScreenFactory");
                Object factory = Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type},
                        (proxy, method, args) -> method.getName().equals("createScreen") ? open(args[1])
                                : method.getName().equals("equals") ? (Object) (proxy == args[0])
                                : method.getName().equals("hashCode") ? (Object) 0 : "PlayerTotem");
                register("net.neoforged", type, factory);
            } else if (exists("net.neoforged.fml.ModList")) {
                registerRecord("net.neoforged", "net.neoforged.neoforge.client.ConfigScreenHandler$ConfigScreenFactory");
            }
        } catch (ReflectiveOperationException e) {
            org.slf4j.LoggerFactory.getLogger("PlayerTotem").warn("The settings can't be opened from the list of mods", e);
        }
    }

    static boolean exists(String name) {
        try {
            Class.forName(name, false, SettingsButton.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    private static void registerRecord(String loader, String name) throws ReflectiveOperationException {
        Class<?> type = Class.forName(name);
        BiFunction<Object, Object, Object> factory = (minecraft, parent) -> open(parent);
        register(loader, type, type.getConstructor(BiFunction.class).newInstance(factory));
    }

    private static void register(String loader, Class<?> type, Object factory) throws ReflectiveOperationException {
        Class<?> modList = Class.forName(loader + ".fml.ModList");
        Method getMod = modList.getMethod("getModContainerById", String.class);
        Object mods = Modifier.isStatic(getMod.getModifiers()) ? null : modList.getMethod("get").invoke(null);
        Object mod = ((Optional<?>) getMod.invoke(mods, "playertotem")).orElseThrow();
        Class.forName(loader + ".fml.ModContainer").getMethod("registerExtensionPoint", Class.class, java.util.function.Supplier.class)
                .invoke(mod, type, (java.util.function.Supplier<?>) () -> factory);
    }
}
