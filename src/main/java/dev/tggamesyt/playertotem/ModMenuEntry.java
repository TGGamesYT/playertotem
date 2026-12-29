package dev.tggamesyt.playertotem;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import java.lang.reflect.Proxy;

/** Used by Mod Menu if it is installed. */
public final class ModMenuEntry implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        // Not a lambda, because the names of the game's classes in it depend on the version
        return (ConfigScreenFactory<?>) Proxy.newProxyInstance(ModMenuEntry.class.getClassLoader(), new Class<?>[]{ConfigScreenFactory.class},
                (proxy, method, args) -> SettingsButton.open(args[0]));
    }
}
