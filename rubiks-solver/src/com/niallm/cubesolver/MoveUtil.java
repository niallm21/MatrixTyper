package com.niallm.cubesolver;

import java.util.ArrayList;
import java.util.List;

/** Parsing and plain-English descriptions of face turns. */
public final class MoveUtil {

    public static final String FACE_CHARS = "URFDLB";

    /** One face turn. face: 0..5 (URFDLB). amount: 1=CW quarter, 2=half, 3=CCW quarter. */
    public static final class Move {
        public final int face;
        public final int amount;

        public Move(int face, int amount) {
            this.face = face;
            this.amount = amount;
        }

        public Move inverse() {
            return new Move(face, 4 - amount);
        }

        public String notation() {
            String s = String.valueOf(FACE_CHARS.charAt(face));
            if (amount == 2) s += "2";
            else if (amount == 3) s += "'";
            return s;
        }
    }

    public static List<Move> parse(String solution) {
        List<Move> moves = new ArrayList<Move>();
        for (String tok : solution.trim().split("\\s+")) {
            if (tok.length() == 0) continue;
            int face = FACE_CHARS.indexOf(tok.charAt(0));
            if (face < 0) continue;
            int amount = 1;
            if (tok.indexOf('2') >= 0) amount = 2;
            else if (tok.indexOf('\'') >= 0) amount = 3;
            moves.add(new Move(face, amount));
        }
        return moves;
    }

    /** Inverse of a whole sequence: reversed order, each move inverted. */
    public static List<Move> inverse(List<Move> moves) {
        List<Move> out = new ArrayList<Move>(moves.size());
        for (int i = moves.size() - 1; i >= 0; i--) out.add(moves.get(i).inverse());
        return out;
    }

    /** Expands half turns into two quarter turns (for tap-along input matching). */
    public static List<Move> expandQuarters(List<Move> moves) {
        List<Move> out = new ArrayList<Move>();
        for (Move m : moves) {
            if (m.amount == 2) {
                out.add(new Move(m.face, 1));
                out.add(new Move(m.face, 1));
            } else {
                out.add(m);
            }
        }
        return out;
    }

    public static String notation(List<Move> moves) {
        StringBuilder sb = new StringBuilder();
        for (Move m : moves) {
            if (sb.length() > 0) sb.append("  ");
            sb.append(m.notation());
        }
        return sb.toString();
    }

    private static final String[] FACE_WORD = {
            "TOP", "RIGHT", "FRONT", "BOTTOM", "LEFT", "BACK"
    };

    /**
     * Friendly description, e.g.
     * "Turn the RIGHT face (red centre) a quarter turn clockwise."
     */
    public static String describe(Move m, int[] classForFace) {
        String color = classForFace != null ? Palette.NAMES[classForFace[m.face]] : null;
        StringBuilder sb = new StringBuilder("Turn the ").append(FACE_WORD[m.face]).append(" face");
        if (color != null) sb.append(" (").append(color).append(" centre)");
        if (m.amount == 2) sb.append(" a half turn (180°)");
        else if (m.amount == 1) sb.append(" a quarter turn clockwise");
        else sb.append(" a quarter turn counter-clockwise");
        if (m.amount != 2) sb.append(", as seen looking at that face");
        sb.append('.');
        return sb.toString();
    }

    private MoveUtil() {}
}
