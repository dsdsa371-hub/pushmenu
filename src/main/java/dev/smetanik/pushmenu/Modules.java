package dev.smetanik.pushmenu;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Все функции мода: вкладка, название, описание, включена или нет. */
public enum Modules {
    CPS("PvP", "CPS", "Клики в секунду ЛКМ и ПКМ", false),
    KEYSTROKES("PvP", "Keystrokes", "Нажатые клавиши WASD на экране", false),
    ARMOR("PvP", "Armor HUD", "Броня и её прочность", false),
    CROSSHAIR("PvP", "Crosshair Dot", "Точка в центре прицела", false),

    WATERMARK("Visuals", "Watermark", "Плашка с FPS и пингом", true),
    COORDS("Visuals", "Coordinates", "Ваши координаты", false),
    DIRECTION("Visuals", "Direction", "В какую сторону вы смотрите", false),
    CLOCK("Visuals", "Clock", "Настоящее время", false),
    SPEED("Visuals", "Speed", "Скорость в блоках в секунду", false),

    PUSH("Moderation", "Push Menu", "Клик по сообщению отправляет /push", true),
    HIGHLIGHT("Moderation", "Chat Highlight", "Красные сообщения с оскорблениями", true);

    public final String tab, title, about;
    public boolean enabled;

    private static final Path CONFIG =
            FabricLoader.getInstance().getConfigDir().resolve("helpermod-modules.properties");

    Modules(String tab, String title, String about, boolean enabled) {
        this.tab = tab;
        this.title = title;
        this.about = about;
        this.enabled = enabled;
    }

    public static void load() {
        if (!Files.exists(CONFIG)) return;
        try (Reader in = Files.newBufferedReader(CONFIG)) {
            Properties p = new Properties();
            p.load(in);
            for (Modules m : values()) {
                m.enabled = Boolean.parseBoolean(p.getProperty(m.name(), String.valueOf(m.enabled)));
            }
        } catch (IOException ignored) {
            // остаются значения по умолчанию
        }
    }

    public static void save() {
        Properties p = new Properties();
        for (Modules m : values()) p.setProperty(m.name(), String.valueOf(m.enabled));
        try (Writer out = Files.newBufferedWriter(CONFIG)) {
            p.store(out, "Helper Mod");
        } catch (IOException ignored) {
            // настройки не запомнятся
        }
    }
}
