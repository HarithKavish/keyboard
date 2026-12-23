package com.harithkavish.keyboard;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * Whether the glass can be read, and whether it can be seen.
 *
 * <p>The keyboard cannot know what is behind it, so the default panes have to
 * work over both ends: a white app and a black one, in either treatment.
 */
public class GlassTest {

    private static final int WHITE = 0xFFFFFFFF;
    private static final int BLACK = 0xFF000000;
    /** WCAG AA for text this size. */
    private static final double READABLE = 4.5;

    @Test
    public void darkGlassIsReadableOverAWhiteApp() {
        assertReadable(true, WHITE);
        assertReadable(true, BLACK);
    }

    @Test
    public void paleGlassIsReadableOverABlackApp() {
        assertReadable(false, BLACK);
        assertReadable(false, WHITE);
    }

    @Test
    public void darkGlassDoesNotVanishIntoABlackApp() {
        // Black glass over black is only an outline, which is what it used to be.
        assertTrue(contrast(over(Glass.top(true, 1f), BLACK), BLACK) > 1.15);
    }

    @Test
    public void somethingStillShowsThrough() {
        for (boolean night : new boolean[]{true, false}) {
            for (int pane : panes(night)) {
                assertTrue(contrast(over(pane, WHITE), over(pane, BLACK)) > 1.2);
            }
        }
    }

    @Test
    public void inkFollowsTheAccentsOwnTone() {
        for (int accent : new int[]{0xFFA8C7FA, 0xFF2F5FB8, 0xFFFFB4AB, 0xFF7A2E2E}) {
            assertTrue(contrast(Glass.inkOn(accent), accent) > READABLE);
        }
    }

    @Test
    public void alphaReplacesAlphaAndLeavesTheColour() {
        assertEquals(0x80A8C7FA, Glass.withAlpha(0xFFA8C7FA, 0x80));
    }

    private static int[] panes(boolean night) {
        return new int[]{Glass.top(night, 1f), Glass.bottom(night, 1f),
            Glass.backTop(night, 1f), Glass.backBottom(night, 1f)};
    }

    private static void assertReadable(boolean night, int app) {
        for (int pane : panes(night)) {
            double ratio = contrast(Glass.ink(night), over(pane, app));
            assertTrue("night=" + night + " app=" + Integer.toHexString(app) + " pane="
                    + Integer.toHexString(pane) + " ratio=" + ratio, ratio >= READABLE);
        }
    }

    private static int over(int argb, int under) {
        double a = (argb >>> 24) / 255.0;
        int out = 0xFF;
        for (int shift = 16; shift >= 0; shift -= 8) {
            double c = ((argb >> shift) & 0xFF) * a + ((under >> shift) & 0xFF) * (1 - a);
            out = (out << 8) | (int) Math.round(c);
        }
        return out;
    }

    private static double contrast(int a, int b) {
        double la = luminance(a);
        double lb = luminance(b);
        return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05);
    }

    private static double luminance(int color) {
        double sum = 0;
        double[] weights = {0.2126, 0.7152, 0.0722};
        for (int i = 0; i < 3; i++) {
            double c = ((color >> (16 - 8 * i)) & 0xFF) / 255.0;
            sum += weights[i] * (c <= 0.03928 ? c / 12.92
                    : Math.pow((c + 0.055) / 1.055, 2.4));
        }
        return sum;
    }
}
