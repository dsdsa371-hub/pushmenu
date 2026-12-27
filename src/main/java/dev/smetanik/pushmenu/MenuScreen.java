package dev.smetanik.pushmenu;

import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Style;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public class MenuScreen extends Screen {
    private static final Identifier LOGO = Identifier.of("pushmenu", "logo.png");
    private static final StyleSpriteSource TITLE =
            new StyleSpriteSource.Font(Identifier.of("pushmenu", "title"));
    private static final String[] TABS = {"PvP", "Visuals", "Moderation"};
    private static final int W = 360, H = 230, ROW = 34;

    private static String tab = "Visuals";
    private String query = "";
    private boolean searching;
    private double scroll;
    private Modules flash;
    private long flashUntil;

    public MenuScreen() {
        super(Text.literal("Helper mod"));
    }

    private int left() { return (width - W) / 2; }
    private int top() { return (height - H) / 2; }

    private List<Modules> list() {
        List<Modules> out = new ArrayList<>();
        for (Modules m : Modules.values()) if (m.tab.equals(tab)) out.add(m);
        return out;
    }

    private List<Modules> found() {
        List<Modules> out = new ArrayList<>();
        String q = query.trim().toLowerCase();
        if (q.isEmpty()) return out;
        for (Modules m : Modules.values()) {
            if ((m.title + " " + m.about).toLowerCase().contains(q) && out.size() < 5) out.add(m);
        }
        return out;
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0x80000000);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        int x = left(), y = top();
        Shapes.rect(ctx, x, y, W, H, 10, 0xF2121216);
        Shapes.rect(ctx, x + 6, y + 38, 90, H - 44, 8, 0xFF1A1A20);

        // логотип и название слева сверху
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, LOGO, x + 8, y + 7, 0, 0, 24, 24, 128, 128, 128, 128);
        ctx.drawText(textRenderer, Text.literal("Helper mod").setStyle(Style.EMPTY.withFont(TITLE)),
                x + 37, y + 14, 0xFFFFFFFF, false);

        for (int i = 0; i < TABS.length; i++) {
            int ty = y + 46 + i * 26;
            boolean active = TABS[i].equals(tab);
            if (active || inside(mouseX, mouseY, x + 11, ty, 80, 22)) {
                Shapes.rect(ctx, x + 11, ty, 80, 22, 7, active ? 0xFF2E2E38 : 0xFF23232B);
            }
            label(ctx, TABS[i], x + 20, ty + 7, active ? 0xFFFFFFFF : 0xFF9A9AA6);
        }

        // список функций
        ctx.enableScissor(x + 102, y + 38, x + W - 6, y + H - 6);
        int ry = y + 38 - (int) scroll;
        for (Modules m : list()) {
            boolean lit = m == flash && System.currentTimeMillis() < flashUntil;
            Shapes.rect(ctx, x + 102, ry, W - 108, ROW - 4, 7, lit ? 0xFF2F5C46 : 0xFF1C1C23);
            label(ctx, m.title, x + 111, ry + 5, 0xFFFFFFFF);
            label(ctx, m.about, x + 111, ry + 17, 0xFF85858F);
            Shapes.pill(ctx, x + W - 38, ry + 9, 24, 12, m.enabled ? 0xFF38C172 : 0xFF3A3A44);
            Shapes.pill(ctx, x + W - (m.enabled ? 25 : 37), ry + 10, 10, 10, 0xFFFFFFFF);
            ry += ROW;
        }
        ctx.disableScissor();

        // поиск справа сверху
        int sx = x + W - 136;
        Shapes.pill(ctx, sx, y + 10, 128, 18, searching ? 0xFF2E2E38 : 0xFF1F1F27);
        magnifier(ctx, sx + 7, y + 14);
        String shown = query.isEmpty() && !searching ? "Поиск функции..." : query + (searching ? "_" : "");
        label(ctx, shown, sx + 21, y + 15, query.isEmpty() ? 0xFF85858F : 0xFFFFFFFF);

        List<Modules> results = found();
        if (!query.trim().isEmpty()) {
            ctx.createNewRootLayer();
            int count = Math.max(results.size(), 1);
            Shapes.rect(ctx, sx, y + 31, 128, count * 18 + 4, 7, 0xFF282832);
            if (results.isEmpty()) label(ctx, "Ничего не найдено", sx + 8, y + 38, 0xFF85858F);
            for (int i = 0; i < results.size(); i++) {
                int iy = y + 33 + i * 18;
                if (inside(mouseX, mouseY, sx + 2, iy, 124, 18)) Shapes.rect(ctx, sx + 2, iy, 124, 18, 6, 0xFF3A3A46);
                label(ctx, results.get(i).title, sx + 8, iy + 5, 0xFFFFFFFF);
            }
        }
    }

    private void label(DrawContext ctx, String value, int x, int y, int color) {
        ctx.drawText(textRenderer, Hud.text(value), x, y, color, false);
    }

    private void magnifier(DrawContext ctx, int x, int y) {
        Shapes.pill(ctx, x, y, 8, 8, 0xFFB0B0BA);
        Shapes.pill(ctx, x + 2, y + 2, 4, 4, 0xFF1F1F27);
        for (int i = 0; i < 4; i++) ctx.fill(x + 6 + i, y + 6 + i, x + 8 + i, y + 7 + i, 0xFFB0B0BA);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        int x = left(), y = top(), sx = x + W - 136;

        List<Modules> results = found();
        for (int i = 0; i < results.size(); i++) {
            if (inside(mx, my, sx + 2, y + 33 + i * 18, 124, 18)) {
                jump(results.get(i));
                return true;
            }
        }

        searching = inside(mx, my, sx, y + 10, 128, 18);
        if (searching) return true;
        query = "";

        for (int i = 0; i < TABS.length; i++) {
            if (inside(mx, my, x + 11, y + 46 + i * 26, 80, 22)) {
                tab = TABS[i];
                scroll = 0;
                return true;
            }
        }

        if (inside(mx, my, x + 102, y + 38, W - 108, H - 44)) {
            int index = (int) ((my - (y + 38) + scroll) / ROW);
            List<Modules> list = list();
            if (index >= 0 && index < list.size()) {
                list.get(index).enabled = !list.get(index).enabled;
                Modules.save();
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    /** Переход к найденной функции: вкладка, прокрутка и подсветка. */
    private void jump(Modules m) {
        tab = m.tab;
        query = "";
        searching = false;
        scroll = clampScroll(list().indexOf(m) * ROW);
        flash = m;
        flashUntil = System.currentTimeMillis() + 1500;
    }

    private double clampScroll(double value) {
        return Math.max(0, Math.min(value, Math.max(0, list().size() * ROW - (H - 44))));
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        scroll = clampScroll(scroll - vertical * 16);
        return true;
    }

    @Override
    public boolean charTyped(CharInput input) {
        if (searching && query.length() < 18) query += input.asString();
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (searching && input.key() == GLFW.GLFW_KEY_BACKSPACE) {
            if (!query.isEmpty()) query = query.substring(0, query.length() - 1);
            return true;
        }
        if (input.key() == GLFW.GLFW_KEY_RIGHT_SHIFT && !searching) {
            close();
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
