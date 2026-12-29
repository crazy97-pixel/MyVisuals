package de.visuals.mixin;

import de.visuals.Config;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.feature.HeldItemFeatureRenderer;
import net.minecraft.client.render.entity.state.ArmedEntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** F5: versteckt das Item in der rechten Hand, solange das Karambit an ist. */
@Mixin(HeldItemFeatureRenderer.class)
public class HeldItemFeatureMixin {
    @Inject(method = "renderItem", at = @At("HEAD"), cancellable = true, require = 0)
    private void myvisuals$hideItem(ArmedEntityRenderState state, ItemRenderState itemState, ItemStack stack, Arm arm,
                                    MatrixStack matrices, OrderedRenderCommandQueue queue, int light,
                                    CallbackInfo ci) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (arm == Arm.RIGHT && Config.Feature.KNIFE.on && mc.player != null
                && state instanceof PlayerEntityRenderState player && player.id == mc.player.getId()) {
            ci.cancel();
        }
    }
}
