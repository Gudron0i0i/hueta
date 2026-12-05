package com.example.caracal.client;

import com.example.caracal.entity.CaracalEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

public class CaracalModel extends EntityModel<CaracalEntity> {
    private final ModelPart body, head, legFL, legFR, legBL, legBR, tail;

    public CaracalModel(ModelPart root) {
        this.body = root.getChild("body");
        this.head = body.getChild("head");
        this.legFL = body.getChild("leg_fl");
        this.legFR = body.getChild("leg_fr");
        this.legBL = body.getChild("leg_bl");
        this.legBR = body.getChild("leg_br");
        this.tail = body.getChild("tail");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body",
            CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4, -3, -3, 8, 6, 6)
                .texOffs(0, 14).addBox(-5, -2, -3.5F, 4, 5, 7),
            PartPose.offset(0, 14, 0));

        PartDefinition head = body.addOrReplaceChild("head",
            CubeListBuilder.create()
                .texOffs(0, 27).addBox(-4, -2, -3, 5, 5, 6)
                .texOffs(24, 27).addBox(-6, 0, -2, 2, 2, 4)
                .texOffs(40, 0).addBox(-3, -7, -3, 2, 5, 2)
                .texOffs(40, 0).addBox(-3, -7, 1, 2, 5, 2)
                .texOffs(48, 0).addBox(-2.8F, -5, -2.5F, 1, 2, 1)
                .texOffs(48, 0).addBox(-2.8F, -5, 1.5F, 1, 2, 1),
            PartPose.offset(-4, -1, 0));

        addLeg(body, "leg_fl", -3, 1, -2);
        addLeg(body, "leg_fr", -3, 1, 2);
        addLeg(body, "leg_bl", 3, 1, -2);
        addLeg(body, "leg_br", 3, 1, 2);

        body.addOrReplaceChild("tail",
            CubeListBuilder.create()
                .texOffs(28, 14).addBox(0, -1, -1, 5, 2, 2)
                .texOffs(28, 20).addBox(4, -1, -1, 3, 2, 2)
                .texOffs(40, 20).addBox(6, -1, -1, 2, 2, 2),
            PartPose.offset(4, -1, 0));
        return LayerDefinition.create(mesh, 64, 64);
    }

    private static void addLeg(PartDefinition body, String name, float x, float y, float z) {
        body.addOrReplaceChild(name,
            CubeListBuilder.create()
                .texOffs(32, 27).addBox(-1, 0, -1, 2, 5, 2)
                .texOffs(40, 27).addBox(-1.2F, 4, -1.2F, 2.4F, 1.5F, 2.4F),
            PartPose.offset(x, y, z));
    }

    @Override
    public void setupAnim(CaracalEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        head.yRot = netHeadYaw * ((float)Math.PI / 180F);
        head.xRot = headPitch * ((float)Math.PI / 180F);
        legFL.xRot = Mth.cos(limbSwing * 0.6662F) * 1.2F * limbSwingAmount;
        legBR.xRot = legFL.xRot;
        legFR.xRot = Mth.cos(limbSwing * 0.6662F + (float)Math.PI) * 1.2F * limbSwingAmount;
        legBL.xRot = legFR.xRot;
        tail.yRot = Mth.sin(ageInTicks * 0.12F) * 0.18F;

        int flip = entity.getFlipTicks();
        if (flip > 0) {
            float progress = 1.0F - (Math.min(flip, 36) / 36.0F);
            body.xRot = progress * Mth.TWO_PI;
        } else {
            body.xRot = 0.0F;
        }
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer,
                               int packedLight, int packedOverlay,
                               float red, float green, float blue, float alpha) {
        body.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
    }
}
