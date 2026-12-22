package tienmodpack.miniautoturret.mixin;

import com.atsuishio.superbwarfare.client.overlay.VehicleHudOverlay;
import com.atsuishio.superbwarfare.entity.vehicle.base.VehicleEntity;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tienmodpack.miniautoturret.entity.TurretM60Entity;

/** Hides the speed text for our turrets, which cannot drive. SuperbWarfare has no option for it. */
@Mixin(value = VehicleHudOverlay.class, remap = false)
public abstract class VehicleHudOverlayMixin {

    // The full descriptor and require = 0 make a changed SuperbWarfare method show the text again instead of crashing.
    @Inject(
            method = "renderSpeedInfo(Lnet/minecraft/client/gui/GuiGraphics;Lcom/atsuishio/superbwarfare/entity/vehicle/base/VehicleEntity;IIFI)V",
            at = @At("HEAD"),
            cancellable = true,
            require = 0
    )
    private void mini_auto_turret$hideSpeed(GuiGraphics graphics, VehicleEntity vehicle, int width, int height,
                                            float partialTick, int compatHeight, CallbackInfo ci) {
        if (vehicle instanceof TurretM60Entity) ci.cancel();
    }
}
