package fr.creatmon.shop.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@OnlyIn(Dist.CLIENT)
public class PopupPrefs {

    private static final String FILE = "creatmon_gui_popup.json";
    private static boolean dismissed = false;
    private static boolean loaded    = false;

    public static boolean isDismissed() {
        if (!loaded) load();
        return dismissed;
    }

    public static void setDismissed(boolean value) {
        dismissed = value;
        save();
    }

    private static Path path() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("config").resolve(FILE);
    }

    private static void load() {
        loaded = true;
        try {
            Path p = path();
            if (Files.exists(p)) {
                JsonObject obj = JsonParser.parseString(Files.readString(p)).getAsJsonObject();
                dismissed = obj.has("dismissed") && obj.get("dismissed").getAsBoolean();
            }
        } catch (IOException ignored) {}
    }

    private static void save() {
        try {
            Path p = path();
            Files.createDirectories(p.getParent());
            JsonObject obj = new JsonObject();
            obj.addProperty("dismissed", dismissed);
            Files.writeString(p, obj.toString());
        } catch (IOException ignored) {}
    }
}
