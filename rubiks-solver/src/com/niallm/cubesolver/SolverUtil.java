package com.niallm.cubesolver;

import cs.min2phase.Search;

/**
 * Glue between the scan result (six faces of colour classes, in scan order)
 * and the min2phase solver (facelet string in URFDLB order).
 *
 * Scan order is: F, R, B, L, U, D - the order the scan screen walks the user
 * through. Faces are always read with the cube held so that the scan
 * instructions were followed, which makes every face a direct top-left to
 * bottom-right read.
 */
public final class SolverUtil {

    /** Scan index -> facelet letter. */
    public static final char[] SCAN_LETTER = {'F', 'R', 'B', 'L', 'U', 'D'};
    /** URFDLB face -> scan index. */
    public static final int[] FACE_TO_SCAN = {4, 1, 0, 5, 3, 2};

    /** Result of assembling a scan into a solvable cube description. */
    public static final class CubeInput {
        public String facelets;       // 54 chars, URFDLB order
        public int[] classForFace;    // URFDLB -> palette class of that centre
        public String error;          // null if ok
    }

    /**
     * Build the facelet string from the six scanned faces.
     * faces[scanIdx][0..8] are palette classes, row-major from the top-left
     * of the camera image.
     */
    public static CubeInput build(int[][] faces) {
        CubeInput out = new CubeInput();
        int[] centerToScan = new int[6];
        java.util.Arrays.fill(centerToScan, -1);
        for (int k = 0; k < 6; k++) {
            int c = faces[k][4];
            if (centerToScan[c] != -1) {
                out.error = "Two faces have the same centre colour ("
                        + Palette.NAMES[c] + "). Each face's centre sticker must be different.";
                return out;
            }
            centerToScan[c] = k;
        }
        int[] counts = new int[6];
        StringBuilder sb = new StringBuilder(54);
        for (int f = 0; f < 6; f++) {          // URFDLB
            int scan = FACE_TO_SCAN[f];
            for (int i = 0; i < 9; i++) {
                int c = faces[scan][i];
                counts[c]++;
                sb.append(SCAN_LETTER[centerToScan[c]]);
            }
        }
        for (int c = 0; c < 6; c++) {
            if (counts[c] != 9) {
                out.error = "Found " + counts[c] + " " + Palette.NAMES[c]
                        + " stickers but there should be exactly 9. "
                        + "Please check the highlighted colours and correct any that are wrong.";
                return out;
            }
        }
        out.facelets = sb.toString();
        out.classForFace = new int[6];
        for (int f = 0; f < 6; f++) {
            out.classForFace[f] = faces[FACE_TO_SCAN[f]][4];
        }
        return out;
    }

    /** Runs min2phase. Returns either a move sequence or throws with a friendly message. */
    public static String solve(String facelets) throws IllegalStateException {
        String res = new Search().solution(facelets, 21, 100000000L, 0L, 0).trim();
        if (res.startsWith("Error")) {
            int code = 0;
            try { code = Integer.parseInt(res.substring(6).trim()); } catch (Exception ignored) {}
            throw new IllegalStateException(friendlyError(code));
        }
        return res;
    }

    private static String friendlyError(int code) {
        switch (code) {
            case 1: return "The colours don't add up to a valid cube (9 of each needed). Re-check the scanned stickers.";
            case 2:
            case 4: return "This colour arrangement can't exist on a real cube. One or more stickers were probably scanned wrong - try again and fix any off colours.";
            case 3: return "One edge piece appears flipped. Either a sticker was mis-scanned, or the cube was reassembled incorrectly.";
            case 5: return "One corner piece appears twisted. Either a sticker was mis-scanned, or the cube was reassembled incorrectly.";
            case 6: return "Two pieces appear swapped - this position is unsolvable. A sticker was probably mis-scanned; try scanning again.";
            case 7:
            case 8: return "Couldn't find a solution in time. Please try scanning again.";
            default: return "Couldn't solve this cube. Please try scanning again.";
        }
    }

    /** A solved cube in the given colour mapping - handy for tests/demo. */
    public static final String SOLVED = "UUUUUUUUURRRRRRRRRFFFFFFFFFDDDDDDDDDLLLLLLLLLBBBBBBBBB";

    private SolverUtil() {}
}
