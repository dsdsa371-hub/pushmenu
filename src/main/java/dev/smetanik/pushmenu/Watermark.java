package dev.smetanik.pushmenu;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.Style;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class Watermark {
    private static final Identifier LOGO = Identifier.of("pushmenu", "logo.png");
    private static final StyleSpriteSource FONT =
            new StyleSpriteSource.Font(Identifier.of("pushmenu", "bold"));

    public static void register() {
        HudElementRegistry.addLast(Identifier.of("pushmenu", "watermark"),
                (ctx, tickCounter) -> render(ctx));
    }

    private static void render(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) return;

        int ping = 0;
        if (mc.getNetworkHandler() != null) {
            PlayerListEntry entry = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
            if (entry != null) ping = entry.getLatency();
        }

        Text text = Text.literal("Helper Mod  |  " + mc.getCurrentFps() + " FPS  |  " + ping + " ms")
                .setStyle(Style.EMPTY.withFont(FONT));

        int x = 6, y = 6, h = 22, icon = 18;
        int w = 8 + icon + 5 + mc.textRenderer.getWidth(text) + 10;

        pill(ctx, x, y, w, h, 0xB0000000);
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, LOGO, x + 7, y + 2,
                0, 0, icon, icon, 64, 64, 64, 64);
        ctx.drawTextWithShadow(mc.textRenderer, text, x + 8 + icon + 5, y + 7, 0xFFFFFFFF);
    }

    /** Овальная плашка с полностью круглыми краями. */
    private static void pill(DrawContext ctx, int x, int y, int w, int h, int color) {
        double r = h / 2.0;
        for (int row = 0; row < h; row++) {
            double dy = r - row - 0.5;
            int inset = (int) Math.round(r - Math.sqrt(r * r - dy * dy));
            ctx.fill(x + inset, y + row, x + w - inset, y + row + 1, color);
        }
    }
}
