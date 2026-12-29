package dev.tggamesyt.playertotem;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URL;
import java.net.URLConnection;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Gets the skin and draws the totem from it. */
public final class SkinTotem {
    private static final Logger LOGGER = LoggerFactory.getLogger("PlayerTotem");
    /** The skins of players who haven't chosen one, in the game's order: first all the slim ones, then the wide ones. */
    private static final String[] DEFAULT_SKINS = {"alex", "ari", "efe", "kai", "makena", "noor", "steve", "sunny", "zuri"};
    private static final int MAX_BYTES = 4 << 20;

    private static volatile Settings settings;
    private static BufferedImage totem;

    private SkinTotem() {}

    static Settings settings() {
        Settings current = settings;
        if (current == null) settings = current = Settings.read(config("playertotem.json"));
        return current;
    }

    /** Saves the settings and changes the totem. */
    static void apply(boolean enabled, String skin) {
        settings = new Settings(enabled, skin);
        try {
            settings.write(config("playertotem.json"));
        } catch (IOException e) {
            LOGGER.warn("Could not save the settings: {}", e.toString());
        }
        CompletableFuture.runAsync(() -> {
            synchronized (SkinTotem.class) {
                totem = null;
                if (TotemTexture.change(get())) ((Executor) Minecraft.getInstance()).execute(() -> Minecraft.getInstance().reloadResourcePacks());
            }
        }).exceptionally(e -> {
            LOGGER.warn("Could not change the totem", e);
            return null;
        });
    }

    /** Loads all textures again, if the one of the totem alone can't be changed. */
    public static void reload(Exception reason) {
        LOGGER.warn("Could not change only the totem", reason);
        Minecraft.getInstance().reloadResourcePacks();
    }

    /** The totem, or null if it shouldn't be changed. The first time is while the game shows its loading screen. */
    public static synchronized BufferedImage get() {
        SettingsButton.register(parent -> new SettingsScreen((Screen) parent));
        if (!settings().enabled) return null;
        if (totem != null) return totem;
        String chosen = settings().skin;
        for (String skin : chosen.isEmpty() ? List.of("") : List.of(chosen, "")) {
            // the last totem, for playing without internet
            UUID id = skin.isEmpty() ? player() : UUID.nameUUIDFromBytes(skin.getBytes(StandardCharsets.UTF_8));
            File saved = config("playertotem/" + id + ".png");
            try {
                totem = load(skin);
                saved.getParentFile().mkdirs();
                ImageIO.write(totem, "png", saved);
            } catch (IOException e) {
                LOGGER.warn("Could not get the skin {}: {}", skin, e.getMessage());
                if (totem == null) totem = read(saved);
            }
            if (totem != null) return totem;
        }
        return totem = defaultTotem(player());
    }

    private static File config(String file) {
        return new File(Minecraft.getInstance().gameDirectory, "config/" + file);
    }

    private static UUID player() {
        UUID player = Minecraft.getInstance().getUser().getProfileId();
        return player != null ? player : new UUID(0, 0);
    }

    private static BufferedImage read(File file) {
        try {
            return ImageIO.read(file);
        } catch (IOException e) {
            return null; // there is none yet
        }
    }

    /**
     * @param skin a player's name or UUID, the id or link of a texture, a link or path to an image, or nothing for the player's own skin
     * @throws IOException with a message for the player
     */
    static BufferedImage load(String skin) throws IOException {
        try {
            if (skin.isEmpty()) {
                BufferedImage totem = ofPlayer(player().toString());
                return totem != null ? totem : defaultTotem(player()); // not a real account
            }
            if (skin.matches("(?i)[0-9a-f]{8}(-?[0-9a-f]{4}){3}-?[0-9a-f]{12}")) return known(ofPlayer(skin));
            if (skin.matches("(?i)[0-9a-f]{50,64}")) return ofImage(fetch("https://textures.minecraft.net/texture/" + skin));
            if (skin.matches("\\w{1,25}")) {
                byte[] answer;
                try {
                    answer = fetch("https://api.mojang.com/users/profiles/minecraft/" + skin);
                } catch (FileNotFoundException e) {
                    return known(null);
                }
                return known(ofPlayer(parse(answer).get("id").getAsString()));
            }
            if (skin.matches("(?i)https?://.*")) return ofImage(fetch(skin));
            if (skin.startsWith("textures.minecraft.net/")) return ofImage(fetch("https://" + skin));
            Path file = skin.startsWith("file:") ? Path.of(URI.create(skin)) : Path.of(skin);
            if (!Files.isRegularFile(file)) throw new IOException("There is no such file");
            try (InputStream in = Files.newInputStream(file)) {
                return ofImage(in.readNBytes(MAX_BYTES));
            }
        } catch (FileNotFoundException e) {
            throw new IOException("Nothing was found there", e);
        } catch (IllegalArgumentException e) {
            throw new IOException("This is not a name, UUID, texture, link or file", e);
        } catch (RuntimeException e) {
            throw new IOException("The answer could not be read", e);
        } catch (java.net.UnknownHostException | java.net.SocketException | java.net.SocketTimeoutException e) {
            throw new IOException("No connection", e);
        }
    }

    private static BufferedImage known(BufferedImage totem) throws IOException {
        if (totem == null) throw new IOException("There is no such player");
        return totem;
    }

    /** The totem of an account, or null if there is none. */
    private static BufferedImage ofPlayer(String uuid) throws IOException {
        String id = uuid.replace("-", "");
        byte[] answer = fetch("https://sessionserver.mojang.com/session/minecraft/profile/" + id);
        if (answer.length == 0) return null;
        for (JsonElement property : parse(answer).getAsJsonArray("properties")) {
            JsonObject object = property.getAsJsonObject();
            if (!object.get("name").getAsString().equals("textures")) continue;
            JsonObject textures = parse(Base64.getDecoder().decode(object.get("value").getAsString())).getAsJsonObject("textures");
            if (!textures.has("SKIN")) break;
            JsonObject skin = textures.getAsJsonObject("SKIN");
            return TotemDrawing.draw(skin(fetch(skin.get("url").getAsString())), skin.has("metadata")); // only slim skins have that
        }
        return defaultTotem(UUID.fromString(id.replaceFirst("(.{8})(.{4})(.{4})(.{4})(.{12})", "$1-$2-$3-$4-$5")));
    }

    private static BufferedImage ofImage(byte[] file) throws IOException {
        BufferedImage skin = skin(file);
        return TotemDrawing.draw(skin, TotemDrawing.looksSlim(skin));
    }

    /** Reads a skin. Ones with more pixels than usual are made smaller. */
    private static BufferedImage skin(byte[] file) throws IOException {
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(file));
        if (image == null) throw new IOException("This is not an image");
        int size = image.getWidth(), scale = size / 64;
        if (size == 0 || size % 64 != 0 || image.getHeight() != size && image.getHeight() != size / 2) {
            throw new IOException("This image is not a skin, they are 64x64");
        }
        BufferedImage skin = new BufferedImage(64, image.getHeight() / scale, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < skin.getHeight(); y++) {
            for (int x = 0; x < 64; x++) skin.setRGB(x, y, image.getRGB(x * scale, y * scale));
        }
        return skin;
    }

    private static JsonObject parse(byte[] json) {
        return JsonParser.parseString(new String(json, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static byte[] fetch(String url) throws IOException {
        URLConnection connection = new URL(url.replace("http://textures.minecraft.net/", "https://textures.minecraft.net/")).openConnection();
        connection.setConnectTimeout(3000);
        connection.setReadTimeout(3000);
        connection.setRequestProperty("User-Agent", "Mozilla/5.0 (PlayerTotem)"); // many sites refuse Java's own
        try (InputStream in = connection.getInputStream()) {
            return in.readNBytes(MAX_BYTES);
        }
    }

    private static BufferedImage defaultTotem(UUID player) {
        int skin = Math.floorMod(player.hashCode(), DEFAULT_SKINS.length * 2);
        boolean slim = skin < DEFAULT_SKINS.length;
        return TotemDrawing.draw(texture("entity/player/" + (slim ? "slim/" : "wide/") + DEFAULT_SKINS[skin % DEFAULT_SKINS.length]), slim);
    }

    /** One of Minecraft's own textures. */
    static BufferedImage texture(String name) {
        try (InputStream in = Minecraft.class.getClassLoader().getResourceAsStream("assets/minecraft/textures/" + name + ".png")) {
            return ImageIO.read(in);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
