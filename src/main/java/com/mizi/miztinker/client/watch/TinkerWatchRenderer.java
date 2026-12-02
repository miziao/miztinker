package com.mizi.miztinker.client.watch;

import com.mizi.miztinker.item.tool.TinkerWatchItem;
import com.mizi.miztinker.client.UltramanArmBone;
import com.mizi.miztinker.client.UltramanPose;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Transformation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.Material;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import slimeknights.tconstruct.library.client.materials.MaterialRenderInfo;
import slimeknights.tconstruct.library.client.model.tools.MaterialModel;
import slimeknights.tconstruct.library.materials.definition.MaterialVariantId;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** A real 3D cuff around the arm, with the native material-colored, extruded dial on its upper surface. */
public final class TinkerWatchRenderer {
    private static final Material DIAL = texture("dial"), STRAP = texture("strap");
    private static final Map<MaterialVariantId, List<BakedQuad>> DIALS = new HashMap<>();
    private static final Map<MaterialVariantId, MaterialRenderInfo.TintedSprite> STRAPS = new HashMap<>();
    private TinkerWatchRenderer() {}
    private static Material texture(String part) {
        return new Material(InventoryMenu.BLOCK_ATLAS, ResourceLocation.fromNamespaceAndPath("miztinker", "item/tool/tinker_watch/" + part));
    }
    public static void clearCache() { DIALS.clear(); STRAPS.clear(); }

    public static ItemStack onArm(AbstractClientPlayer player, HumanoidArm arm) {
        return player.getItemInHand(arm == player.getMainArm() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND);
    }

    public static void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                              ModelPart armPart, HumanoidArm arm) {
        ItemStack stack = onArm(player, arm);
        if (!(stack.getItem() instanceof TinkerWatchItem) || player.isInvisible() || player.isSpectator() || !armPart.visible) return;
        var tool = ToolStack.from(stack);
        if (tool.getMaterials().size() < 2) return;
        var dial = DIALS.computeIfAbsent(tool.getMaterial(0).getVariant(), id -> MaterialModel.getQuadsForMaterial(
                Material::sprite, DIAL, id, -1, Transformation.identity(), null));
        var strap = STRAPS.computeIfAbsent(tool.getMaterial(1).getVariant(), id -> MaterialModel.getMaterialSprite(Material::sprite, STRAP, id));
        var vertices = ItemRenderer.getFoilBufferDirect(buffers, RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS), false, stack.hasFoil());
        boolean slim = "slim".equals(player.getModelName());
        float center = TinkerWatchGeometry.center(slim, arm);
        pose.pushPose();
        try {
            armPart.translateAndRotate(pose);
            if ((Object) armPart instanceof UltramanArmBone bone && bone.miztinker$getForearm() != null) {
                pose.translate(0, UltramanPose.ELBOW_Y / 16, 0);
                pose.mulPose(new org.joml.Quaternionf(bone.miztinker$getForearm()));
                pose.translate(0, -UltramanPose.ELBOW_Y / 16, 0);
            }
            pose.translate(center / 16, 0, 0);
            // Four walls rather than a filled cube: the cuff goes around the skin/sleeve.
            for (var box : TinkerWatchGeometry.cuff(slim)) box(pose, vertices, box.x0(), box.y0(), box.z0(), box.x1(), box.y1(), box.z1(), strap, light);
            TinkerWatchGeometry.poseDial(pose, slim, arm);
            for (var quad : dial) vertices.putBulkData(pose.last(), quad, 1, 1, 1, light, OverlayTexture.NO_OVERLAY);
        } finally { pose.popPose(); }
    }

    private static void box(PoseStack pose, VertexConsumer out, float x0, float y0, float z0,
                            float x1, float y1, float z1, MaterialRenderInfo.TintedSprite material, int light) {
        float[][] p = {{x0,y0,z0},{x1,y0,z0},{x1,y1,z0},{x0,y1,z0},
                {x0,y0,z1},{x1,y0,z1},{x1,y1,z1},{x0,y1,z1}};
        int[][] faces = {{0,3,2,1},{5,6,7,4},{4,7,3,0},{1,2,6,5},{4,0,1,5},{3,7,6,2}};
        float[][] normals = {{0,0,-1},{0,0,1},{-1,0,0},{1,0,0},{0,-1,0},{0,1,0}};
        TextureAtlasSprite sprite = material.sprite();
        float u0 = sprite.getU(5.5), u1 = sprite.getU(10.5), v0 = sprite.getV(1.5), v1 = sprite.getV(3.5);
        float[][] uv = {{u0,v0},{u0,v1},{u1,v1},{u1,v0}};
        int color = material.color();
        if (material.emissivity() > 0) {
            int emission = material.emissivity() << 4;
            light = Math.max(light & 65535, emission) | Math.max(light >>> 16, emission) << 16;
        }
        for (int f = 0; f < faces.length; f++) for (int v = 0; v < 4; v++) {
            float[] point = p[faces[f][v]], normal = normals[f];
            out.vertex(pose.last().pose(), point[0] / 16, point[1] / 16, point[2] / 16)
                    .color((color >> 16) & 255, (color >> 8) & 255, color & 255, 255)
                    .uv(uv[v][0], uv[v][1]).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
                    .normal(pose.last().normal(), normal[0], normal[1], normal[2]).endVertex();
        }
    }
}
