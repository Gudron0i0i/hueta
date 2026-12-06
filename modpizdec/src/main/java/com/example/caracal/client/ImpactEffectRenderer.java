package com.example.caracal.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public class ImpactEffectRenderer {
    private static final int TOTAL_TICKS = 90;

    private static final class ActiveImpact {
        final double x;
        final double y;
        final double z;
        int ageTicks = 0;

        ActiveImpact(double x, double y, double z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }

    private static final List<ActiveImpact> IMPACTS = new ArrayList<>();

    public static void trigger(double x, double y, double z) {
        IMPACTS.add(new ActiveImpact(x, y, z));
    }

    public static void tick(Minecraft client) {
        if (client.isPaused()) return;
        Iterator<ActiveImpact> it = IMPACTS.iterator();
        while (it.hasNext()) {
            ActiveImpact impact = it.next();
            impact.ageTicks++;
            if (impact.ageTicks <= 24 && client.player != null) {
                double distSq = client.player.distanceToSqr(impact.x, impact.y, impact.z);
                if (distSq < 96.0D * 96.0D) {
                    float falloff = 1.0F - (float) (Math.sqrt(distSq) / 96.0D);
                    float strength = (1.0F - (impact.ageTicks / 24.0F)) * falloff * 1.4F;
                    float yawJitter = ((impact.ageTicks & 1) == 0 ? 1.0F : -1.0F) * strength * 1.6F;
                    float pitchJitter = ((impact.ageTicks % 3 == 0) ? 1.0F : -0.7F) * strength * 1.2F;
                    client.player.setYRot(client.player.getYRot() + yawJitter);
                    client.player.setXRot(Mth.clamp(client.player.getXRot() + pitchJitter, -90.0F, 90.0F));
                }
            }
            if (impact.ageTicks >= TOTAL_TICKS) {
                it.remove();
            }
        }
    }

    public static void renderWorld(WorldRenderContext context) {
        if (IMPACTS.isEmpty()) return;

        PoseStack poseStack = context.matrixStack();
        Vec3 camPos = context.camera().getPosition();
        float tickDelta = context.tickDelta();

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        for (ActiveImpact impact : IMPACTS) {
            float time = impact.ageTicks + tickDelta;
            if (time >= TOTAL_TICKS) continue;

            poseStack.pushPose();
            poseStack.translate(impact.x - camPos.x, impact.y - camPos.y, impact.z - camPos.z);
            Matrix4f matrix = poseStack.last().pose();

            float progress = Mth.clamp(time / TOTAL_TICKS, 0.0F, 1.0F);
            float fadeOut = progress > 0.72F ? 1.0F - ((progress - 0.72F) / 0.28F) : 1.0F;
            float fadeIn = Mth.clamp(time / 6.0F, 0.0F, 1.0F);
            float alphaScale = fadeIn * fadeOut;

            Tesselator tesselator = Tesselator.getInstance();
            BufferBuilder buffer = tesselator.getBuilder();
            buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

            // 1. Expanding monochrome -> crimson dome & orbital shockwave arcs
            float shockRadius = 4.0F + Mth.sqrt(Math.min(time, 30.0F) / 30.0F) * 44.0F;
            boolean monochromePhase = time < 7.0F;
            if (monochromePhase) {
                float wAlpha = (1.0F - time / 7.0F) * 0.75F;
                addWireDome(buffer, matrix, shockRadius * 0.85F, 1.0F, 1.0F, 1.0F, wAlpha);
            } else {
                // Crimson atmospheric dome
                addDomeShell(buffer, matrix, 58.0F, 0.78F, 0.14F, 0.04F, 0.28F * alphaScale);
                // Tilted dark/orange energy ring arcs across sky (like frames 2-5)
                addTiltedArcRing(buffer, matrix, 42.0F, 0.45F, 0.35F, 0.12F, 0.04F, 0.02F, 0.65F * alphaScale, time * 0.02F);
                addTiltedArcRing(buffer, matrix, 36.0F, -0.52F, 0.25F, 0.95F, 0.45F, 0.15F, 0.55F * alphaScale, -time * 0.025F);
            }

            // 2. Central towering Impact spire (flares wider toward top)
            float spireGrow = Mth.clamp(time / 8.0F, 0.15F, 1.0F);
            float spireHeight = 96.0F * spireGrow;
            // Outer glowing orange-red sheath
            addSpire(buffer, matrix, 1.8F, 2.9F, 6.4F, spireHeight,
                1.0F, 0.34F, 0.05F, 0.58F * alphaScale);
            // Core dark silhouette spire
            addSpire(buffer, matrix, 1.05F, 1.75F, 4.1F, spireHeight,
                0.04F, 0.02F, 0.03F, 0.92F * alphaScale);

            // 3. Expanding rising shockwave rings around spire
            for (int r = 0; r < 3; r++) {
                float ringAge = (time + r * 10.0F) % 34.0F;
                float ringT = ringAge / 34.0F;
                float ringY = 1.0F + ringT * 65.0F;
                float ringRad = 3.5F + ringT * 26.0F;
                float ringA = (1.0F - ringT) * 0.7F * alphaScale;
                addHorizontalRing(buffer, matrix, ringY, ringRad, 0.55F, 1.0F, 0.45F, 0.12F, ringA);
            }

            // 4. Glowing orange centerpiece hex + expanding ground hexagonal shockwave grid
            float hexAlpha = 0.85F * alphaScale;
            addFilledHex(buffer, matrix, 0.0F, 0.12F, 0.0F, 3.6F, 1.0F, 0.42F, 0.08F, hexAlpha);
            addHexOutline(buffer, matrix, 0.0F, 0.14F, 0.0F, 3.8F, 0.22F, 1.0F, 0.96F, 0.88F, hexAlpha);

            float gridExpand = Mth.clamp(time / 16.0F, 0.1F, 1.0F);
            float hexStep = 7.4F;
            int ringCount = 5;
            for (int q = -ringCount; q <= ringCount; q++) {
                for (int r = -ringCount; r <= ringCount; r++) {
                    if (Math.abs(q + r) > ringCount) continue;
                    float hx = hexStep * (1.5F * q);
                    float hz = hexStep * ((float) Math.sqrt(3.0) * (r + q * 0.5F));
                    float dist = Mth.sqrt(hx * hx + hz * hz);
                    if (dist > 36.0F * gridExpand || dist < 1.5F) continue;
                    float cellAlpha = (1.0F - dist / 40.0F) * 0.65F * alphaScale;
                    if (monochromePhase) {
                        addHexOutline(buffer, matrix, hx, 0.16F, hz, 3.9F, 0.18F, 1.0F, 1.0F, 1.0F, cellAlpha);
                    } else {
                        addHexOutline(buffer, matrix, hx, 0.16F, hz, 3.9F, 0.18F, 1.0F, 0.72F, 0.38F, cellAlpha);
                    }
                }
            }

            tesselator.end();
            poseStack.popPose();
        }

        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    public static void renderHud(GuiGraphics guiGraphics, float tickDelta) {
        if (IMPACTS.isEmpty()) return;

        ActiveImpact impact = IMPACTS.get(IMPACTS.size() - 1);
        float time = impact.ageTicks + tickDelta;
        if (time >= TOTAL_TICKS) return;

        int w = guiGraphics.guiWidth();
        int h = guiGraphics.guiHeight();
        Minecraft mc = Minecraft.getInstance();

        // 1. Opening white glitch scanline flash (ticks 0..7)
        if (time < 7.0F) {
            float flash = 1.0F - (time / 7.0F);
            int bgAlpha = (int) (flash * 195.0F);
            guiGraphics.fill(0, 0, w, h, (bgAlpha << 24) | 0xFFFFFF);

            int seed = (int) (time * 13.0F);
            for (int i = 0; i < 18; i++) {
                int y = ((seed * 37 + i * 53) & 0x7FFF) % Math.max(1, h);
                int barH = 2 + (i % 4);
                int barColor = (i % 3 == 0) ? 0x9933EEFF : (i % 3 == 1 ? 0xAAFF5511 : 0xCCFFFFFF);
                int barX = ((seed * 17 + i * 97) & 0x7FFF) % Math.max(1, w / 2);
                int barW = w / 4 + ((i * 71) % Math.max(1, w / 2));
                guiGraphics.fill(barX, y, Math.min(w, barX + barW), Math.min(h, y + barH), barColor);
            }
            return;
        }

        float progress = Mth.clamp((time - 7.0F) / (TOTAL_TICKS - 7.0F), 0.0F, 1.0F);
        float hudAlpha = Mth.clamp((time - 7.0F) / 6.0F, 0.0F, 1.0F) *
            (progress > 0.72F ? 1.0F - ((progress - 0.72F) / 0.28F) : 1.0F);
        int aByte = Mth.clamp((int) (hudAlpha * 255.0F), 0, 255);
        if (aByte <= 2) return;

        // 2. Crimson halftone / edge atmospheric tint
        int tintAlpha = Mth.clamp((int) (hudAlpha * 68.0F), 0, 255);
        guiGraphics.fill(0, 0, w, h, (tintAlpha << 24) | 0xC83208);

        int dotAlpha = Mth.clamp((int) (hudAlpha * 42.0F), 0, 255);
        int dotColor = (dotAlpha << 24) | 0x180400;
        int step = 12;
        for (int y = 0; y < h; y += step) {
            int offset = ((y / step) & 1) * (step / 2);
            for (int x = offset; x < w; x += step) {
                // Keep central title region cleaner
                if (Math.abs(x - w / 2) < w * 0.22F && Math.abs(y - h / 2) < h * 0.16F) continue;
                guiGraphics.fill(x, y, x + 3, y + 3, dotColor);
            }
        }

        // 3. Minimalist L-shaped HUD corner brackets (like the video)
        int bracketCol = (Mth.clamp((int) (hudAlpha * 215.0F), 0, 255) << 24) | 0xF5EFE6;
        int bxL = (int) (w * 0.13F);
        int bxR = (int) (w * 0.87F);
        int byTop = (int) (h * 0.24F);
        int byBot = (int) (h * 0.56F);
        int arm = 26;
        guiGraphics.fill(bxL, byTop, bxL + 2, byBot, bracketCol);
        guiGraphics.fill(bxL, byBot - 2, bxL + arm, byBot, bracketCol);
        guiGraphics.fill(bxR - 2, byTop, bxR, byBot, bracketCol);
        guiGraphics.fill(bxR - arm, byBot - 2, bxR, byBot, bracketCol);

        // 4. Centered "BLYAAAAA" title + divider + subtitle
        int cx = w / 2;
        int cy = h / 2 - 14;
        int bandAlpha = Mth.clamp((int) (hudAlpha * 95.0F), 0, 255);
        guiGraphics.fill(cx - 115, cy - 10, cx + 115, cy + 32, (bandAlpha << 24) | 0x1A0602);

        PoseStack pose = guiGraphics.pose();
        pose.pushPose();
        pose.translate(cx, cy, 0.0F);
        pose.scale(1.85F, 1.85F, 1.0F);
        int titleCol = (aByte << 24) | 0xFFF4EC;
        guiGraphics.drawCenteredString(mc.font, "BLYAAAAA", 0, 0, titleCol);
        pose.popPose();

        int lineCol = (Mth.clamp((int) (hudAlpha * 185.0F), 0, 255) << 24) | 0xFFCCAA;
        guiGraphics.fill(cx - 72, cy + 19, cx + 72, cy + 20, lineCol);

        int subCol = (Mth.clamp((int) (hudAlpha * 190.0F), 0, 255) << 24) | 0xFFD9C2;
        guiGraphics.drawCenteredString(mc.font, "CARACAL  //  SPIRE STANDING", cx, cy + 24, subCol);
    }

    private static void addSpire(BufferBuilder buf, Matrix4f m,
                                 float rBottom, float rMid, float rTop, float height,
                                 float red, float green, float blue, float alpha) {
        int segs = 12;
        float midY = height * 0.45F;
        for (int i = 0; i < segs; i++) {
            double a0 = (Math.PI * 2.0 * i) / segs;
            double a1 = (Math.PI * 2.0 * (i + 1)) / segs;
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);

            // Lower half
            buf.vertex(m, c0 * rBottom, 0.0F, s0 * rBottom).color(red, green, blue, alpha).endVertex();
            buf.vertex(m, c1 * rBottom, 0.0F, s1 * rBottom).color(red, green, blue, alpha).endVertex();
            buf.vertex(m, c1 * rMid, midY, s1 * rMid).color(red, green, blue, alpha).endVertex();
            buf.vertex(m, c0 * rMid, midY, s0 * rMid).color(red, green, blue, alpha).endVertex();

            // Upper flared half
            buf.vertex(m, c0 * rMid, midY, s0 * rMid).color(red, green, blue, alpha).endVertex();
            buf.vertex(m, c1 * rMid, midY, s1 * rMid).color(red, green, blue, alpha).endVertex();
            buf.vertex(m, c1 * rTop, height, s1 * rTop).color(red, green, blue, alpha * 0.45F).endVertex();
            buf.vertex(m, c0 * rTop, height, s0 * rTop).color(red, green, blue, alpha * 0.45F).endVertex();
        }
    }

    private static void addDomeShell(BufferBuilder buf, Matrix4f m, float radius,
                                     float red, float green, float blue, float alpha) {
        int stacks = 6;
        int slices = 16;
        for (int i = 0; i < stacks; i++) {
            float phi0 = (float) (Math.PI * 0.5 * i / stacks);
            float phi1 = (float) (Math.PI * 0.5 * (i + 1) / stacks);
            float y0 = Mth.sin(phi0) * radius;
            float y1 = Mth.sin(phi1) * radius;
            float r0 = Mth.cos(phi0) * radius;
            float r1 = Mth.cos(phi1) * radius;
            for (int j = 0; j < slices; j++) {
                float th0 = (float) (Math.PI * 2.0 * j / slices);
                float th1 = (float) (Math.PI * 2.0 * (j + 1) / slices);
                float c0 = Mth.cos(th0), s0 = Mth.sin(th0);
                float c1 = Mth.cos(th1), s1 = Mth.sin(th1);

                buf.vertex(m, c0 * r0, y0, s0 * r0).color(red, green, blue, alpha).endVertex();
                buf.vertex(m, c1 * r0, y0, s1 * r0).color(red, green, blue, alpha).endVertex();
                buf.vertex(m, c1 * r1, y1, s1 * r1).color(red, green, blue, alpha * 0.7F).endVertex();
                buf.vertex(m, c0 * r1, y1, s0 * r1).color(red, green, blue, alpha * 0.7F).endVertex();
            }
        }
    }

    private static void addWireDome(BufferBuilder buf, Matrix4f m, float radius,
                                    float red, float green, float blue, float alpha) {
        for (int s = 1; s <= 4; s++) {
            float phi = (float) (Math.PI * 0.44 * s / 4.0);
            addHorizontalRing(buf, m, Mth.sin(phi) * radius, Mth.cos(phi) * radius, 0.35F, red, green, blue, alpha);
        }
    }

    private static void addHorizontalRing(BufferBuilder buf, Matrix4f m, float y, float radius, float thickness,
                                          float red, float green, float blue, float alpha) {
        int segs = 24;
        float rIn = Math.max(0.1F, radius - thickness);
        float rOut = radius + thickness;
        for (int i = 0; i < segs; i++) {
            double a0 = (Math.PI * 2.0 * i) / segs;
            double a1 = (Math.PI * 2.0 * (i + 1)) / segs;
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            buf.vertex(m, c0 * rIn, y, s0 * rIn).color(red, green, blue, alpha).endVertex();
            buf.vertex(m, c1 * rIn, y, s1 * rIn).color(red, green, blue, alpha).endVertex();
            buf.vertex(m, c1 * rOut, y, s1 * rOut).color(red, green, blue, alpha).endVertex();
            buf.vertex(m, c0 * rOut, y, s0 * rOut).color(red, green, blue, alpha).endVertex();
        }
    }

    private static void addTiltedArcRing(BufferBuilder buf, Matrix4f m, float radius, float tiltX, float tiltZ,
                                         float red, float green, float blue, float alpha, float rotOffset) {
        int segs = 24;
        float halfW = 0.45F;
        for (int i = 0; i < segs; i++) {
            double a0 = (Math.PI * 2.0 * i) / segs + rotOffset;
            double a1 = (Math.PI * 2.0 * (i + 1)) / segs + rotOffset;
            float x0 = (float) Math.cos(a0) * radius;
            float z0 = (float) Math.sin(a0) * radius;
            float y0 = 18.0F + x0 * tiltX + z0 * tiltZ;
            float x1 = (float) Math.cos(a1) * radius;
            float z1 = (float) Math.sin(a1) * radius;
            float y1 = 18.0F + x1 * tiltX + z1 * tiltZ;

            buf.vertex(m, x0, y0 - halfW, z0).color(red, green, blue, alpha).endVertex();
            buf.vertex(m, x1, y1 - halfW, z1).color(red, green, blue, alpha).endVertex();
            buf.vertex(m, x1, y1 + halfW, z1).color(red, green, blue, alpha).endVertex();
            buf.vertex(m, x0, y0 + halfW, z0).color(red, green, blue, alpha).endVertex();
        }
    }

    private static void addFilledHex(BufferBuilder buf, Matrix4f m, float cx, float y, float cz, float radius,
                                     float red, float green, float blue, float alpha) {
        for (int i = 0; i < 6; i++) {
            double a0 = Math.PI / 3.0 * i;
            double a1 = Math.PI / 3.0 * (i + 1);
            float x0 = cx + (float) Math.cos(a0) * radius;
            float z0 = cz + (float) Math.sin(a0) * radius;
            float x1 = cx + (float) Math.cos(a1) * radius;
            float z1 = cz + (float) Math.sin(a1) * radius;
            buf.vertex(m, cx, y, cz).color(red, green, blue, alpha).endVertex();
            buf.vertex(m, x0, y, z0).color(red, green, blue, alpha).endVertex();
            buf.vertex(m, x1, y, z1).color(red, green, blue, alpha).endVertex();
            buf.vertex(m, cx, y, cz).color(red, green, blue, alpha).endVertex();
        }
    }

    private static void addHexOutline(BufferBuilder buf, Matrix4f m, float cx, float y, float cz,
                                      float radius, float width,
                                      float red, float green, float blue, float alpha) {
        float rIn = Math.max(0.1F, radius - width);
        float rOut = radius + width;
        for (int i = 0; i < 6; i++) {
            double a0 = Math.PI / 3.0 * i;
            double a1 = Math.PI / 3.0 * (i + 1);
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            buf.vertex(m, cx + c0 * rIn, y, cz + s0 * rIn).color(red, green, blue, alpha).endVertex();
            buf.vertex(m, cx + c1 * rIn, y, cz + s1 * rIn).color(red, green, blue, alpha).endVertex();
            buf.vertex(m, cx + c1 * rOut, y, cz + s1 * rOut).color(red, green, blue, alpha).endVertex();
            buf.vertex(m, cx + c0 * rOut, y, cz + s0 * rOut).color(red, green, blue, alpha).endVertex();
        }
    }
}
