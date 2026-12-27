package dev.smetanik.pushmenu.mixin;

import dev.smetanik.pushmenu.Watermark;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public class InGameHudMixin {
    // рисуем в самом конце HUD, отдельным слоем поверх всего
    @Inject(method = "render", at = @At("TAIL"))
    private void pushmenu$watermark(DrawContext ctx, RenderTickCounter counter, CallbackInfo ci) {
        ctx.createNewRootLayer();
        Watermark.render(ctx);
        dev.smetanik.pushmenu.Hud.render(ctx);
    }
}
