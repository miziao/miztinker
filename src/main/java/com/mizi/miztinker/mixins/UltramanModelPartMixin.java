package com.mizi.miztinker.mixins;

import com.mizi.miztinker.client.UltramanArmBone;
import com.mizi.miztinker.client.UltramanArmMesh;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(ModelPart.class)
public abstract class UltramanModelPartMixin implements UltramanArmBone {
    @Shadow @Final private List<ModelPart.Cube> cubes;
    @Unique private Quaternionf miztinker$forearm;

    @Override
    public Quaternionfc miztinker$getForearm() { return miztinker$forearm; }

    @Override
    public void miztinker$setForearm(Quaternionfc rotation) {
        if (rotation == null || Math.abs(rotation.x()) + Math.abs(rotation.y()) + Math.abs(rotation.z()) < 0.00001F) {
            miztinker$forearm = null;
        } else if (miztinker$forearm == null) miztinker$forearm = new Quaternionf(rotation);
        else miztinker$forearm.set(rotation);
    }

    @Inject(method = "copyFrom", at = @At("TAIL"))
    private void miztinker$copyForearm(ModelPart source, CallbackInfo ci) {
        miztinker$setForearm(((UltramanArmBone) (Object) source).miztinker$getForearm());
    }

    @Inject(method = "compile", at = @At("HEAD"), cancellable = true)
    private void miztinker$skinForearm(PoseStack.Pose pose, VertexConsumer consumer, int light, int overlay,
                                       float red, float green, float blue, float alpha, CallbackInfo ci) {
        if (miztinker$forearm != null) {
            UltramanArmMesh.render(cubes, miztinker$forearm, pose, consumer, light, overlay, red, green, blue, alpha);
            ci.cancel();
        }
    }
}
