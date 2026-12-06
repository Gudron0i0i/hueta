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
    private static final int TOTAL_TICKS = 100;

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
            if (impact.ageTicks <= 44 && client.player != null) {
                double distSq = client.player.distanceToSqr(impact.x, impact.y, impact.z);
                if (distSq < 180.0D * 180.0D) {
                    float falloff = 1.0F - (float) (Math.sqrt(distSq) / 180.0D);
                    float t = impact.ageTicks / 44.0F;
                    float baseStrength = (1.0F - t * t) * falloff;
                    // Huge violent jolt in the first ~12 ticks, then heavy rumble
                    float burst = impact.ageTicks <= 12 ? 3.8F : 1.9F;
                    float strength = baseStrength * burst;

                    int k = impact.ageTicks;
                    float yawSign = ((k & 1) == 0 ? 1.0F : -1.0F) * (0.75F + 0.55F * Mth.sin(k * 2.7F));
                    float pitchSign = ((k % 3 == 0) ? 1.0F : -0.9F) * (0.7F + 0.5F * Mth.cos(k * 3.1F));

                    float yawJitter = yawSign * strength * 1.45F;
                    float pitchJitter = pitchSign * strength * 1.15F;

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
            float fadeIn = Mth.clamp(time / 4.0F, 0.0F, 1.0F);
            float alphaScale = fadeIn * fadeOut;

            Tesselator tesselator = Tesselator.getInstance();
            BufferBuilder buffer = tesselator.getBuilder();
            buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

            // 1. Opening monochrome wireframe blast -> intense crimson atmospheric dome + tilted orbital arcs
            float shockRadius = 6.0F + Mth.sqrt(Math.min(time, 36.0F) / 36.0F) * 76.0F;
            boolean monochromePhase = time < 8.5F;
            if (monochromePhase) {
                float wAlpha = (1.0F - time / 8.5F) * 0.92F;
                addWireDome(buffer, matrix, shockRadius * 0.92F, 1.0F, 1.0F, 1.0F, wAlpha);
                addHorizontalRing(buffer, matrix, 1.5F, shockRadius * 0.95F, 1.4F, 1.0F, 1.0F, 1.0F, wAlpha);
            } else {
                // Deep saturated crimson atmospheric sky dome
                addDomeShell(buffer, matrix, 86.0F, 0.88F, 0.14F, 0.03F, 0.34F * alphaScale);
                addDomeShell(buffer, matrix, 68.0F, 1.0F, 0.28F, 0.05F, 0.18F * alphaScale);

                // Multiple tilted high-energy arcs slicing the sky
                addTiltedArcRing(buffer, matrix, 64.0F, 0.45F, 0.35F, 0.06F, 0.02F, 0.02F, 0.82F * alphaScale, time * 0.026F);
                addTiltedArcRing(buffer, matrix, 56.0F, -0.52F, 0.25F, 1.0F, 0.44F, 0.08F, 0.78F * alphaScale, -time * 0.032F);
                addTiltedArcRing(buffer, matrix, 48.0F, 0.22F, -0.62F, 1.0F, 0.72F, 0.25F, 0.62F * alphaScale, time * 0.041F);
                addTiltedArcRing(buffer, matrix, 72.0F, -0.18F, -0.42F, 0.95F, 0.16F, 0.04F, 0.55F * alphaScale, -time * 0.018F);
            }

            // 2. Massive central towering Impact spire (138 blocks high, triple-layered + spiraling glitch ribbons)
            float spireGrow = Mth.clamp(time / 7.0F, 0.2F, 1.0F);
            float spireHeight = 138.0F * spireGrow;
            // Outer fiery atmospheric bloom
            addSpire(buffer, matrix, 4.2F, 6.4F, 13.5F, spireHeight,
                1.0F, 0.24F, 0.03F, 0.36F * alphaScale);
            // Mid vivid orange-gold sheath
            addSpire(buffer, matrix, 2.7F, 4.3F, 9.2F, spireHeight,
                1.0F, 0.48F, 0.08F, 0.68F * alphaScale);
            // Core pitch-black silhouette spire
            addSpire(buffer, matrix, 1.6F, 2.6F, 5.8F, spireHeight,
                0.03F, 0.01F, 0.02F, 0.96F * alphaScale);

            // Spiraling bright glitch ribbons climbing the spire
            for (int r = 0; r < 6; r++) {
                float angle = time * 0.18F + r * (float) (Math.PI / 3.0);
                float baseY = ((time * 3.8F + r * 20.0F) % spireHeight);
                float segH = 12.0F;
                float rAtY = Mth.lerp(baseY / Math.max(1.0F, spireHeight), 3.1F, 9.8F);
                float rx = Mth.cos(angle) * rAtY;
                float rz = Mth.sin(angle) * rAtY;
                addVerticalBeam(buffer, matrix, rx, baseY, rz, 0.45F, segH,
                    1.0F, 0.85F, 0.45F, 0.85F * alphaScale);
            }

            // 3. Five fast-expanding shockwave rings ascending the spire
            for (int r = 0; r < 5; r++) {
                float ringAge = (time + r * 7.5F) % 36.0F;
                float ringT = ringAge / 36.0F;
                float ringY = 1.2F + ringT * 105.0F;
                float ringRad = 5.0F + ringT * 46.0F;
                float ringA = (1.0F - ringT) * 0.88F * alphaScale;
                addHorizontalRing(buffer, matrix, ringY, ringRad, 0.95F, 1.0F, 0.52F, 0.14F, ringA);
            }

            // 4. Blazing centerpiece hex + massive 100x100 ground hexagonal shockwave grid
            float hexAlpha = 0.95F * alphaScale;
            addFilledHex(buffer, matrix, 0.0F, 0.15F, 0.0F, 6.2F, 1.0F, 0.45F, 0.06F, hexAlpha);
            addFilledHex(buffer, matrix, 0.0F, 0.18F, 0.0F, 3.6F, 1.0F, 0.92F, 0.65F, hexAlpha);
            addHexOutline(buffer, matrix, 0.0F, 0.22F, 0.0F, 6.6F, 0.42F, 1.0F, 0.96F, 0.88F, hexAlpha);

            float gridExpand = Mth.clamp(time / 14.0F, 0.12F, 1.0F);
            float waveFrontDist = (time * 4.2F) % 70.0F;
            float hexStep = 9.0F;
            int ringCount = 7;
            for (int q = -ringCount; q <= ringCount; q++) {
                for (int r = -ringCount; r <= ringCount; r++) {
                    if (Math.abs(q + r) > ringCount) continue;
                    float hx = hexStep * (1.5F * q);
                    float hz = hexStep * ((float) Math.sqrt(3.0) * (r + q * 0.5F));
                    float dist = Mth.sqrt(hx * hx + hz * hz);
                    if (dist > 64.0F * gridExpand || dist < 2.0F) continue;

                    float waveBoost = Math.max(0.0F, 1.0F - Math.abs(dist - waveFrontDist) / 10.0F);
                    float cellAlpha = ((1.0F - dist / 68.0F) * 0.65F + waveBoost * 0.35F) * alphaScale;
                    if (monochromePhase) {
                        addHexOutline(buffer, matrix, hx, 0.20F, hz, 4.9F, 0.28F, 1.0F, 1.0F, 1.0F, cellAlpha);
                    } else {
                        float g = 0.48F + waveBoost * 0.45F;
                        float b = 0.16F + waveBoost * 0.65F;
                        addHexOutline(buffer, matrix, hx, 0.20F, hz, 4.9F, 0.28F + waveBoost * 0.16F, 1.0F, g, b, cellAlpha);
                    }

                    // Occasional glowing vertical glitch pillars on grid intersections
                    if (((q * 7 + r * 13) & 7) == 0 && time < 55.0F) {
                        float colH = 6.0F + 10.0F * waveBoost + ((q + r) & 3) * 3.0F;
                        addVerticalBeam(buffer, matrix, hx, 0.2F, hz, 0.24F, colH,
                            1.0F, 0.55F, 0.15F, cellAlpha * 0.75F);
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

        // 1. Opening blinding white + chromatic RGB glitch scanlines (ticks 0..8.5)
        if (time < 8.5F) {
            float flash = 1.0F - (time / 8.5F);
            int bgAlpha = Mth.clamp((int) (flash * 235.0F), 0, 255);
            guiGraphics.fill(0, 0, w, h, (bgAlpha << 24) | 0xFFFFFF);

            int seed = (int) (time * 19.0F);
            for (int i = 0; i < 34; i++) {
                int y = ((seed * 37 + i * 53) & 0x7FFF) % Math.max(1, h);
                int barH = 2 + (i % 7);
                int barColor = switch (i % 5) {
                    case 0 -> 0xCC00FFFF;
                    case 1 -> 0xCCFF3300;
                    case 2 -> 0xCCFF0066;
                    case 3 -> 0xD80A0404;
                    default -> 0xE6FFFFFF;
                };
                int barX = ((seed * 17 + i * 97) & 0x7FFF) % Math.max(1, w / 2);
                int barW = w / 3 + ((i * 71) % Math.max(1, (w * 2) / 3));
                guiGraphics.fill(barX, y, Math.min(w, barX + barW), Math.min(h, y + barH), barColor);
            }

            // Vertical glitch block slices
            for (int v = 0; v < 8; v++) {
                int vx = ((seed * 61 + v * 131) & 0x7FFF) % Math.max(1, w);
                int vw = 4 + (v % 12);
                int vy = ((seed * 29 + v * 47) & 0x7FFF) % Math.max(1, h / 2);
                int vh = h / 4 + ((v * 59) % Math.max(1, h / 2));
                int vCol = (v & 1) == 0 ? 0x99000000 : 0xAAFF5500;
                guiGraphics.fill(vx, vy, Math.min(w, vx + vw), Math.min(h, vy + vh), vCol);
            }
            return;
        }

        float progress = Mth.clamp((time - 8.5F) / (TOTAL_TICKS - 8.5F), 0.0F, 1.0F);
        float hudAlpha = Mth.clamp((time - 8.5F) / 4.5F, 0.0F, 1.0F) *
            (progress > 0.72F ? 1.0F - ((progress - 0.72F) / 0.28F) : 1.0F);
        int aByte = Mth.clamp((int) (hudAlpha * 255.0F), 0, 255);
        if (aByte <= 2) return;

        // 60fps violent HUD shake decaying over time
        float shakeDecay = Math.max(0.0F, 1.0F - (time - 8.5F) / 48.0F);
        float shakeAmp = shakeDecay * shakeDecay * 14.0F + 0.6F * hudAlpha;
        float shakeX = Mth.sin(time * 9.3F) * shakeAmp + Mth.cos(time * 17.7F) * (shakeAmp * 0.45F);
        float shakeY = Mth.cos(time * 11.1F) * (shakeAmp * 0.85F) + Mth.sin(time * 21.3F) * (shakeAmp * 0.35F);

        // 2. Saturated crimson-orange atmospheric tint + vignette bars + halftone edge dots
        float pulse = 0.85F + 0.15F * Mth.sin(time * 1.4F);
        int tintAlpha = Mth.clamp((int) (hudAlpha * 92.0F * pulse), 0, 255);
        guiGraphics.fill(0, 0, w, h, (tintAlpha << 24) | 0xD62E04);

        // Top & bottom dark cinematic/crimson vignette strips
        int vigAlpha = Mth.clamp((int) (hudAlpha * 115.0F), 0, 255);
        int vigCol = (vigAlpha << 24) | 0x120200;
        guiGraphics.fill(0, 0, w, (int) (h * 0.09F), vigCol);
        guiGraphics.fill(0, (int) (h * 0.91F), w, h, vigCol);

        // Halftone dot matrix around edges
        int dotAlpha = Mth.clamp((int) (hudAlpha * 64.0F), 0, 255);
        int dotColor = (dotAlpha << 24) | 0x160300;
        int step = 10;
        for (int y = 0; y < h; y += step) {
            int offset = ((y / step) & 1) * (step / 2);
            for (int x = offset; x < w; x += step) {
                if (Math.abs(x - w / 2) < w * 0.20F && Math.abs(y - h / 2) < h * 0.15F) continue;
                guiGraphics.fill(x, y, x + 3, y + 3, dotColor);
            }
        }

        // Ongoing RGB glitch scanline spikes (strongest early, occasional bursts later)
        int glitchSeed = (int) (time * 15.0F);
        boolean burstFrame = (glitchSeed % 5 == 0) || time < 28.0F;
        if (burstFrame) {
            int count = time < 28.0F ? 16 : 7;
            for (int i = 0; i < count; i++) {
                int gy = ((glitchSeed * 43 + i * 79) & 0x7FFF) % Math.max(1, h);
                int gh = 1 + (i % 3);
                int gx = ((glitchSeed * 23 + i * 113) & 0x7FFF) % Math.max(1, w);
                int gw = 40 + ((i * 89) % Math.max(1, w / 2));
                int gAlpha = Mth.clamp((int) (hudAlpha * (time < 28.0F ? 165.0F : 95.0F)), 0, 255);
                int gRgb = (i % 3 == 0) ? 0x00F6FF : (i % 3 == 1 ? 0xFF3A00 : 0xFFFFFF);
                guiGraphics.fill(gx, gy, Math.min(w, gx + gw), Math.min(h, gy + gh), (gAlpha << 24) | gRgb);
            }
        }

        PoseStack pose = guiGraphics.pose();
        pose.pushPose();
        pose.translate(shakeX, shakeY, 0.0F);

        // 3. Minimalist L-shaped HUD corner brackets (top + bottom corners)
        int bracketCol = (Mth.clamp((int) (hudAlpha * 235.0F), 0, 255) << 24) | 0xFFF3E8;
        int bxL = (int) (w * 0.12F);
        int bxR = (int) (w * 0.88F);
        int byTop = (int) (h * 0.23F);
        int byBot = (int) (h * 0.58F);
        int arm = 28;
        guiGraphics.fill(bxL, byTop, bxL + 2, byBot, bracketCol);
        guiGraphics.fill(bxL, byTop, bxL + arm, byTop + 2, bracketCol);
        guiGraphics.fill(bxL, byBot - 2, bxL + arm, byBot, bracketCol);

        guiGraphics.fill(bxR - 2, byTop, bxR, byBot, bracketCol);
        guiGraphics.fill(bxR - arm, byTop, bxR, byTop + 2, bracketCol);
        guiGraphics.fill(bxR - arm, byBot - 2, bxR, byBot, bracketCol);

        // 4. Centered "BLYAAAAA" title with RGB chromatic split glitch + divider + subtitle
        int cx = w / 2;
        int cy = h / 2 - 14;
        int bandAlpha = Mth.clamp((int) (hudAlpha * 130.0F), 0, 255);
        guiGraphics.fill(cx - 125, cy - 12, cx + 125, cy + 34, (bandAlpha << 24) | 0x1A0401);

        float rgbSplit = burstFrame ? (2.2F + (glitchSeed % 3) * 1.1F) * hudAlpha : 1.0F * hudAlpha;
        int splitAlpha = Mth.clamp((int) (hudAlpha * 170.0F), 0, 255);

        // Cyan chromatic ghost
        pose.pushPose();
        pose.translate(cx - rgbSplit, cy + 0.5F, 0.0F);
        pose.scale(1.92F, 1.92F, 1.0F);
        guiGraphics.drawCenteredString(mc.font, "BLYAAAAA", 0, 0, (splitAlpha << 24) | 0x00F6FF);
        pose.popPose();

        // Red-orange chromatic ghost
        pose.pushPose();
        pose.translate(cx + rgbSplit, cy - 0.5F, 0.0F);
        pose.scale(1.92F, 1.92F, 1.0F);
        guiGraphics.drawCenteredString(mc.font, "BLYAAAAA", 0, 0, (splitAlpha << 24) | 0xFF3300);
        pose.popPose();

        // Main crisp white title
        pose.pushPose();
        pose.translate(cx, cy, 0.0F);
        pose.scale(1.92F, 1.92F, 1.0F);
        guiGraphics.drawCenteredString(mc.font, "BLYAAAAA", 0, 0, (aByte << 24) | 0xFFF7F0);
        pose.popPose();

        int lineCol = (Mth.clamp((int) (hudAlpha * 210.0F), 0, 255) << 24) | 0xFFCC99;
        guiGraphics.fill(cx - 84, cy + 20, cx + 84, cy + 21, lineCol);

        int subCol = (Mth.clamp((int) (hudAlpha * 215.0F), 0, 255) << 24) | 0xFFE0C8;
        guiGraphics.drawCenteredString(mc.font, "CARACAL  //  SPIRE STANDING", cx, cy + 25, subCol);

        pose.popPose();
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

            buf.vertex(m, c0 * rBottom, 0.0F, s0 * rBottom).color(red, green, blue, alpha).endVertex();
            buf.vertex(m, c1 * rBottom, 0.0F, s1 * rBottom).color(red, green, blue, alpha).endVertex();
            buf.vertex(m, c1 * rMid, midY, s1 * rMid).color(red, green, blue, alpha).endVertex();
            buf.vertex(m, c0 * rMid, midY, s0 * rMid).color(red, green, blue, alpha).endVertex();

            buf.vertex(m, c0 * rMid, midY, s0 * rMid).color(red, green, blue, alpha).endVertex();
            buf.vertex(m, c1 * rMid, midY, s1 * rMid).color(red, green, blue, alpha).endVertex();
            buf.vertex(m, c1 * rTop, height, s1 * rTop).color(red, green, blue, alpha * 0.4F).endVertex();
            buf.vertex(m, c0 * rTop, height, s0 * rTop).color(red, green, blue, alpha * 0.4F).endVertex();
        }
    }

    private static void addVerticalBeam(BufferBuilder buf, Matrix4f m, float cx, float baseY, float cz,
                                        float halfWidth, float height,
                                        float red, float green, float blue, float alpha) {
        buf.vertex(m, cx - halfWidth, baseY, cz).color(red, green, blue, alpha).endVertex();
        buf.vertex(m, cx + halfWidth, baseY, cz).color(red, green, blue, alpha).endVertex();
        buf.vertex(m, cx + halfWidth, baseY + height, cz).color(red, green, blue, 0.0F).endVertex();
        buf.vertex(m, cx - halfWidth, baseY + height, cz).color(red, green, blue, 0.0F).endVertex();

        buf.vertex(m, cx, baseY, cz - halfWidth).color(red, green, blue, alpha).endVertex();
        buf.vertex(m, cx, baseY, cz + halfWidth).color(red, green, blue, alpha).endVertex();
        buf.vertex(m, cx, baseY + height, cz + halfWidth).color(red, green, blue, 0.0F).endVertex();
        buf.vertex(m, cx, baseY + height, cz - halfWidth).color(red, green, blue, 0.0F).endVertex();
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
                buf.vertex(m, c1 * r1, y1, s1 * r1).color(red, green, blue, alpha * 0.65F).endVertex();
                buf.vertex(m, c0 * r1, y1, s0 * r1).color(red, green, blue, alpha * 0.65F).endVertex();
            }
        }
    }

    private static void addWireDome(BufferBuilder buf, Matrix4f m, float radius,
                                    float red, float green, float blue, float alpha) {
        for (int s = 1; s <= 6; s++) {
            float phi = (float) (Math.PI * 0.46 * s / 6.0);
            addHorizontalRing(buf, m, Mth.sin(phi) * radius, Mth.cos(phi) * radius, 0.55F, red, green, blue, alpha);
        }
    }

    private static void addHorizontalRing(BufferBuilder buf, Matrix4f m, float y, float radius, float thickness,
                                          float red, float green, float blue, float alpha) {
        int segs = 28;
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
        int segs = 28;
        float halfW = 0.72F;
        for (int i = 0; i < segs; i++) {
            double a0 = (Math.PI * 2.0 * i) / segs + rotOffset;
            double a1 = (Math.PI * 2.0 * (i + 1)) / segs + rotOffset;
            float x0 = (float) Math.cos(a0) * radius;
            float z0 = (float) Math.sin(a0) * radius;
            float y0 = 26.0F + x0 * tiltX + z0 * tiltZ;
            float x1 = (float) Math.cos(a1) * radius;
            float z1 = (float) Math.sin(a1) * radius;
            float y1 = 26.0F + x1 * tiltX + z1 * tiltZ;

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
