package net.m1227.vfx;

import net.m1227.Mod1227;
import net.minecraft.client.renderer.OpenGlHelper;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;

/**
 * Per-pixel sky gradient (1.28.3). The dome used to be coloured at the corners of 16 rings and
 * blended in straight lines between them; with a curved colour ramp and saturated colours every
 * ring edge showed as a visible band (reported on a purple sky). Here each pixel takes its colour
 * from its own elevation on a smooth curve, plus a tiny dither that hides 8-bit colour steps.
 * GLSL 1.20; when it cannot compile, the caller draws the old way with more rings.
 */
public final class SkyGradientShader {
    private SkyGradientShader() {}

    private static final String VERT = "#version 120\n"
            + "varying vec3 vDir;\n"
            + "void main(){ vDir = gl_Vertex.xyz; gl_Position = gl_ModelViewProjectionMatrix * gl_Vertex; }\n";

    private static final String FRAG = "#version 120\n"
            + "varying vec3 vDir;\n"
            + "uniform vec3 uTop; uniform vec3 uHor; uniform vec3 uBot; uniform float uHeight;\n"
            + "float hash(vec2 p){ return fract(sin(dot(p, vec2(12.9898,78.233)))*43758.5453); }\n"
            + "void main(){\n"
            + " vec3 d = normalize(vDir);\n"
            + " float el = asin(clamp(d.y, -1.0, 1.0));\n"
            + " vec3 c;\n"
            + " if (el < 0.0) c = mix(uHor, uBot, smoothstep(0.0, 0.35, -el));\n"
            // ease-out from the horizon colour to the top colour: smooth everywhere, no kinks
            + " else { float t = clamp(el / (1.2 * uHeight), 0.0, 1.0); c = mix(uHor, uTop, 1.0 - pow(1.0 - t, 1.8)); }\n"
            + " c += (hash(gl_FragCoord.xy) - 0.5) / 255.0;\n"
            + " gl_FragColor = vec4(c, 1.0);\n"
            + "}\n";

    private static int program = -1;
    private static boolean failed;
    private static int uTop, uHor, uBot, uHeight;

    public static boolean available() {
        if (failed || !OpenGlHelper.shadersSupported) return false;
        if (program != -1) return true;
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
                Mod1227.LOGGER.warn("1227 sky gradient shader link failed: " + GL20.glGetProgramInfoLog(p, 4096));
                GL20.glDeleteProgram(p);
                failed = true;
                return false;
            }
            program = p;
            uTop = GL20.glGetUniformLocation(p, "uTop");
            uHor = GL20.glGetUniformLocation(p, "uHor");
            uBot = GL20.glGetUniformLocation(p, "uBot");
            uHeight = GL20.glGetUniformLocation(p, "uHeight");
            return true;
        } catch (Throwable t) {
            Mod1227.LOGGER.warn("1227 sky gradient shader unavailable", t);
            failed = true;
            return false;
        }
    }

    private static int compile(int type, String src) {
        int s = GL20.glCreateShader(type);
        GL20.glShaderSource(s, src);
        GL20.glCompileShader(s);
        if (GL20.glGetShaderi(s, GL20.GL_COMPILE_STATUS) == GL11.GL_FALSE) {
            Mod1227.LOGGER.warn("1227 sky gradient shader compile failed: " + GL20.glGetShaderInfoLog(s, 4096));
            GL20.glDeleteShader(s);
            return 0;
        }
        return s;
    }

    /** Colours as 0..1 RGB triplets (tint, saturation and brightness already applied). */
    public static void begin(float[] top, float[] hor, float[] bot, float height) {
        GL20.glUseProgram(program);
        GL20.glUniform3f(uTop, top[0], top[1], top[2]);
        GL20.glUniform3f(uHor, hor[0], hor[1], hor[2]);
        GL20.glUniform3f(uBot, bot[0], bot[1], bot[2]);
        GL20.glUniform1f(uHeight, Math.max(0.2f, height));
    }

    public static void end() {
        GL20.glUseProgram(0);
    }
}
