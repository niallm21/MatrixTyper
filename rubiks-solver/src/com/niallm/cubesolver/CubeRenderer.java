package com.niallm.cubesolver;

import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.opengl.Matrix;
import android.os.SystemClock;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

/**
 * OpenGL ES 2.0 renderer showing a 3x3x3 cube and animating face turns.
 * All cube-logic state lives here; the activity drives it move by move.
 */
public class CubeRenderer implements GLSurfaceView.Renderer {

    public interface MoveListener {
        /** Called on the GL thread when a queued turn finishes animating. */
        void onMoveDone();
    }

    private static final float BODY_HALF = 0.48f;
    private static final float STICKER_HALF = 0.41f;
    private static final float STICKER_OFF = 0.495f;

    // face -> rotation axis (0=X,1=Y,2=Z), layer sign, quarter-turn angle sign
    private static final int[] FACE_AXIS = TurnMath.FACE_AXIS;
    private static final int[] FACE_LAYER = TurnMath.FACE_LAYER;
    private static final int[] FACE_QSIGN = TurnMath.FACE_QSIGN;

    private static class Cubie {
        int[] pos = new int[3];
        int[] rot = {1, 0, 0, 0, 1, 0, 0, 0, 1};
        FloatBuffer buf;
        int vertCount;
    }

    private final Object lock = new Object();
    private Cubie[] cubies;
    private String pendingFacelets;
    private int[] pendingClasses;

    private int program, aPos, aColor, uMVP;
    private final float[] proj = new float[16];
    private final float[] view = new float[16];
    private final float[] model = new float[16];
    private final float[] spin = new float[16];
    private final float[] tmp = new float[16];
    private final float[] mvp = new float[16];

    private volatile float azimuth = 35f, elevation = 26f;
    private volatile float camDist = 7.6f;
    /** Animation speed multiplier (1 = normal). */
    public volatile float speed = 1f;

    // animation state (guarded by lock)
    private boolean animating;
    private int animFace, animAmount;
    private long animStart;
    private long animDur;
    private float animTarget;
    public volatile MoveListener listener;

    public void setCubeState(String facelets, int[] classForFace) {
        synchronized (lock) {
            pendingFacelets = facelets;
            pendingClasses = classForFace;
            animating = false;
        }
    }

    public boolean isAnimating() {
        synchronized (lock) {
            return animating || pendingFacelets != null;
        }
    }

    /** amount: 1=CW quarter, 2=half, 3=CCW quarter. Returns false if busy. */
    public boolean startMove(int face, int amount) {
        synchronized (lock) {
            if (animating || cubies == null) return false;
            animating = true;
            animFace = face;
            animAmount = amount;
            int eff = (amount == 3) ? -1 : amount;
            animTarget = FACE_QSIGN[face] * 90f * eff;
            animDur = (long) (((amount == 2) ? 620 : 380) / Math.max(0.25f, speed));
            animStart = SystemClock.uptimeMillis();
            return true;
        }
    }

    public void addOrbit(float dAzimuth, float dElevation) {
        azimuth += dAzimuth;
        float e = elevation + dElevation;
        elevation = Math.max(-85f, Math.min(85f, e));
    }

    private void buildCubies(String facelets, int[] classForFace) {
        int[][] stickers = new int[27][6];
        for (int[] s : stickers) java.util.Arrays.fill(s, -1);
        for (int i = 0; i < 54; i++) {
            int[] loc = FaceletMap.locate(i);
            int ci = (loc[0] + 1) + (loc[1] + 1) * 3 + (loc[2] + 1) * 9;
            int letter = MoveUtil.FACE_CHARS.indexOf(facelets.charAt(i));
            stickers[ci][loc[3]] = classForFace[letter];
        }
        Cubie[] cs = new Cubie[27];
        for (int z = -1; z <= 1; z++)
            for (int y = -1; y <= 1; y++)
                for (int x = -1; x <= 1; x++) {
                    int ci = (x + 1) + (y + 1) * 3 + (z + 1) * 9;
                    Cubie c = new Cubie();
                    c.pos[0] = x; c.pos[1] = y; c.pos[2] = z;
                    buildMesh(c, stickers[ci]);
                    cs[ci] = c;
                }
        cubies = cs;
    }

    private void buildMesh(Cubie c, int[] stickers) {
        int stickerCount = 0;
        for (int s : stickers) if (s >= 0) stickerCount++;
        int verts = 36 + stickerCount * 6;
        float[] data = new float[verts * 6];
        int[] p = {0};
        float dark = 0.07f;
        for (int slot = 0; slot < 6; slot++) {
            addFace(data, p, slot, BODY_HALF, BODY_HALF, dark, dark, dark + 0.02f);
        }
        for (int slot = 0; slot < 6; slot++) {
            if (stickers[slot] >= 0) {
                int argb = Palette.COLORS[stickers[slot]];
                float r = ((argb >> 16) & 0xFF) / 255f;
                float g = ((argb >> 8) & 0xFF) / 255f;
                float b = (argb & 0xFF) / 255f;
                addFace(data, p, slot, STICKER_OFF, STICKER_HALF, r, g, b);
            }
        }
        ByteBuffer bb = ByteBuffer.allocateDirect(data.length * 4);
        bb.order(ByteOrder.nativeOrder());
        c.buf = bb.asFloatBuffer();
        c.buf.put(data).position(0);
        c.vertCount = verts;
    }

    /** Adds two triangles for the quad on the given slot (0:+X..5:-Z). */
    private void addFace(float[] out, int[] p, int slot, float off, float half,
                         float r, float g, float b) {
        int axis = slot / 2;
        float sign = (slot % 2 == 0) ? 1f : -1f;
        int u = (axis + 1) % 3, v = (axis + 2) % 3;
        float[][] corners = new float[4][3];
        float[] du = {-half, half, half, -half};
        float[] dv = {-half, -half, half, half};
        for (int i = 0; i < 4; i++) {
            corners[i][axis] = sign * off;
            corners[i][u] = du[i];
            corners[i][v] = dv[i];
        }
        int[] order = {0, 1, 2, 0, 2, 3};
        for (int oi : order) {
            out[p[0]++] = corners[oi][0];
            out[p[0]++] = corners[oi][1];
            out[p[0]++] = corners[oi][2];
            out[p[0]++] = r;
            out[p[0]++] = g;
            out[p[0]++] = b;
        }
    }

    // --- integer layer rotation -------------------------------------------

    private void applyMoveToState(int face, int amount) {
        int axis = FACE_AXIS[face];
        int[] q = TurnMath.quarterMatrix(axis, FACE_QSIGN[face]);
        for (Cubie c : cubies) {
            if (c.pos[axis] != FACE_LAYER[face]) continue;
            for (int t = 0; t < amount; t++) {
                int nx = q[0] * c.pos[0] + q[1] * c.pos[1] + q[2] * c.pos[2];
                int ny = q[3] * c.pos[0] + q[4] * c.pos[1] + q[5] * c.pos[2];
                int nz = q[6] * c.pos[0] + q[7] * c.pos[1] + q[8] * c.pos[2];
                c.pos[0] = nx; c.pos[1] = ny; c.pos[2] = nz;
                c.rot = TurnMath.matMul(q, c.rot);
            }
        }
    }

    // --- GL ---------------------------------------------------------------

    private static final String VS =
            "uniform mat4 uMVP;\n" +
            "attribute vec3 aPos;\n" +
            "attribute vec3 aColor;\n" +
            "varying vec3 vColor;\n" +
            "void main() {\n" +
            "  gl_Position = uMVP * vec4(aPos, 1.0);\n" +
            "  vColor = aColor;\n" +
            "}\n";

    private static final String FS =
            "precision mediump float;\n" +
            "varying vec3 vColor;\n" +
            "void main() { gl_FragColor = vec4(vColor, 1.0); }\n";

    @Override
    public void onSurfaceCreated(GL10 gl, EGLConfig config) {
        program = GLES20.glCreateProgram();
        int vs = compile(GLES20.GL_VERTEX_SHADER, VS);
        int fs = compile(GLES20.GL_FRAGMENT_SHADER, FS);
        GLES20.glAttachShader(program, vs);
        GLES20.glAttachShader(program, fs);
        GLES20.glLinkProgram(program);
        aPos = GLES20.glGetAttribLocation(program, "aPos");
        aColor = GLES20.glGetAttribLocation(program, "aColor");
        uMVP = GLES20.glGetUniformLocation(program, "uMVP");
        GLES20.glEnable(GLES20.GL_DEPTH_TEST);
        GLES20.glClearColor(0.055f, 0.06f, 0.09f, 1f);
    }

    private static int compile(int type, String src) {
        int s = GLES20.glCreateShader(type);
        GLES20.glShaderSource(s, src);
        GLES20.glCompileShader(s);
        return s;
    }

    @Override
    public void onSurfaceChanged(GL10 gl, int width, int height) {
        GLES20.glViewport(0, 0, width, height);
        float aspect = (float) width / height;
        Matrix.perspectiveM(proj, 0, 36f, aspect, 2f, 34f);
        // pull the camera back far enough that a corner-on cube fits the
        // narrow dimension of the screen (portrait phones are ~0.5 aspect)
        float halfTan = (float) Math.tan(Math.toRadians(18f));
        float d = 2.55f / (halfTan * Math.min(aspect, 1f));
        camDist = Math.max(7.2f, Math.min(20f, d));
    }

    @Override
    public void onDrawFrame(GL10 gl) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT | GLES20.GL_DEPTH_BUFFER_BIT);

        Cubie[] cs;
        boolean anim;
        int aFace = 0;
        float angle = 0f;
        boolean finished = false;
        synchronized (lock) {
            if (pendingFacelets != null) {
                buildCubies(pendingFacelets, pendingClasses);
                pendingFacelets = null;
                pendingClasses = null;
            }
            cs = cubies;
            anim = animating;
            if (anim) {
                aFace = animFace;
                float t = (SystemClock.uptimeMillis() - animStart) / (float) animDur;
                if (t >= 1f) {
                    angle = animTarget;
                    finished = true;
                } else {
                    float e = t * t * (3f - 2f * t); // smoothstep
                    angle = animTarget * e;
                }
            }
        }
        if (cs == null) return;

        float ar = (float) Math.toRadians(azimuth);
        float er = (float) Math.toRadians(elevation);
        float dist = camDist;
        float ex = (float) (dist * Math.cos(er) * Math.sin(ar));
        float ey = (float) (dist * Math.sin(er));
        float ez = (float) (dist * Math.cos(er) * Math.cos(ar));
        // look-at slightly above centre so the cube sits above the bottom panel
        Matrix.setLookAtM(view, 0, ex, ey, ez, 0f, -0.35f, 0f, 0f, 1f, 0f);

        GLES20.glUseProgram(program);
        GLES20.glEnableVertexAttribArray(aPos);
        GLES20.glEnableVertexAttribArray(aColor);

        int axis = FACE_AXIS[aFace];
        int layer = FACE_LAYER[aFace];
        for (Cubie c : cs) {
            Matrix.setIdentityM(model, 0);
            model[0] = c.rot[0]; model[1] = c.rot[3]; model[2] = c.rot[6];
            model[4] = c.rot[1]; model[5] = c.rot[4]; model[6] = c.rot[7];
            model[8] = c.rot[2]; model[9] = c.rot[5]; model[10] = c.rot[8];
            model[12] = c.pos[0];
            model[13] = c.pos[1];
            model[14] = c.pos[2];

            if (anim && c.pos[axis] == layer) {
                Matrix.setIdentityM(spin, 0);
                Matrix.rotateM(spin, 0, angle,
                        axis == 0 ? 1f : 0f, axis == 1 ? 1f : 0f, axis == 2 ? 1f : 0f);
                Matrix.multiplyMM(tmp, 0, spin, 0, model, 0);
                System.arraycopy(tmp, 0, model, 0, 16);
            }

            Matrix.multiplyMM(tmp, 0, view, 0, model, 0);
            Matrix.multiplyMM(mvp, 0, proj, 0, tmp, 0);
            GLES20.glUniformMatrix4fv(uMVP, 1, false, mvp, 0);

            c.buf.position(0);
            GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, 24, c.buf);
            c.buf.position(3);
            GLES20.glVertexAttribPointer(aColor, 3, GLES20.GL_FLOAT, false, 24, c.buf);
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, c.vertCount);
        }

        if (finished) {
            MoveListener l;
            synchronized (lock) {
                applyMoveToState(animFace, animAmount);
                animating = false;
                l = listener;
            }
            if (l != null) l.onMoveDone();
        }
    }
}
