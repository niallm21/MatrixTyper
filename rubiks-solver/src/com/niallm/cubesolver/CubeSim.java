package com.niallm.cubesolver;

import java.util.List;

/**
 * Pure facelet-string simulator: applies face turns to a cube state using
 * exactly the same integer math as the 3D renderer (TurnMath), so lesson
 * setup states are guaranteed to match what the renderer will animate.
 */
public final class CubeSim {

    /** Applies moves to a facelet string (URFDLB order) and returns the result. */
    public static String apply(String facelets, List<MoveUtil.Move> moves) {
        int[][] pos = new int[27][];
        int[][] rot = new int[27][];
        int[][] stickers = new int[27][6];
        for (int i = 0; i < 27; i++) {
            pos[i] = new int[]{i % 3 - 1, (i / 3) % 3 - 1, i / 9 - 1};
            rot[i] = new int[]{1, 0, 0, 0, 1, 0, 0, 0, 1};
            java.util.Arrays.fill(stickers[i], -1);
        }
        for (int i = 0; i < 54; i++) {
            int[] loc = FaceletMap.locate(i);
            int ci = (loc[0] + 1) + (loc[1] + 1) * 3 + (loc[2] + 1) * 9;
            stickers[ci][loc[3]] = MoveUtil.FACE_CHARS.indexOf(facelets.charAt(i));
        }
        for (MoveUtil.Move m : moves) {
            int axis = TurnMath.FACE_AXIS[m.face];
            int[] q = TurnMath.quarterMatrix(axis, TurnMath.FACE_QSIGN[m.face]);
            for (int i = 0; i < 27; i++) {
                if (pos[i][axis] != TurnMath.FACE_LAYER[m.face]) continue;
                for (int t = 0; t < m.amount; t++) {
                    pos[i] = TurnMath.matVec(q, pos[i]);
                    rot[i] = TurnMath.matMul(q, rot[i]);
                }
            }
        }
        StringBuilder sb = new StringBuilder(54);
        for (int i = 0; i < 54; i++) {
            int[] loc = FaceletMap.locate(i);
            int hit = -1;
            for (int c = 0; c < 27; c++) {
                if (pos[c][0] == loc[0] && pos[c][1] == loc[1] && pos[c][2] == loc[2]) {
                    hit = c;
                    break;
                }
            }
            int[] wn = TurnMath.slotNormal(loc[3]);
            int[] r = rot[hit];
            // local normal = rot^T * world normal
            int[] ln = {
                    r[0] * wn[0] + r[3] * wn[1] + r[6] * wn[2],
                    r[1] * wn[0] + r[4] * wn[1] + r[7] * wn[2],
                    r[2] * wn[0] + r[5] * wn[1] + r[8] * wn[2],
            };
            int slot = -1;
            for (int s = 0; s < 6; s++) {
                int[] sn = TurnMath.slotNormal(s);
                if (sn[0] == ln[0] && sn[1] == ln[1] && sn[2] == ln[2]) { slot = s; break; }
            }
            sb.append(MoveUtil.FACE_CHARS.charAt(stickers[hit][slot]));
        }
        return sb.toString();
    }

    private CubeSim() {}
}
