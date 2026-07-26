package com.niallm.cubesolver;

/**
 * Pure integer math for face turns, shared by the GL renderer and the
 * desktop test harness so the on-screen animation provably matches the
 * solver's move semantics.
 *
 * Faces are URFDLB (0..5). Coordinates: +x right, +y up, +z toward viewer.
 */
public final class TurnMath {

    /** face -> rotation axis (0=X,1=Y,2=Z) */
    public static final int[] FACE_AXIS = {1, 0, 2, 1, 0, 2};
    /** face -> which layer along that axis */
    public static final int[] FACE_LAYER = {1, 1, 1, -1, -1, -1};
    /** face -> sign of a clockwise quarter turn about the positive axis */
    public static final int[] FACE_QSIGN = {-1, -1, -1, 1, 1, 1};

    /** Right-handed rotation by angleSign*90 degrees about +axis, row-major 3x3. */
    public static int[] quarterMatrix(int axis, int angleSign) {
        if (axis == 0) {
            return angleSign < 0
                    ? new int[]{1, 0, 0, 0, 0, 1, 0, -1, 0}
                    : new int[]{1, 0, 0, 0, 0, -1, 0, 1, 0};
        } else if (axis == 1) {
            return angleSign < 0
                    ? new int[]{0, 0, -1, 0, 1, 0, 1, 0, 0}
                    : new int[]{0, 0, 1, 0, 1, 0, -1, 0, 0};
        } else {
            return angleSign < 0
                    ? new int[]{0, 1, 0, -1, 0, 0, 0, 0, 1}
                    : new int[]{0, -1, 0, 1, 0, 0, 0, 0, 1};
        }
    }

    public static int[] matMul(int[] a, int[] b) {
        int[] r = new int[9];
        for (int i = 0; i < 3; i++)
            for (int j = 0; j < 3; j++) {
                int s = 0;
                for (int k = 0; k < 3; k++) s += a[i * 3 + k] * b[k * 3 + j];
                r[i * 3 + j] = s;
            }
        return r;
    }

    public static int[] matVec(int[] m, int[] v) {
        return new int[]{
                m[0] * v[0] + m[1] * v[1] + m[2] * v[2],
                m[3] * v[0] + m[4] * v[1] + m[5] * v[2],
                m[6] * v[0] + m[7] * v[1] + m[8] * v[2],
        };
    }

    /** Unit normal of sticker slot 0:+X 1:-X 2:+Y 3:-Y 4:+Z 5:-Z. */
    public static int[] slotNormal(int slot) {
        int[] n = new int[3];
        n[slot / 2] = (slot % 2 == 0) ? 1 : -1;
        return n;
    }

    private TurnMath() {}
}
