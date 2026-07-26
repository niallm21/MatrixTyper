package com.niallm.cubesolver;

/** The six sticker colour classes used throughout the app. */
public final class Palette {

    public static final int WHITE = 0;
    public static final int RED = 1;
    public static final int GREEN = 2;
    public static final int YELLOW = 3;
    public static final int ORANGE = 4;
    public static final int BLUE = 5;

    /** Display colours (ARGB) for each class. */
    public static final int[] COLORS = {
            0xFFF5F5F5, // white
            0xFFD32323, // red
            0xFF17A64A, // green
            0xFFF7D511, // yellow
            0xFFFF7B00, // orange
            0xFF1D5FD6, // blue
    };

    public static final String[] NAMES = {
            "white", "red", "green", "yellow", "orange", "blue"
    };

    /**
     * Classify an averaged RGB sample into one of the six classes using HSV
     * heuristics. Never perfect under odd lighting - the scan screen lets the
     * user tap any sticker to correct it.
     */
    public static int classify(int rgb) {
        int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF;
        float[] hsv = new float[3];
        android.graphics.Color.RGBToHSV(r, g, b, hsv);
        float h = hsv[0], s = hsv[1], v = hsv[2];
        if (s < 0.28f && v > 0.35f) return WHITE;
        if (h < 18f || h >= 335f) return RED;
        if (h < 45f) return ORANGE;
        if (h < 90f) return YELLOW;
        if (h < 175f) return GREEN;
        if (h < 275f) return BLUE;
        return RED;
    }

    private Palette() {}
}
