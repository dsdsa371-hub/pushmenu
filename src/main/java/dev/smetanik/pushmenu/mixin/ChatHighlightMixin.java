package dev.smetanik.pushmenu.mixin;

import dev.smetanik.pushmenu.BadWords;
import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.client.gui.hud.MessageIndicator;
import net.minecraft.network.message.MessageSignatureData;
import net.minecraft.text.MutableText;
import net.minecraft.text.StringVisitable;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.Optional;

@Mixin(ChatHud.class)
public class ChatHighlightMixin {
    @ModifyVariable(
            method = "addMessage(Lnet/minecraft/text/Text;Lnet/minecraft/network/message/MessageSignatureData;Lnet/minecraft/client/gui/hud/MessageIndicator;)V",
            at = @At("HEAD"), argsOnly = true)
    private Text pushmenu$highlight(Text message) {
        if (!BadWords.isBad(Formatting.strip(message.getString()))) return message;

        // красим всё сообщение, клики и подсказки сохраняются
        MutableText red = Text.empty();
        message.visit((StringVisitable.StyledVisitor<Void>) (style, part) -> {
            red.append(Text.literal(Formatting.strip(part))
                    .setStyle(style.withColor(Formatting.RED)));
            return Optional.empty();
        }, net.minecraft.text.Style.EMPTY);
        return red;
    }
}
