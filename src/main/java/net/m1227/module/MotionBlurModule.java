package net.m1227.module;

import net.m1227.core.Category;
import net.m1227.core.Module;
import net.m1227.core.Setting;
import net.m1227.vfx.MotionBlurShader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.opengl.GL11;

/**
 * Motion blur, applied to the world just before the HUD is drawn (text and the hotbar stay sharp).
 * <ul>
 * <li><b>Directional</b> (1.28.1, default): real per-pixel blur along the direction each point
 * moved on screen while the camera turned (see {@link MotionBlurShader}). The exposure is a fixed
 * time, so a turn looks the same at 60 or 400 FPS; a still camera is perfectly sharp and nothing
 * lags behind. The first-person hand and held item stay sharp. An optional zoom blur follows fast
 * forward movement.</li>
 * <li><b>Frame blend</b>: the older look, a running average of recent frames (soft trails). The
 * per-frame weight is corrected for frame time, and in Dynamic it follows camera and movement
 * speed.</li>
 * </ul>
 * Directional needs GLSL 1.20; without it the module uses Frame blend.
 */
public final class MotionBlurModule extends Module {
    private final Setting.Mode mode, quality, trigger;
    private final Setting.Num intensity, maxBlur, speedBlur, smoothness, cameraSens, moveSens, limit;
    private final Setting.Bool sharpHand;

    private net.minecraft.client.shader.Framebuffer accum;
    private boolean primed;
    private float amount;
    private long lastNanos;
    private float lastYaw, lastPitch;
    private boolean haveLast;
    /** Smoothed camera turn rate, degrees per second. */
    private float omegaYaw, omegaPitch;
    private int frame;
    /** Tangent of half the world field of view, read from the world projection each frame. */
    private float tanX = 0.9f, tanY = 0.55f;
    /** Reused every frame (direct buffers are costly to allocate and live off the Java heap). */
    private static final java.nio.FloatBuffer PROJ = org.lwjgl.BufferUtils.createFloatBuffer(16), MODEL = org.lwjgl.BufferUtils.createFloatBuffer(16);
    private final float[] m3 = new float[9];

    public MotionBlurModule() {
        super("Motion Blur", "Directional blur on fast camera turns (hand stays sharp), or frame blending.", Category.CAMERA, false);
        mode = add(new Setting.Mode("Mode", "Directional", "Directional", "Frame blend"));
        intensity = add(new Setting.Num("Intensity", 0.55, 0.05, 1.0, 0.05, ""));
        // 1.28.7: Balanced (10 taps) by default, measurably lighter than Quality (16) on weak GPUs
        quality = add(new Setting.Mode("Quality", "Balanced", "Performance", "Balanced", "Quality", "Ultra"));
        maxBlur = add(new Setting.Num("Max blur length", 10, 2, 25, 1, "%")).showIf(() -> directional());
        sharpHand = add(new Setting.Bool("Keep hand and item sharp", true)).showIf(() -> directional());
        speedBlur = add(new Setting.Num("Speed blur (fast movement)", 0.3, 0.0, 1.0, 0.05, "")).showIf(() -> directional());
        trigger = add(new Setting.Mode("Trigger", "Dynamic", "Dynamic", "Constant")).showIf(() -> !directional());
        smoothness = add(new Setting.Num("Smoothness", 0.5, 0.0, 1.0, 0.05, "")).showIf(() -> !directional());
        cameraSens = add(new Setting.Num("Camera sensitivity", 1.0, 0.0, 3.0, 0.1, "x")).showIf(() -> !directional() && trigger.is("Dynamic"));
        moveSens = add(new Setting.Num("Movement sensitivity", 0.6, 0.0, 3.0, 0.1, "x")).showIf(() -> !directional() && trigger.is("Dynamic"));
        limit = add(new Setting.Num("Max strength", 0.8, 0.1, 1.0, 0.05, "")).showIf(() -> !directional());
    }

    private boolean directional() {
        return mode.is("Directional");
    }

    @Override
    protected void onDisable() {
        if (accum != null) {
            accum.deleteFramebuffer();
            accum = null;
        }
        MotionBlurShader.free();
        primed = false;
        haveLast = false;
        omegaYaw = omegaPitch = 0f;
    }

    /** The world's real field of view (sprint, Zoom and FOV settings included). */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onWorldLast(RenderWorldLastEvent e) {
        PROJ.clear();
        GL11.glGetFloat(GL11.GL_PROJECTION_MATRIX, PROJ);
        float p0 = PROJ.get(0), p5 = PROJ.get(5);
        if (p0 > 0.01f && p5 > 0.01f) {
            tanX = 1f / p0;
            tanY = 1f / p5;
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onOverlay(RenderGameOverlayEvent.Pre e) {
        if (e.type != RenderGameOverlayEvent.ElementType.ALL) return;
        Minecraft mc = Minecraft.getMinecraft();
        Entity v = mc.getRenderViewEntity();
        if (v == null || mc.thePlayer == null || !net.minecraft.client.renderer.OpenGlHelper.isFramebufferEnabled()) return;
        long now = System.nanoTime();
        float dt = lastNanos == 0L ? 0.016f : Math.max(0.001f, Math.min(0.1f, (now - lastNanos) / 1.0E9f));
        lastNanos = now;

        // the camera's angles this frame, as EntityRenderer.orientCamera uses them
        float pt = e.partialTicks;
        float yaw = v.prevRotationYaw + (v.rotationYaw - v.prevRotationYaw) * pt;
        float pitch = v.prevRotationPitch + (v.rotationPitch - v.prevRotationPitch) * pt;
        if (mc.gameSettings.thirdPersonView == 2) {
            yaw += 180f;
            pitch = -pitch;
        }
        float dYaw = haveLast ? net.minecraft.util.MathHelper.wrapAngleTo180_float(yaw - lastYaw) : 0f;
        float dPitch = haveLast ? pitch - lastPitch : 0f;
        lastYaw = yaw;
        lastPitch = pitch;
        haveLast = mc.currentScreen == null;
        // turn rate in degrees per second, lightly smoothed against uneven frame times; a teleport
        // or respawn (a huge jump in one frame) is ignored
        float wy = Math.abs(dYaw) > 120f ? 0f : dYaw / dt, wp = Math.abs(dPitch) > 120f ? 0f : dPitch / dt;
        float k = 1f - (float) Math.exp(-30f * dt);
        omegaYaw += (wy - omegaYaw) * k;
        omegaPitch += (wp - omegaPitch) * k;

        if (mc.currentScreen != null) {
            primed = false;
            return;
        }
        if (directional() && MotionBlurShader.available()) directional(mc, v, dt);
        else frameBlend(mc, v, dt);
    }

    private int samples() {
        String q = quality.get();
        return q.equals("Performance") ? 6 : q.equals("Balanced") ? 10 : q.equals("Ultra") ? 24 : 16;
    }

    // ------------------------------------------------------------------ directional

    private void directional(Minecraft mc, Entity v, float dt) {
        // exposure: Intensity 1 = 1/30 s of camera movement, the same on screen at any frame rate
        float exposure = intensity.f() / 30f;
        float ey = omegaYaw * exposure, ep = omegaPitch * exposure;
        // zoom blur from fast forward movement (flying, knockback, speed effects)
        double vx = v.posX - v.prevPosX, vz = v.posZ - v.prevPosZ;
        float yawRad = (float) Math.toRadians(v.rotationYaw);
        float forward = (float) ((-Math.sin(yawRad) * vx + Math.cos(yawRad) * vz) * 20.0);
        float radial = speedBlur.f() * Math.max(0f, Math.min(1f, (forward - 6f) / 14f)) * 0.08f;
        if (Math.abs(ey) + Math.abs(ep) < 0.05f && radial < 0.002f) return; // still: nothing to do

        float yaw = lastYaw, pitch = lastPitch;
        rotationBetween(yaw, pitch, yaw - ey, pitch - ep, m3);

        net.minecraft.client.shader.Framebuffer main = mc.getFramebuffer();
        int w = main.framebufferWidth, h = main.framebufferHeight;
        begin2D(w, h);
        main.bindFramebuffer(true);
        MotionBlurShader.draw(w, h, m3, tanX, tanY, maxBlur.f() / 100f, samples(), sharpHand.on(), radial);
        end2D();
    }

    /**
     * Row-major 3x3 matrix taking a view-space ray of the camera at (yaw, pitch) to the view space
     * of the camera at (yaw0, pitch0). Minecraft's view rotation is Rx(pitch) * Ry(yaw + 180).
     */
    static void rotationBetween(float yaw, float pitch, float yaw0, float pitch0, float[] out) {
        double[] cur = view(yaw, pitch), prev = view(yaw0, pitch0);
        // out = prev * transpose(cur)
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 3; c++) {
                double s = 0;
                for (int i = 0; i < 3; i++) s += prev[r * 3 + i] * cur[c * 3 + i];
                out[r * 3 + c] = (float) s;
            }
        }
    }

    private static double[] view(float yaw, float pitch) {
        double a = Math.toRadians(pitch), b = Math.toRadians(yaw + 180f);
        double ca = Math.cos(a), sa = Math.sin(a), cb = Math.cos(b), sb = Math.sin(b);
        // Rx(a) * Ry(b)
        return new double[]{
                cb, 0, sb,
                sa * sb, ca, -sa * cb,
                -ca * sb, sa, ca * cb};
    }

    // ------------------------------------------------------------------ frame blend (older look)

    private void frameBlend(Minecraft mc, Entity p, float dt) {
        float target;
        if (trigger.is("Constant")) {
            target = 1f;
        } else {
            float turn = Math.abs(omegaYaw) + Math.abs(omegaPitch); // degrees per second
            double vx = p.posX - p.prevPosX, vz = p.posZ - p.prevPosZ, vy = p.posY - p.prevPosY;
            float speed = (float) Math.sqrt(vx * vx + vy * vy + vz * vz) * 20f; // blocks per second
            target = Math.min(1f, turn / 540f * cameraSens.f() + Math.max(0f, speed - 4f) / 10f * moveSens.f());
        }
        float response = 2f + 28f * (1f - smoothness.f());
        amount += (target - amount) * (1f - (float) Math.exp(-response * dt));

        float strength = Math.min(limit.f(), amount) * intensity.f();
        // how much of the old image survives this frame (per 1/60 s, corrected for frame time)
        float retain = strength <= 0.01f ? 0f : (float) Math.pow(strength, dt * 60f);
        if (retain <= 0.001f) {
            // nothing to blur (a still camera in Dynamic): no full-screen copies at all. The buffer
            // is primed again from the current frame when the blur comes back.
            primed = false;
            return;
        }
        net.minecraft.client.shader.Framebuffer main = mc.getFramebuffer();
        int w = main.framebufferWidth, h = main.framebufferHeight;
        if (accum == null || accum.framebufferWidth != w || accum.framebufferHeight != h) {
            if (accum != null) accum.deleteFramebuffer();
            accum = new net.minecraft.client.shader.Framebuffer(w, h, false);
            accum.setFramebufferFilter(GL11.GL_LINEAR);
            primed = false;
        }
        frame++;
        boolean skip = quality.is("Performance") && (frame & 1) == 1 && primed;

        begin2D(w, h);
        // 1) mix the new frame into the accumulation buffer
        if (!skip) {
            accum.bindFramebuffer(true);
            if (!primed) {
                GlStateManager.disableBlend();
                quad(main, w, h, 1f);
                primed = true;
            } else {
                GlStateManager.enableBlend();
                GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ZERO, GL11.GL_ONE);
                quad(main, w, h, 1f - retain);
            }
        }
        // 2) put the blended image back on screen (opaque, so nothing can darken)
        main.bindFramebuffer(true);
        GlStateManager.disableBlend();
        quad(accum, w, h, 1f);
        end2D();
    }

    // ------------------------------------------------------------------ shared GL setup

    /** Pixel-space ortho projection and a clean fixed-function state for full-screen passes. */
    private static void begin2D(int w, int h) {
        PROJ.clear();
        MODEL.clear();
        GL11.glGetFloat(GL11.GL_PROJECTION_MATRIX, PROJ);
        GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, MODEL);
        GlStateManager.matrixMode(GL11.GL_PROJECTION);
        GlStateManager.loadIdentity();
        GlStateManager.ortho(0, w, h, 0, -1, 1);
        GlStateManager.matrixMode(GL11.GL_MODELVIEW);
        GlStateManager.loadIdentity();
        GlStateManager.disableDepth();
        GlStateManager.depthMask(false);
        GlStateManager.disableAlpha();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.disableFog(); // a leftover world fog would tint the full-screen quads
        // only texture unit 0 is used by the fixed-function passes: a still-enabled lightmap unit would darken them
        GlStateManager.setActiveTexture(net.minecraft.client.renderer.OpenGlHelper.lightmapTexUnit);
        GlStateManager.disableTexture2D();
        GlStateManager.setActiveTexture(net.minecraft.client.renderer.OpenGlHelper.defaultTexUnit);
        GlStateManager.enableTexture2D();
    }

    private static void end2D() {
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);
        GlStateManager.color(1f, 1f, 1f, 1f);
        GL11.glColor4f(1f, 1f, 1f, 1f);
        GlStateManager.enableAlpha();
        GlStateManager.depthMask(true);
        GlStateManager.enableDepth();
        GlStateManager.enableCull();
        GlStateManager.matrixMode(GL11.GL_PROJECTION);
        PROJ.rewind();
        GL11.glLoadMatrix(PROJ);
        GlStateManager.matrixMode(GL11.GL_MODELVIEW);
        MODEL.rewind();
        GL11.glLoadMatrix(MODEL);
    }

    /** Full-screen quad sampling a framebuffer's colour texture. */
    private static void quad(net.minecraft.client.shader.Framebuffer src, int w, int h, float alpha) {
        GlStateManager.bindTexture(src.framebufferTexture);
        float u = src.framebufferWidth / (float) src.framebufferTextureWidth;
        float v = src.framebufferHeight / (float) src.framebufferTextureHeight;
        GlStateManager.color(1f, 1f, 1f, alpha);
        GL11.glColor4f(1f, 1f, 1f, alpha);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glTexCoord2f(0f, v);
        GL11.glVertex2f(0f, 0f);
        GL11.glTexCoord2f(0f, 0f);
        GL11.glVertex2f(0f, h);
        GL11.glTexCoord2f(u, 0f);
        GL11.glVertex2f(w, h);
        GL11.glTexCoord2f(u, v);
        GL11.glVertex2f(w, 0f);
        GL11.glEnd();
    }
}
