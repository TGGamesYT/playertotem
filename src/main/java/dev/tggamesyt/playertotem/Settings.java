package dev.tggamesyt.playertotem;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

/** What is saved in config/playertotem.json. */
public final class Settings {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    public boolean enabled = true;
    /** Empty for the player's own skin, for the rest see {@link SkinTotem#load}. */
    public String skin = "";

    private Settings() {}

    public Settings(boolean enabled, String skin) {
        this.enabled = enabled;
        this.skin = skin;
    }

    public static Settings read(File file) {
        try {
            Settings settings = GSON.fromJson(Files.readString(file.toPath()), Settings.class);
            if (settings != null && settings.skin != null) return settings;
        } catch (IOException | JsonParseException e) {
            // there is none yet, or it can't be read
        }
        return new Settings();
    }

    public void write(File file) throws IOException {
        Files.createDirectories(file.toPath().getParent());
        Files.writeString(file.toPath(), GSON.toJson(this));
    }
}
