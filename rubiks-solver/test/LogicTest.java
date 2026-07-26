import com.niallm.cubesolver.CubeSim;
import com.niallm.cubesolver.LessonData;
import com.niallm.cubesolver.MoveUtil;
import com.niallm.cubesolver.SolverUtil;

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
 *  3. Applying that solution with CubeSim (the same integer math the 3D
 *     renderer uses) really solves the cube - i.e. the animation the user
 *     follows is guaranteed to match the solver's move semantics.
 *
 * Also sanity-checks the "Learn to solve" lesson content: every algorithm
 * parses without dropping tokens, and inverse-setup demos end on a solved
 * cube.
 */
public class LogicTest {

    // scan index -> URFDLB face index (inverse of SolverUtil.FACE_TO_SCAN)
    static final int[] SCAN_TO_FACE = {2, 1, 5, 4, 0, 3};

    public static void main(String[] args) {
        testLessons();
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

            // 3. simulate with the renderer's math (CubeSim uses TurnMath)
            String result = CubeSim.apply(facelets, moves);
            check(isSolved(result),
                    "cube not solved after applying solution!\n  facelets " + facelets
                            + "\n  solution " + solution + "\n  result " + result);
        }
        System.out.println("OK: " + n + " random cubes scanned+solved+simulated, avg "
                + String.format("%.1f", totalMoves / (double) n) + " moves");
    }

    static void testLessons() {
        int algs = 0;
        for (int li = 0; li < LessonData.LESSONS.length; li++) {
            LessonData.Lesson l = LessonData.LESSONS[li];
            for (int si = 0; si < l.steps.length; si++) {
                LessonData.Step s = l.steps[si];
                String where = "lesson " + (li + 1) + " step " + (si + 1);
                if (s.setup != null) {
                    checkParses(s.setup, where + " setup");
                }
                if (s.alg == null) continue;
                algs++;
                List<MoveUtil.Move> moves = checkParses(s.alg, where + " alg");
                if (s.setup == null && s.kind != LessonData.DRILL) {
                    // inverse setup, then the algorithm, must land on solved
                    String state = CubeSim.apply(SolverUtil.SOLVED, MoveUtil.inverse(moves));
                    String after = CubeSim.apply(state, moves);
                    check(isSolved(after), where + ": demo does not end solved");
                }
            }
        }
        System.out.println("OK: lesson content valid (" + algs + " algorithms checked)");
    }

    /** Parses and verifies no token was silently dropped (catches typos). */
    static List<MoveUtil.Move> checkParses(String alg, String where) {
        List<MoveUtil.Move> moves = MoveUtil.parse(alg);
        int tokens = alg.trim().split("\\s+").length;
        check(moves.size() == tokens,
                where + ": parsed " + moves.size() + " of " + tokens + " tokens in \"" + alg + "\"");
        return moves;
    }

    static boolean isSolved(String f) {
        for (int i = 0; i < 54; i++)
            if (f.charAt(i) != MoveUtil.FACE_CHARS.charAt(i / 9)) return false;
        return true;
    }

    static void check(boolean ok, String msg) {
        if (!ok) {
            System.err.println("FAIL: " + msg);
            System.exit(1);
        }
    }
}
