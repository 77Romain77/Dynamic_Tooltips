package fr.thefortressofthieves.dynamictooltips;

/** Geometry in GUI pixels. No Minecraft dependencies. */
public final class TooltipLayout {
    private static final int MARGIN = 5;
    // Vanilla tooltip background extends four pixels beyond the measured contents.
    private static final int BORDER = 4;

    private static int margin(int screen) {
        return Math.min(MARGIN, Math.max(0, (screen - 3) / 2));
    }

    public static float scaleFor(int screenWidth, int screenHeight, int width, int height) {
        if (screenWidth <= 0 || screenHeight <= 0) return 1f;
        double fullWidth = Math.max(0, width) + 2.0 * BORDER;
        double fullHeight = Math.max(0, height) + 2.0 * BORDER;
        if (fullWidth <= screenWidth && fullHeight <= screenHeight) return 1f;
        // Leave one GUI pixel of rounding room for the integer render anchor.
        double sx = Math.max(0.5, screenWidth - 2.0 * margin(screenWidth) - 1) / fullWidth;
        double sy = Math.max(0.5, screenHeight - 2.0 * margin(screenHeight) - 1) / fullHeight;
        return (float) Math.min(1.0, Math.min(sx, sy));
    }

    public static int scaledSize(int size, float scale) {
        return (int) Math.ceil(Math.max(0, size) * (double) scale);
    }

    public static boolean fitsAt(int screen, int size, int position) {
        return position >= BORDER && (long) position + Math.max(0, size) + BORDER <= screen;
    }

    public static int clamp(int screen, int size, int position, float scale) {
        if (screen <= 0 || (scale == 1f && fitsAt(screen, size, position))) return position;
        double min = margin(screen) + BORDER * (double) scale;
        double max = screen - margin(screen) - (Math.max(0, size) + (double) BORDER) * scale;
        int lower = (int) Math.ceil(min);
        int upper = (int) Math.floor(max);
        // If a natural-size tooltip fits but not with both margins, use the screen edges.
        if (lower > upper) {
            lower = (int) Math.ceil(BORDER * (double) scale);
            upper = (int) Math.floor(screen - (Math.max(0, size) + (double) BORDER) * scale);
        }
        if (lower > upper) return lower; // Degenerate viewport; no integer anchor can fit.
        return Math.max(lower, Math.min(upper, position));
    }

    private TooltipLayout() {}
}
