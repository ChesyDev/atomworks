package com.chesy.atomworks.content.knowledge;

/** Electrons per shell of a neutral atom in its ground state. */
public final class ElectronShells {
    /** Main quantum number and capacity of the subshells in the order they fill up. */
    private static final int[][] ORDER = {
        {1, 2}, {2, 2}, {2, 6}, {3, 2}, {3, 6}, {4, 2}, {3, 10}, {4, 6}, {5, 2}, {4, 10}, {5, 6}, {6, 2}, {4, 14}, {5, 10}, {6, 6}, {7, 2}, {5, 14}, {6, 10}, {7, 6}
    };

    private ElectronShells() {
    }

    public static int[] of(int number) {
        int[] shells = new int[7];
        int left = number;
        for (int[] subshell : ORDER) {
            int count = Math.min(left, subshell[1]);
            shells[subshell[0] - 1] += count;
            left -= count;
        }
        switch (number) {
            case 24, 29 -> move(shells, 4, 3, 1);
            case 41, 42, 44, 45, 47 -> move(shells, 5, 4, 1);
            case 46 -> move(shells, 5, 4, 2);
            case 57, 58, 64 -> move(shells, 4, 5, 1);
            case 78, 79 -> move(shells, 6, 5, 1);
            case 89, 91, 92, 93, 96 -> move(shells, 5, 6, 1);
            case 90 -> move(shells, 5, 6, 2);
            case 103 -> move(shells, 6, 7, 1);
            default -> {
            }
        }
        return shells;
    }

    private static void move(int[] shells, int from, int to, int count) {
        shells[from - 1] -= count;
        shells[to - 1] += count;
    }

    /** Number of the outermost shell that holds electrons. */
    public static int count(int[] shells) {
        int last = shells.length;
        while (last > 1 && shells[last - 1] == 0) {
            last--;
        }
        return last;
    }
}
