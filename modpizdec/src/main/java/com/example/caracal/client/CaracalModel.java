package com.example.caracal.client;

import com.example.caracal.entity.CaracalEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

public class CaracalModel extends EntityModel<CaracalEntity> {
    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart earLeft;
    private final ModelPart earRight;
    private final ModelPart legFL;
    private final ModelPart legFR;
    private final ModelPart legBL;
    private final ModelPart legBR;
    private final ModelPart tail;
    private final ModelPart tailTip;

    private float redTint = 1.0F;
    private float greenTint = 1.0F;
    private float blueTint = 1.0F;

    public CaracalModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = body.getChild("head");
        this.earLeft = head.getChild("ear_left");
        this.earRight = head.getChild("ear_right");
        this.tail = body.getChild("tail");
        this.tailTip = tail.getChild("tail_tip");
        this.legFL = body.getChild("leg_fl");
        this.legFR = body.getChild("leg_fr");
        this.legBL = body.getChild("leg_bl");
        this.legBR = body.getChild("leg_br");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // Oriented along -Z (forward) in standard Minecraft coordinates.
        PartDefinition body = root.addOrReplaceChild("body",
            CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3.0F, -2.5F, -5.5F, 6.0F, 5.0F, 11.0F)
                .texOffs(34, 0).addBox(-3.0F, -2.0F, -6.2F, 6.0F, 4.0F, 3.0F, new CubeDeformation(0.25F))
                .texOffs(34, 7).addBox(-3.0F, -2.7F, 2.0F, 6.0F, 5.0F, 4.0F, new CubeDeformation(0.2F)),
            PartPose.offset(0.0F, 14.5F, 0.0F));

        PartDefinition head = body.addOrReplaceChild("head",
            CubeListBuilder.create()
                .texOffs(22, 16).addBox(-2.0F, -1.2F, -1.5F, 4.0F, 3.0F, 3.0F)
                .texOffs(0, 16).addBox(-3.0F, -4.5F, -4.5F, 6.0F, 5.0F, 5.0F)
                .texOffs(36, 16).addBox(-1.5F, -2.0F, -6.0F, 3.0F, 2.0F, 2.0F, new CubeDeformation(0.05F))
                .texOffs(46, 16).addBox(-1.0F, -2.1F, -6.45F, 2.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F)),
            PartPose.offset(0.0F, -2.0F, -5.8F));

        head.addOrReplaceChild("ear_left",
            CubeListBuilder.create()
                .texOffs(0, 26).addBox(-1.0F, -2.6F, -0.5F, 2.0F, 3.0F, 1.0F)
                .texOffs(6, 26).addBox(-1.0F, -4.2F, -0.4F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.2F))
                .texOffs(12, 26).addBox(-0.5F, -6.0F, -0.15F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.1F)),
            PartPose.offsetAndRotation(-2.2F, -4.2F, -1.8F, 0.08F, 0.14F, -0.22F));

        head.addOrReplaceChild("ear_right",
            CubeListBuilder.create()
                .texOffs(0, 26).addBox(-1.0F, -2.6F, -0.5F, 2.0F, 3.0F, 1.0F)
                .texOffs(6, 26).addBox(-1.0F, -4.2F, -0.4F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.2F))
                .texOffs(12, 26).addBox(-0.5F, -6.0F, -0.15F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.1F)),
            PartPose.offsetAndRotation(2.2F, -4.2F, -1.8F, 0.08F, -0.14F, 0.22F));

        addLeg(body, "leg_fl", -2.0F, 2.5F, -4.2F);
        addLeg(body, "leg_fr", 2.0F, 2.5F, -4.2F);
        addLeg(body, "leg_bl", -2.0F, 2.5F, 4.3F);
        addLeg(body, "leg_br", 2.0F, 2.5F, 4.3F);

        PartDefinition tail = body.addOrReplaceChild("tail",
            CubeListBuilder.create()
                .texOffs(16, 32).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 4.0F),
            PartPose.offsetAndRotation(0.0F, -1.5F, 5.5F, -0.45F, 0.0F, 0.0F));

        tail.addOrReplaceChild("tail_tip",
            CubeListBuilder.create()
                .texOffs(28, 32).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.15F)),
            PartPose.offsetAndRotation(0.0F, 0.0F, 3.7F, -0.25F, 0.0F, 0.0F));

        return LayerDefinition.create(mesh, 64, 64);
    }

    private static void addLeg(PartDefinition body, String name, float x, float y, float z) {
        body.addOrReplaceChild(name,
            CubeListBuilder.create()
                .texOffs(0, 32).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 6.0F, 2.0F)
                .texOffs(8, 32).addBox(-1.0F, 5.9F, -1.35F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.2F)),
            PartPose.offset(x, y, z));
    }

    @Override
    public void setupAnim(CaracalEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        head.yRot = netHeadYaw * ((float) Math.PI / 180F);
        head.xRot = headPitch * ((float) Math.PI / 180F);

        float earTwitch = Mth.sin(ageInTicks * 0.14F) * 0.04F;
        earLeft.zRot = -0.22F - earTwitch;
        earRight.zRot = 0.22F + earTwitch;

        if (entity.isInSittingPose()) {
            body.y = 18.0F;
            body.xRot = -0.25F;
            head.xRot += 0.22F;
            legFL.xRot = 0.25F;
            legFR.xRot = 0.25F;
            legBL.xRot = -1.15F;
            legBR.xRot = -1.15F;
            tail.xRot = 0.35F;
            tail.yRot = Mth.sin(ageInTicks * 0.1F) * 0.25F;
            tailTip.yRot = Mth.sin(ageInTicks * 0.1F - 0.6F) * 0.2F;
        } else {
            body.y = 14.5F;
            body.xRot = 0.0F;
            legFL.xRot = Mth.cos(limbSwing * 0.6662F) * 1.15F * limbSwingAmount;
            legBR.xRot = legFL.xRot;
            legFR.xRot = Mth.cos(limbSwing * 0.6662F + (float) Math.PI) * 1.15F * limbSwingAmount;
            legBL.xRot = legFR.xRot;
            tail.xRot = -0.45F + Mth.cos(limbSwing * 0.6662F) * 0.15F * limbSwingAmount;
            tail.yRot = Mth.sin(ageInTicks * 0.12F) * 0.22F;
            tailTip.yRot = Mth.sin(ageInTicks * 0.12F - 0.7F) * 0.25F;
        }

        int flip = entity.getFlipTicks();
        if (flip > 0) {
            float partialTick = Mth.clamp(ageInTicks - (float) entity.tickCount, 0.0F, 1.0F);
            float smoothFlip = Math.max(0.0F, flip - partialTick);
            float elapsed = (float) CaracalEntity.FLIP_DURATION_TICKS - smoothFlip;
            float backflipDuration = 18.0F;

            if (elapsed <= backflipDuration) {
                float progress = elapsed / backflipDuration;
                // Negative xRot pitches the head (-Z) up and backward over the body: true backflip.
                body.xRot = -progress * Mth.TWO_PI;
                body.y = 14.5F - Mth.sin(progress * (float) Math.PI) * 5.0F;
                head.xRot = -0.35F;
                head.yRot = 0.0F;
                legFL.xRot = -0.65F;
                legFR.xRot = -0.65F;
                legBL.xRot = 0.75F;
                legBR.xRot = 0.75F;
                tail.xRot = -0.15F;
            } else {
                body.xRot = 0.0F;
                body.y = 14.5F;
            }

            float charge = Mth.clamp(elapsed / (float) CaracalEntity.FLIP_DURATION_TICKS, 0.0F, 1.0F);
            float pulse = 0.5F + 0.5F * Mth.sin(elapsed * (0.45F + charge * 0.9F));
            float gb = Mth.lerp(charge, 0.52F, 0.08F) * (0.6F + 0.4F * (1.0F - pulse));
            this.redTint = 1.0F;
            this.greenTint = gb;
            this.blueTint = gb;
        } else {
            this.redTint = 1.0F;
            this.greenTint = 1.0F;
            this.blueTint = 1.0F;
        }
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer,
                               int packedLight, int packedOverlay,
                               float red, float green, float blue, float alpha) {
        root.render(poseStack, vertexConsumer, packedLight, packedOverlay,
            red * redTint, green * greenTint, blue * blueTint, alpha);
    }
}
