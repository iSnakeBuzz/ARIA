package rip.snake.aria.mixin.client;

import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import rip.snake.aria.client.cinematic.CinematicController;
import rip.snake.aria.client.cinematic.CinematicEditController;
import rip.snake.aria.client.orbital.OrbitalCameraController;

/**
 * Mixin into Camera to override position and rotation when a cinematic is active.
 * Injects at the tail of update() so all vanilla calculations run first,
 * then we overwrite with the cinematic values.
 * Uses only the exposed Yarn methods setPos/setRotation — no @Shadow fields.
 */
@Mixin(Camera.class)
public abstract class CameraMixin {

    @Shadow
    protected abstract void setPos(double x, double y, double z);

    @Shadow
    protected abstract void setRotation(float yaw, float pitch);

    @Shadow
    private Quaternionf rotation;

    @Inject(method = "update", at = @At("TAIL"))
    private void aria$overrideCinematicCamera(World area, Entity focusedEntity, boolean thirdPerson, boolean inverseView, float tickDelta, CallbackInfo ci) {
        CinematicController controller = CinematicController.getInstance();
        if (!controller.isActive()) return;

        // Update interpolation every frame for smoothness
        controller.updateCamera(tickDelta);

        // Override camera position and rotation using Yarn-mapped methods
        this.setPos(controller.getCamX(), controller.getCamY(), controller.getCamZ());
        this.setRotation(controller.getCamYaw(), controller.getCamPitch());

        // Apply roll via quaternion
        float roll = (float) Math.toRadians(controller.getCamRoll());
        if (roll != 0.0f) {
            Quaternionf rollQuat = new Quaternionf().rotateZ(roll);
            this.rotation.mul(rollQuat);
        }
    }

    @Inject(method = "update", at = @At("TAIL"))
    private void aria$overrideOrbitalCamera(World area, Entity focusedEntity, boolean thirdPerson, boolean inverseView, float tickDelta, CallbackInfo ci) {
        OrbitalCameraController orbital = OrbitalCameraController.getInstance();
        if (!orbital.isActive()) return;
        // Don't interfere if a cinematic is active (cinematic takes priority)
        if (CinematicController.getInstance().isActive()) return;

        orbital.updateCamera(tickDelta, focusedEntity);

        this.setPos(orbital.getCamX(), orbital.getCamY(), orbital.getCamZ());
        this.setRotation(orbital.getCamYaw(), orbital.getCamPitch());
    }

    @Inject(method = "update", at = @At("TAIL"))
    private void aria$previewEditRoll(World area, Entity focusedEntity, boolean thirdPerson, boolean inverseView, float tickDelta, CallbackInfo ci) {
        CinematicEditController editCtrl = CinematicEditController.getInstance();
        if (!editCtrl.isEditing()) return;
        if (CinematicController.getInstance().isActive()) return;
        if (OrbitalCameraController.getInstance().isActive()) return;

        float roll = (float) Math.toRadians(editCtrl.getCurrentRoll());
        if (roll != 0.0f) {
            Quaternionf rollQuat = new Quaternionf().rotateZ(roll);
            this.rotation.mul(rollQuat);
        }
    }

}
