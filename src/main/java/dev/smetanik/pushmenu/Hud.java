package dev.smetanik.pushmenu;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Style;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.Locale;

public final class Hud {
    private static final StyleSpriteSource FONT =
            new StyleSpriteSource.Font(Identifier.of("pushmenu", "ui"));
    private static final ArrayDeque<Long> left = new ArrayDeque<>(), right = new ArrayDeque<>();
    private static boolean leftWas, rightWas;
    private static double lastX, lastZ, speed;
    private static int row;

    public static Text text(String value) {
        return Text.literal(value).setStyle(Style.EMPTY.withFont(FONT));
    }

    /** Вызывается каждый тик: считает скорость. */
    public static void tick(MinecraftClient mc) {
        if (mc.player == null) return;
        speed = Math.hypot(mc.player.getX() - lastX, mc.player.getZ() - lastZ) * 20;
        lastX = mc.player.getX();
        lastZ = mc.player.getZ();
    }

    public static void render(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) return;
        int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();
        countClicks(mc);
        row = 6;

        if (Modules.CPS.enabled) line(ctx, mc, "CPS " + left.size() + " | " + right.size());
        if (Modules.COORDS.enabled) line(ctx, mc, "XYZ " + mc.player.getBlockX() + " "
                + mc.player.getBlockY() + " " + mc.player.getBlockZ());
        if (Modules.DIRECTION.enabled) line(ctx, mc, "Dir " + mc.player.getHorizontalFacing().asString());
        if (Modules.CLOCK.enabled) line(ctx, mc, LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")));
        if (Modules.SPEED.enabled) line(ctx, mc, String.format(Locale.ROOT, "%.1f b/s", speed));

        if (Modules.KEYSTROKES.enabled) {
            int x = w - 70, y = h - 66;
            key(ctx, mc, x + 22, y, 20, "W", mc.options.forwardKey.isPressed());
            key(ctx, mc, x, y + 22, 20, "A", mc.options.leftKey.isPressed());
            key(ctx, mc, x + 22, y + 22, 20, "S", mc.options.backKey.isPressed());
            key(ctx, mc, x + 44, y + 22, 20, "D", mc.options.rightKey.isPressed());
            key(ctx, mc, x, y + 44, 64, "SPACE", mc.options.jumpKey.isPressed());
        }

        if (Modules.ARMOR.enabled) {
            EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
            int x = w / 2 + 96;
            for (EquipmentSlot slot : slots) {
                ItemStack stack = mc.player.getEquippedStack(slot);
                if (stack.isEmpty()) continue;
                ctx.drawItem(stack, x, h - 19);
                ctx.drawStackOverlay(mc.textRenderer, stack, x, h - 19);
                x += 18;
            }
        }

        if (Modules.CROSSHAIR.enabled) {
            ctx.fill(w / 2 - 1, h / 2 - 1, w / 2 + 1, h / 2 + 1, 0xFF55FF99);
        }
    }

    private static void countClicks(MinecraftClient mc) {
        long now = System.currentTimeMillis();
        boolean l = mc.options.attackKey.isPressed(), r = mc.options.useKey.isPressed();
        if (l && !leftWas) left.add(now);
        if (r && !rightWas) right.add(now);
        leftWas = l;
        rightWas = r;
        while (!left.isEmpty() && now - left.peek() > 1000) left.poll();
        while (!right.isEmpty() && now - right.peek() > 1000) right.poll();
    }

    private static void line(DrawContext ctx, MinecraftClient mc, String value) {
        Text t = text(value);
        int width = mc.textRenderer.getWidth(t) + 16;
        int x = ctx.getScaledWindowWidth() - width - 6;
        Shapes.pill(ctx, x, row, width, 16, 0xB0101014);
        ctx.drawText(mc.textRenderer, t, x + 8, row + 4, 0xFFFFFFFF, false);
        row += 19;
    }

    private static void key(DrawContext ctx, MinecraftClient mc, int x, int y, int width, String name, boolean down) {
        Shapes.rect(ctx, x, y, width, 20, 5, down ? 0xD0FFFFFF : 0xB0101014);
        Text t = text(name);
        ctx.drawText(mc.textRenderer, t, x + (width - mc.textRenderer.getWidth(t)) / 2, y + 6,
                down ? 0xFF101014 : 0xFFFFFFFF, false);
    }
}
