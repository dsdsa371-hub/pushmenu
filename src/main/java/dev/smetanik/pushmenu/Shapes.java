package dev.smetanik.pushmenu;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

public final class Shapes {
    private static final Identifier CIRCLE = Identifier.of("pushmenu", "circle.png");

    public static void pill(DrawContext ctx, int x, int y, int w, int h, int color) {
        pill(ctx, x, y, w, h, color, 1f);
    }

    /** Овал из трёх кусков: половина круга, середина, половина круга. */
    public static void pill(DrawContext ctx, int x, int y, int w, int h, int color, float extra) {
        float s = (float) (MinecraftClient.getInstance().getWindow().getScaleFactor() * extra);
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(x, y);
        ctx.getMatrices().scale(1f / s, 1f / s);
        int pw = Math.round(w * s), ph = Math.round(h * s);
        int cap = ph / 2;
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, CIRCLE, 0, 0,
                0, 0, cap, ph, 64, 128, 128, 128, color);
        ctx.fill(cap, 0, pw - cap, ph, color);
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, CIRCLE, pw - cap, 0,
                64, 0, cap, ph, 64, 128, 128, 128, color);
        ctx.getMatrices().popMatrix();
    }
}
