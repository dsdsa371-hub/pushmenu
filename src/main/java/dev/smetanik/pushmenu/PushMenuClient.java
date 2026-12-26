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

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class PushMenuClient implements ClientModInitializer {
    /** Команда без слэша. */
    private static final String COMMAND = "push";

    private String target;
    private int menuX, menuY, menuW;
    private static final int MENU_H = 14;

    @Override
    public void onInitializeClient() {
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (!(screen instanceof ChatScreen)) return;
            target = null;

            ScreenEvents.afterRender(screen).register((s, ctx, mouseX, mouseY, delta) ->
                    render(ctx, mouseX, mouseY));

            ScreenMouseEvents.allowMouseClick(screen).register((s, click) -> {
                if (target == null || click.button() != 0 || !inMenu(click.x(), click.y(), 0)) return true;
                MinecraftClient mc = MinecraftClient.getInstance();
                if (mc.getNetworkHandler() != null) {
                    mc.getNetworkHandler().sendChatCommand(COMMAND + " " + target);
                }
                target = null;
                mc.setScreen(null);
                return false;
            });
        });
    }

    private boolean inMenu(double x, double y, int pad) {
        return x >= menuX - pad && x <= menuX + menuW + pad
                && y >= menuY - pad && y <= menuY + MENU_H + pad;
    }

    private void render(DrawContext ctx, int mouseX, int mouseY) {
        MinecraftClient mc = MinecraftClient.getInstance();

        // пока мышка возле меню, оно не двигается
        if (target == null || !inMenu(mouseX, mouseY, 12)) {
            target = findPlayer(mc, mouseX, mouseY);
            if (target == null) return;
            menuW = mc.textRenderer.getWidth(label()) + 10;
            menuX = Math.min(mouseX + 8, ctx.getScaledWindowWidth() - menuW - 2);
            menuY = mouseY - 7;
        }

        boolean hover = inMenu(mouseX, mouseY, 0);
        ctx.fill(menuX, menuY, menuX + menuW, menuY + MENU_H, hover ? 0xF0505068 : 0xF0181820);
        ctx.drawTextWithShadow(mc.textRenderer, label(), menuX + 5, menuY + 3, 0xFFFFFFFF);
    }

    private String label() {
        return "/" + COMMAND + " " + target;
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
