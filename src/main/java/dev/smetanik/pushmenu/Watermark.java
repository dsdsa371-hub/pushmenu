package dev.smetanik.pushmenu;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.Style;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class Watermark {
    private static final Identifier LOGO = Identifier.of("pushmenu", "logo.png");
    private static final StyleSpriteSource FONT =
            new StyleSpriteSource.Font(Identifier.of("pushmenu", "wm"));
    private static final Path CONFIG =
            FabricLoader.getInstance().getConfigDir().resolve("helpermod.properties");

    private static final int H = 22, ICON = 18;
    private static final float MIN = 0.6f, MAX = 2.0f;
    private static final int SLIDER_W = 100, SLIDER_H = 10;

    // куда хотим поставить и где рисуем сейчас (для плавности)
    private static float targetX = 6, targetY = 6, targetScale = 1;
    private static float x = 6, y = 6, scale = 1;
    private static float grabX, grabY;
    private static boolean dragging, sliding, sliderOpen;

    private static long lastFrame, lastUpdate;
    private static int fps, ping, textWidth;

    public static void register() {
        load();
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (!(screen instanceof ChatScreen)) return;

            ScreenEvents.afterRender(screen).register((s, ctx, mouseX, mouseY, delta) -> {
                if (dragging) {
                    targetX = clamp(mouseX - grabX, 0, ctx.getScaledWindowWidth() - width() * scale);
                    targetY = clamp(mouseY - grabY, 0, ctx.getScaledWindowHeight() - H * scale);
                }
                if (sliding) setScale(mouseX);
                if (sliderOpen) renderSlider(ctx);
            });

            ScreenMouseEvents.allowMouseClick(screen).register((s, click) -> {
                double mx = click.x(), my = click.y();
                boolean onMark = Modules.WATERMARK.enabled && mx >= x && mx <= x + width() * scale && my >= y && my <= y + H * scale;

                if (sliderOpen && click.button() == 0 && onSlider(mx, my)) {
                    sliding = true;
                    setScale(mx);
                    return false;
                }
                if (onMark && click.button() == 0) {
                    dragging = true;
                    grabX = (float) mx - x;
                    grabY = (float) my - y;
                    return false;
                }
                if (onMark && click.button() == 1) {
                    sliderOpen = !sliderOpen;
                    return false;
                }
                sliderOpen = false;
                return true;
            });

            ScreenMouseEvents.allowMouseRelease(screen).register((s, click) -> {
                if (!dragging && !sliding) return true;
                dragging = false;
                sliding = false;
                save();
                return false;
            });

            ScreenEvents.remove(screen).register(s -> {
                dragging = false;
                sliding = false;
                sliderOpen = false;
                save();
            });
        });
    }

    private static int width() {
        return 8 + ICON + 5 + textWidth + 10;
    }

    public static void render(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!Modules.WATERMARK.enabled || mc.player == null || mc.options.hudHidden) return;

        long now = System.currentTimeMillis();
        if (now - lastUpdate >= 500) {
            lastUpdate = now;
            fps = mc.getCurrentFps();
            if (mc.getNetworkHandler() != null) {
                PlayerListEntry entry = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
                if (entry != null) ping = entry.getLatency();
            }
        }

        // плавное движение и изменение размера
        float k = 1 - (float) Math.exp(-Math.min(now - lastFrame, 100) / 60.0);
        lastFrame = now;
        x += (targetX - x) * k;
        y += (targetY - y) * k;
        scale += (targetScale - scale) * k;
        // доехали: ставим точно на место, чтобы картинка не дрожала
        if (Math.abs(targetX - x) < 0.05f) x = targetX;
        if (Math.abs(targetY - y) < 0.05f) y = targetY;
        if (Math.abs(targetScale - scale) < 0.001f) scale = targetScale;

        Text text = Text.literal("Helper Mod  |  " + fps + " FPS  |  " + ping + " ms")
                .setStyle(Style.EMPTY.withFont(FONT));
        textWidth = Math.max(textWidth, mc.textRenderer.getWidth(text));

        float drawX = clamp(x, 0, ctx.getScaledWindowWidth() - width() * scale);
        float drawY = clamp(y, 0, ctx.getScaledWindowHeight() - H * scale);

        // выравниваем по пикселям экрана
        float gui = (float) mc.getWindow().getScaleFactor();
        drawX = Math.round(drawX * gui) / gui;
        drawY = Math.round(drawY * gui) / gui;

        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(drawX, drawY);
        ctx.getMatrices().scale(scale, scale);
        Shapes.pill(ctx, 0, 0, width(), H, 0xB0000000, scale);
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, LOGO, 7, 2,
                0, 0, ICON, ICON, 128, 128, 128, 128);
        ctx.drawText(mc.textRenderer, text, 8 + ICON + 5, 7, 0xFFFFFFFF, false);
        ctx.getMatrices().popMatrix();
    }

    // ---- ползунок размера ----

    private static int sliderX() {
        int screen = MinecraftClient.getInstance().getWindow().getScaledWidth();
        return Math.round(clamp(targetX, 0, screen - SLIDER_W));
    }

    private static int sliderY() {
        int screen = MinecraftClient.getInstance().getWindow().getScaledHeight();
        float below = targetY + H * targetScale + 4;
        return Math.round(below + SLIDER_H > screen ? targetY - SLIDER_H - 4 : below);
    }

    private static boolean onSlider(double mx, double my) {
        return mx >= sliderX() && mx <= sliderX() + SLIDER_W
                && my >= sliderY() && my <= sliderY() + SLIDER_H;
    }

    private static void setScale(double mouseX) {
        float part = clamp((float) (mouseX - sliderX() - 5) / (SLIDER_W - 10), 0, 1);
        targetScale = MIN + part * (MAX - MIN);
    }

    private static void renderSlider(DrawContext ctx) {
        int sx = sliderX(), sy = sliderY();
        float part = (targetScale - MIN) / (MAX - MIN);
        Shapes.pill(ctx, sx, sy, SLIDER_W, SLIDER_H, 0xB0000000);
        Shapes.pill(ctx, sx + 1 + Math.round(part * (SLIDER_W - 10)), sy + 1, 8, 8, 0xFFFFFFFF);
    }

    // ---- сохранение ----

    private static float clamp(float v, float min, float max) {
        return Math.max(min, Math.min(v, max));
    }

    private static void load() {
        if (!Files.exists(CONFIG)) return;
        try (Reader in = Files.newBufferedReader(CONFIG)) {
            Properties p = new Properties();
            p.load(in);
            x = targetX = Float.parseFloat(p.getProperty("x", "6"));
            y = targetY = Float.parseFloat(p.getProperty("y", "6"));
            scale = targetScale = clamp(Float.parseFloat(p.getProperty("scale", "1")), MIN, MAX);
        } catch (IOException | NumberFormatException ignored) {
            // битый файл настроек: остаёмся на значениях по умолчанию
        }
    }

    private static void save() {
        Properties p = new Properties();
        p.setProperty("x", Float.toString(targetX));
        p.setProperty("y", Float.toString(targetY));
        p.setProperty("scale", Float.toString(targetScale));
        try (Writer out = Files.newBufferedWriter(CONFIG)) {
            p.store(out, "Helper Mod");
        } catch (IOException ignored) {
            // не получилось сохранить: позиция просто не запомнится
        }
    }
}
