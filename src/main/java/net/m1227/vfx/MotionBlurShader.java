package net.m1227.vfx;

import java.nio.FloatBuffer;
import net.m1227.Mod1227;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL20;

/**
 * Directional camera motion blur (1.28.1). Every pixel is blurred along the path it travelled on
 * screen while the camera turned: its view ray is rotated back by the camera's rotation over the
 * exposure time and projected again, and the frame is sampled along the line between the two
 * points. That is real per-pixel motion blur for camera rotation (exact at any depth, because a
 * rotation moves near and far things the same way on screen), so there are no ghost copies, no
 * smearing when the camera is still and no lag.
 * <p>
 * When Minecraft draws the HUD the depth buffer only holds the first-person hand (the world's
 * depth is cleared before the hand is drawn), so a copy of it is used as a mask: the hand and the
 * held item stay sharp and never bleed into the blur.
 * <p>
 * GLSL 1.20 / OpenGL 2.1. If anything fails to compile or the depth copy is refused by the
 * driver, the caller falls back (no mask, or the frame-blend mode).
 */
public final class MotionBlurShader {
    private MotionBlurShader() {}

    private static final String VERT = "#version 120\n"
            + "varying vec2 vUv;\n"
            + "void main(){ vUv = gl_MultiTexCoord0.xy; gl_Position = gl_ModelViewProjectionMatrix * gl_Vertex; }\n";

    private static final String FRAG = "#version 120\n"
            + "uniform sampler2D uTex; uniform sampler2D uDepth;\n"
            + "uniform mat3 uM; uniform vec2 uTan; uniform float uMax; uniform int uSamples; uniform float uMask;\n"
            + "uniform float uRadial; uniform vec2 uTexel;\n"
            + "varying vec2 vUv;\n"
            + "bool hand(vec2 p){ return uMask > 0.5 && texture2D(uDepth, p).r < 0.99999; }\n"
            + "void main(){\n"
            // where this pixel's view ray was on screen at the start of the exposure
            + " vec2 ndc = vUv*2.0-1.0;\n"
            + " vec3 p = uM * vec3(ndc*uTan, -1.0);\n"
            + " vec2 prev = (p.xy / max(-p.z, 0.001)) / uTan;\n"
            + " vec2 vel = (ndc - prev)*0.5 + (vUv-0.5)*uRadial;\n"
            + " float l = length(vel);\n"
            + " if (l > uMax) vel *= uMax/l;\n"
            + " vec4 base = texture2D(uTex, vUv);\n"
            + " if (l*float(uSamples) < 0.0015 || hand(vUv)) { gl_FragColor = vec4(base.rgb, 1.0); return; }\n"
            // a per-pixel offset of the sample positions turns banding with few samples into fine noise
            + " float j = fract(sin(dot(gl_FragCoord.xy, vec2(12.9898,78.233)))*43758.5453) - 0.5;\n"
            + " vec3 acc = vec3(0.0); float ws = 0.0;\n"
            + " for (int i=0; i<32; i++) { if (i >= uSamples) break;\n"
            + "  float t = (float(i)+0.5+j*0.9)/float(uSamples) - 0.5;\n"
            + "  vec2 s = clamp(vUv + vel*t, uTexel, 1.0-uTexel);\n"
            + "  float w = hand(s) ? 0.0 : 1.0 - abs(t)*0.7;\n"
            + "  acc += texture2D(uTex, s).rgb*w; ws += w; }\n"
            + " gl_FragColor = vec4(ws > 0.0 ? acc/ws : base.rgb, 1.0);\n"
            + "}\n";

    private static int program = -1;
    private static boolean failed;
    private static int uTex, uDepth, uM, uTan, uMax, uSamples, uMask, uRadial, uTexel;
    private static int colorTex = -1, depthTex = -1, texW, texH;
    private static boolean depthBroken;
    private static final FloatBuffer MAT = BufferUtils.createFloatBuffer(9);

    public static boolean available() {
        return !failed && OpenGlHelper.shadersSupported && ensure();
    }

    private static boolean ensure() {
        if (program != -1) return true;
        if (failed) return false;
        try {
            int vs = compile(GL20.GL_VERTEX_SHADER, VERT), fs = compile(GL20.GL_FRAGMENT_SHADER, FRAG);
            if (vs == 0 || fs == 0) {
                failed = true;
                return false;
            }
            int p = GL20.glCreateProgram();
            GL20.glAttachShader(p, vs);
            GL20.glAttachShader(p, fs);
            GL20.glLinkProgram(p);
            GL20.glDeleteShader(vs);
            GL20.glDeleteShader(fs);
            if (GL20.glGetProgrami(p, GL20.GL_LINK_STATUS) == GL11.GL_FALSE) {
                Mod1227.LOGGER.warn("1227 motion blur shader link failed: " + GL20.glGetProgramInfoLog(p, 4096));
                GL20.glDeleteProgram(p);
                failed = true;
                return false;
            }
            program = p;
            uTex = GL20.glGetUniformLocation(p, "uTex");
            uDepth = GL20.glGetUniformLocation(p, "uDepth");
            uM = GL20.glGetUniformLocation(p, "uM");
            uTan = GL20.glGetUniformLocation(p, "uTan");
            uMax = GL20.glGetUniformLocation(p, "uMax");
            uSamples = GL20.glGetUniformLocation(p, "uSamples");
            uMask = GL20.glGetUniformLocation(p, "uMask");
            uRadial = GL20.glGetUniformLocation(p, "uRadial");
            uTexel = GL20.glGetUniformLocation(p, "uTexel");
            return true;
        } catch (Throwable t) {
            Mod1227.LOGGER.warn("1227 motion blur shader unavailable", t);
            failed = true;
            return false;
        }
    }

    private static int compile(int type, String src) {
        int s = GL20.glCreateShader(type);
        GL20.glShaderSource(s, src);
        GL20.glCompileShader(s);
        if (GL20.glGetShaderi(s, GL20.GL_COMPILE_STATUS) == GL11.GL_FALSE) {
            Mod1227.LOGGER.warn("1227 motion blur shader compile failed: " + GL20.glGetShaderInfoLog(s, 4096));
            GL20.glDeleteShader(s);
            return 0;
        }
        return s;
    }

    /** (Re)creates the colour and depth copies at exactly w x h. */
    private static void textures(int w, int h) {
        if (colorTex != -1 && texW == w && texH == h) return;
        free();
        texW = w;
        texH = h;
        colorTex = GL11.glGenTextures();
        GlStateManager.bindTexture(colorTex);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, w, h, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, (java.nio.ByteBuffer) null);
        if (!depthBroken) {
            depthTex = GL11.glGenTextures();
            GlStateManager.bindTexture(depthTex);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_DEPTH_COMPONENT, w, h, 0, GL11.GL_DEPTH_COMPONENT, GL11.GL_FLOAT, (FloatBuffer) null);
        }
        GlStateManager.bindTexture(0);
    }

    public static void free() {
        if (colorTex != -1) GL11.glDeleteTextures(colorTex);
        if (depthTex != -1) GL11.glDeleteTextures(depthTex);
        colorTex = depthTex = -1;
        texW = texH = 0;
    }

    /**
     * Draws the blurred frame over the bound main framebuffer (w x h pixels, ortho projection
     * already set by the caller). m: 3x3 row-major matrix taking a current view ray to the view at
     * the start of the exposure; tanX/tanY: tangent of half the field of view; maxLen: longest
     * blur as a fraction of the screen; radial: zoom blur amount from forward speed.
     */
    public static void draw(int w, int h, float[] m, float tanX, float tanY, float maxLen, int samples, boolean sharpHand, float radial) {
        textures(w, h);
        // copy what is on screen (the shader cannot read the image it writes to)
        GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
        GlStateManager.bindTexture(colorTex);
        GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, 0, 0, w, h);
        boolean mask = false;
        if (sharpHand && !depthBroken && depthTex != -1) {
            GlStateManager.setActiveTexture(OpenGlHelper.lightmapTexUnit);
            GlStateManager.bindTexture(depthTex);
            while (GL11.glGetError() != GL11.GL_NO_ERROR) {
                // clear older errors so the check below only sees the copy
            }
            GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, 0, 0, w, h);
            if (GL11.glGetError() != GL11.GL_NO_ERROR) {
                Mod1227.LOGGER.warn("1227 motion blur: this driver cannot copy the depth buffer, the hand will be blurred too");
                depthBroken = true;
            } else {
                mask = true;
            }
            GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
        }

        GL20.glUseProgram(program);
        GL20.glUniform1i(uTex, 0);
        GL20.glUniform1i(uDepth, 1);
        MAT.clear();
        MAT.put(m).flip();
        GL20.glUniformMatrix3(uM, true, MAT); // m is row-major
        GL20.glUniform2f(uTan, tanX, tanY);
        GL20.glUniform1f(uMax, maxLen);
        GL20.glUniform1i(uSamples, Math.max(2, Math.min(32, samples)));
        GL20.glUniform1f(uMask, mask ? 1f : 0f);
        GL20.glUniform1f(uRadial, radial);
        GL20.glUniform2f(uTexel, 0.5f / w, 0.5f / h);

        GlStateManager.color(1f, 1f, 1f, 1f);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glTexCoord2f(0f, 1f);
        GL11.glVertex2f(0f, 0f);
        GL11.glTexCoord2f(0f, 0f);
        GL11.glVertex2f(0f, h);
        GL11.glTexCoord2f(1f, 0f);
        GL11.glVertex2f(w, h);
        GL11.glTexCoord2f(1f, 1f);
        GL11.glVertex2f(w, 0f);
        GL11.glEnd();
        GL20.glUseProgram(0);

        if (mask) {
            GlStateManager.setActiveTexture(OpenGlHelper.lightmapTexUnit);
            GlStateManager.bindTexture(0);
            GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
        }
        GlStateManager.bindTexture(0);
    }
}
