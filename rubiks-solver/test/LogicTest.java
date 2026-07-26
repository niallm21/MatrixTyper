import com.niallm.cubesolver.FaceletMap;
import com.niallm.cubesolver.MoveUtil;
import com.niallm.cubesolver.SolverUtil;
import com.niallm.cubesolver.TurnMath;

import cs.min2phase.Search;
import cs.min2phase.Tools;

import java.util.List;
import java.util.Random;

/**
 * Desktop test harness (runs on a plain JVM, no Android needed).
 *
 * Verifies, over many random cubes, that:
 *  1. SolverUtil.build reassembles the scan-order faces into the exact
 *     facelet string (index plumbing).
 *  2. min2phase produces a solution for it.
 *  3. Applying that solution with TurnMath (the same integer math the 3D
 *     renderer uses) really solves the cube - i.e. the animation the user
 *     follows is guaranteed to match the solver's move semantics.
 */
public class LogicTest {

    // scan index -> URFDLB face index (inverse of SolverUtil.FACE_TO_SCAN)
    static final int[] SCAN_TO_FACE = {2, 1, 5, 4, 0, 3};

    static class SimCubie {
        int[] pos = new int[3];
        int[] rot = {1, 0, 0, 0, 1, 0, 0, 0, 1};
        int[] stickers = {-1, -1, -1, -1, -1, -1}; // by local slot, value = URFDLB face idx
    }

    public static void main(String[] args) {
        Search.init();
        Random rnd = new Random(20260726L);
        Tools.setRandomSource(rnd);
        int n = Integer.parseInt(args.length > 0 ? args[0] : "100");
        long totalMoves = 0;
        for (int iter = 0; iter < n; iter++) {
            String facelets = Tools.randomCube(rnd);

            // 1. synthetic scan -> build -> must round-trip
            int[][] faces = new int[6][9];
            for (int scan = 0; scan < 6; scan++) {
                for (int i = 0; i < 9; i++) {
                    char ch = facelets.charAt(SCAN_TO_FACE[scan] * 9 + i);
                    faces[scan][i] = MoveUtil.FACE_CHARS.indexOf(ch);
                }
            }
            SolverUtil.CubeInput in = SolverUtil.build(faces);
            check(in.error == null, "build error: " + in.error);
            check(in.facelets.equals(facelets),
                    "round-trip mismatch:\n  got " + in.facelets + "\n  want " + facelets);
            for (int f = 0; f < 6; f++) {
                check(in.classForFace[f] == f, "classForFace mismatch at " + f);
            }

            // 2. solve
            String solution = SolverUtil.solve(facelets);
            List<MoveUtil.Move> moves = MoveUtil.parse(solution);
            check(!moves.isEmpty() || isSolved(facelets), "empty solution for unsolved cube");
            totalMoves += moves.size();

            // 3. simulate with the renderer's math
            SimCubie[] cubies = buildCubies(facelets);
            for (MoveUtil.Move m : moves) applyMove(cubies, m.face, m.amount);
            String result = readFacelets(cubies);
            for (int i = 0; i < 54; i++) {
                check(result.charAt(i) == MoveUtil.FACE_CHARS.charAt(i / 9),
                        "cube not solved after applying solution!\n  facelets " + facelets
                                + "\n  solution " + solution + "\n  result " + result);
            }
        }
        System.out.println("OK: " + n + " random cubes scanned+solved+simulated, avg "
                + String.format("%.1f", totalMoves / (double) n) + " moves");
    }

    static boolean isSolved(String f) {
        for (int i = 0; i < 54; i++)
            if (f.charAt(i) != MoveUtil.FACE_CHARS.charAt(i / 9)) return false;
        return true;
    }

    static SimCubie[] buildCubies(String facelets) {
        SimCubie[] cs = new SimCubie[27];
        for (int i = 0; i < 27; i++) {
            cs[i] = new SimCubie();
            cs[i].pos[0] = i % 3 - 1;
            cs[i].pos[1] = (i / 3) % 3 - 1;
            cs[i].pos[2] = i / 9 - 1;
        }
        for (int i = 0; i < 54; i++) {
            int[] loc = FaceletMap.locate(i);
            int ci = (loc[0] + 1) + (loc[1] + 1) * 3 + (loc[2] + 1) * 9;
            cs[ci].stickers[loc[3]] = MoveUtil.FACE_CHARS.indexOf(facelets.charAt(i));
        }
        return cs;
    }

    static void applyMove(SimCubie[] cubies, int face, int amount) {
        int axis = TurnMath.FACE_AXIS[face];
        int[] q = TurnMath.quarterMatrix(axis, TurnMath.FACE_QSIGN[face]);
        for (SimCubie c : cubies) {
            if (c.pos[axis] != TurnMath.FACE_LAYER[face]) continue;
            for (int t = 0; t < amount; t++) {
                c.pos = TurnMath.matVec(q, c.pos);
                c.rot = TurnMath.matMul(q, c.rot);
            }
        }
    }

    static String readFacelets(SimCubie[] cubies) {
        StringBuilder sb = new StringBuilder(54);
        for (int i = 0; i < 54; i++) {
            int[] loc = FaceletMap.locate(i);
            SimCubie hit = null;
            for (SimCubie c : cubies) {
                if (c.pos[0] == loc[0] && c.pos[1] == loc[1] && c.pos[2] == loc[2]) {
                    hit = c;
                    break;
                }
            }
            int[] worldN = TurnMath.slotNormal(loc[3]);
            // local normal = rot^T * world normal (rot is orthogonal)
            int[] rt = {hit.rot[0], hit.rot[3], hit.rot[6],
                        hit.rot[1], hit.rot[4], hit.rot[7],
                        hit.rot[2], hit.rot[5], hit.rot[8]};
            int[] localN = TurnMath.matVec(rt, worldN);
            int slot = -1;
            for (int s = 0; s < 6; s++) {
                int[] sn = TurnMath.slotNormal(s);
                if (sn[0] == localN[0] && sn[1] == localN[1] && sn[2] == localN[2]) {
                    slot = s;
                    break;
                }
            }
            int cls = hit.stickers[slot];
            check(cls >= 0, "no sticker on outward slot at facelet " + i);
            sb.append(MoveUtil.FACE_CHARS.charAt(cls));
        }
        return sb.toString();
    }

    static void check(boolean ok, String msg) {
        if (!ok) {
            System.err.println("FAIL: " + msg);
            System.exit(1);
        }
    }
}
