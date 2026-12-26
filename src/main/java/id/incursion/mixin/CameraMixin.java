package id.incursion.mixin;

import id.incursion.Cinematic;
import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow protected abstract void setRotation(float yRot, float xRot);
    @Shadow protected abstract void setPosition(Vec3 position);
    @Shadow private boolean detached;

    @Inject(method = "alignWithEntity", at = @At("TAIL"))
    private void incursion$camera(float partialTicks, CallbackInfo ci) {
        if (!Cinematic.active()) return;
        Cinematic.update();
        if (!Cinematic.active()) return;
        float[] rotation = Cinematic.cameraRotation();
        setRotation(rotation[0], rotation[1]);
        setPosition(Cinematic.cameraPosition());
        detached = true; // sembunyikan tangan first-person
    }
}
