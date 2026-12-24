package tienmodpack.miniautoturret.mixin;

import com.atsuishio.superbwarfare.client.overlay.VehicleHudOverlay;
import com.atsuishio.superbwarfare.entity.vehicle.base.VehicleEntity;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tienmodpack.miniautoturret.entity.TurretM60Entity;

/** Turrets can't drive, so hide the speed text. */
@Mixin(value = VehicleHudOverlay.class, remap = false)
public abstract class VehicleHudOverlayMixin {

    // require = 0: if SBW changes this method the text comes back instead of a crash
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
