package rip.snake.aria.mixin.client;

import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import rip.snake.aria.client.cinematic.CinematicController;
import rip.snake.aria.client.cinematic.CinematicEditController;
import rip.snake.aria.client.orbital.OrbitalCameraController;

/**
 * Mixin into GameRenderer to override FOV when a cinematic is active or being edited.
 * Injects at RETURN of getFov() to bypass the vanilla clamp.
 */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {

    @Inject(method = "getFov(Lnet/minecraft/client/render/Camera;FZ)F", at = @At("RETURN"), cancellable = true)
    private void aria$overrideCinematicFov(Camera camera, float tickDelta, boolean changingFov, CallbackInfoReturnable<Float> cir) {
        CinematicController controller = CinematicController.getInstance();
        if (controller.isActive()) {
            cir.setReturnValue(controller.getCamFov());
            return;
        }

        CinematicEditController editController = CinematicEditController.getInstance();
        if (editController.isEditing()) {
            cir.setReturnValue(editController.getCurrentFov());
            return;
        }

        OrbitalCameraController orbital = OrbitalCameraController.getInstance();
        if (orbital.isActive()) {
            cir.setReturnValue(orbital.getCamFov());
        }
    }

}
