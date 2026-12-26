package dev.smetanik.pushmenu;

import dev.smetanik.pushmenu.mixin.ChatHudAccessor;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.ChatHudLine;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.Style;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class PushMenuClient implements ClientModInitializer {
    /** Команда без слэша. */
    private static final String COMMAND = "push";

    private static final StyleSpriteSource FONT =
            new StyleSpriteSource.Font(Identifier.of("pushmenu", "nice"));

    @Override
    public void onInitializeClient() {
        Watermark.register();
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (!(screen instanceof ChatScreen)) return;
            ScreenEvents.afterRender(screen).register((s, ctx, mouseX, mouseY, delta) ->
                    render(ctx, mouseX, mouseY));

            ScreenMouseEvents.allowMouseClick(screen).register((s, click) -> {
                if (click.button() != 0) return true;
                // проверяем, что клик именно по сообщению игрока
                String target = findPlayer(MinecraftClient.getInstance(), (int) click.x(), (int) click.y());
                if (target == null) return true;
                MinecraftClient mc = MinecraftClient.getInstance();
                if (mc.getNetworkHandler() != null) {
                    mc.getNetworkHandler().sendChatCommand(COMMAND + " " + target);
                }
                mc.setScreen(null);
                return false;
            });
        });
    }

    private void render(DrawContext ctx, int mouseX, int mouseY) {
        MinecraftClient mc = MinecraftClient.getInstance();
        String name = findPlayer(mc, mouseX, mouseY);
        if (name == null) return;

        Text label = Text.literal("/" + COMMAND + " " + name)
                .setStyle(Style.EMPTY.withFont(FONT));
        int w = mc.textRenderer.getWidth(label) + 14;
        int h = 17;
        int x = Math.min(mouseX + 10, ctx.getScaledWindowWidth() - w - 2);
        int y = Math.max(mouseY - h - 2, 2);

        roundedRect(ctx, x, y, w, h, 6, 0xA0000000);
        ctx.drawTextWithShadow(mc.textRenderer, label, x + 7, y + 4, 0xFFFFFFFF);
    }

    /** Прямоугольник с закруглёнными углами, рисуется по строкам. */
    private void roundedRect(DrawContext ctx, int x, int y, int w, int h, int r, int color) {
        for (int row = 0; row < h; row++) {
            int inset = 0;
            int d = row < r ? r - row : (row >= h - r ? row - (h - r - 1) : 0);
            if (d > 0) {
                double dy = d - 0.5;
                inset = (int) Math.round(r - Math.sqrt(r * r - dy * dy));
            }
            ctx.fill(x + inset, y + row, x + w - inset, y + row + 1, color);
        }
    }

    /** Ник игрока из сообщения под мышкой или null. */
    private String findPlayer(MinecraftClient mc, int mouseX, int mouseY) {
        if (mc.getNetworkHandler() == null || mc.player == null) return null;

        ChatHudAccessor chat = (ChatHudAccessor) mc.inGameHud.getChatHud();
        List<ChatHudLine.Visible> lines = chat.pushmenu$getVisibleMessages();

        double scale = mc.options.getChatScale().getValue();
        int lineHeight = (int) (9.0 * (mc.options.getChatLineSpacing().getValue() + 1.0));
        double width = mc.options.getChatWidth().getValue() * 280 + 40;
        int pageLines = (int) ((mc.options.getChatHeightFocused().getValue() * 160 + 20) / lineHeight);

        double x = mouseX / scale - 4;
        int bottom = (int) Math.floor((mc.getWindow().getScaledHeight() - 40) / scale);
        double fromBottom = bottom - mouseY / scale;
        if (x < -4 || x > width / scale + 4 || fromBottom < 0) return null;

        int row = (int) (fromBottom / lineHeight);
        int index = row + chat.pushmenu$getScrolledLines();
        if (row >= pageLines || index >= lines.size()) return null;

        // сообщение может занимать несколько строк — собираем целиком
        int start = index;
        while (start > 0 && !lines.get(start).endOfEntry()) start--;
        int end = start;
        while (end + 1 < lines.size() && !lines.get(end + 1).endOfEntry()) end++;

        StringBuilder text = new StringBuilder();
        for (int i = end; i >= start; i--) {
            lines.get(i).content().accept((pos, style, codePoint) -> {
                text.appendCodePoint(codePoint);
                return true;
            });
            text.append(' ');
        }

        // берём ник, который стоит в сообщении раньше всех (это автор)
        String self = mc.player.getGameProfile().name();
        String best = null;
        int bestPos = Integer.MAX_VALUE;
        for (PlayerListEntry entry : mc.getNetworkHandler().getPlayerList()) {
            String name = entry.getProfile().name();
            if (!name.matches("[A-Za-z0-9_]{3,16}")) continue;
            Matcher m = Pattern.compile("(?<![A-Za-z0-9_])" + name + "(?![A-Za-z0-9_])").matcher(text);
            if (m.find() && m.start() < bestPos) {
                bestPos = m.start();
                best = name;
            }
        }
        return self.equals(best) ? null : best;
    }
}
