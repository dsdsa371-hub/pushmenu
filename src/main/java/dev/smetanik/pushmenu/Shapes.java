package dev.smetanik.pushmenu;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

public final class Shapes {
    public static void pill(DrawContext ctx, int x, int y, int w, int h, int color) {
        pill(ctx, x, y, w, h, color, 1f);
    }

    /**
     * Овал в настоящих пикселях экрана со сглаживанием каждого пикселя на дуге.
     * extra — дополнительный масштаб, который уже наложен на матрицу.
     */
    public static void pill(DrawContext ctx, int x, int y, int w, int h, int color, float extra) {
        float s = (float) (MinecraftClient.getInstance().getWindow().getScaleFactor() * extra);
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(x, y);
        ctx.getMatrices().scale(1f / s, 1f / s);
        int pw = Math.round(w * s), ph = Math.round(h * s);
        double r = ph / 2.0;
        int cap = (int) Math.ceil(r);
        int alpha = color >>> 24;
        int rgb = color & 0xFFFFFF;

        ctx.fill(cap, 0, pw - cap, ph, color);
        for (int row = 0; row < ph; row++) {
            double dy = row + 0.5 - r;
            int solid = cap;
            for (int col = 0; col < cap; col++) {
                double cover = r - Math.hypot(col + 0.5 - r, dy) + 0.5;
                if (cover >= 1) {
                    solid = col;
                    break;
                }
                if (cover > 0) {
                    int c = ((int) (alpha * cover) << 24) | rgb;
                    ctx.fill(col, row, col + 1, row + 1, c);
                    ctx.fill(pw - col - 1, row, pw - col, row + 1, c);
                }
            }
            if (solid < cap) {
                ctx.fill(solid, row, cap, row + 1, color);
                ctx.fill(pw - cap, row, pw - solid, row + 1, color);
            }
        }
        ctx.getMatrices().popMatrix();
    }
}
