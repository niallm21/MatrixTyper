package com.niallm.cubesolver;

/**
 * Maps facelet indices (0..53 in URFDLB order, each face row-major as defined
 * by the standard Kociemba facelet layout) onto 3D cubie coordinates.
 *
 * Cubie grid coords are x,y,z in {-1,0,1}: +x right, +y up, +z toward viewer.
 * Sticker slots: 0:+X 1:-X 2:+Y 3:-Y 4:+Z 5:-Z (local cubie frame).
 */
public final class FaceletMap {

    /** Returns {x, y, z, slot} for facelet index i. */
    public static int[] locate(int i) {
        int f = i / 9, idx = i % 9;
        int row = idx / 3, col = idx % 3;
        switch (f) {
            case 0:  return new int[]{col - 1, 1, row - 1, 2};   // U: rows back->front
            case 1:  return new int[]{1, 1 - row, 1 - col, 0};   // R: cols front->back
            case 2:  return new int[]{col - 1, 1 - row, 1, 4};   // F
            case 3:  return new int[]{col - 1, -1, 1 - row, 3};  // D: rows front->back
            case 4:  return new int[]{-1, 1 - row, col - 1, 1};  // L: cols back->front
            default: return new int[]{1 - col, 1 - row, -1, 5};  // B: cols right->left
        }
    }

    private FaceletMap() {}
}
