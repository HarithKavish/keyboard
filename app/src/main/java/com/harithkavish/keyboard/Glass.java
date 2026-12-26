package com.harithkavish.keyboard;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;

/**
 * What a pane of this keyboard's glass is made of, and how one is drawn.
 *
 * <p>The keys, the suggestion strip and the emoji panel all draw the same glass.
 * That has to mean the same code: the colours were tuned together, and two
 * copies would drift apart the first time either was touched. So the decisions
 * live here once, and each view keeps only its own shaders -- which it must,
 * since a vertical gradient is built for one specific height and a key, a
 * suggestion and an emoji cell are all different heights.
 */
final class Glass {

    /** Stacked rather than blurred: three cheap draws read as one soft shadow. */
    static final int[] SHADOW_OFFSET_DP = {3, 2, 1};
    static final int[] SHADOW_ALPHA = {0x16, 0x12, 0x0E};

    private Glass() {
    }

    /**
     * The top of a pane's gradient.
     *
     * <p>Over a dark backdrop the pane tints dark rather than pale. At the
     * opacity needed to hide what is behind it, a pale pane leaves pale glyphs
     * sitting on near-white and unreadable, so which way it tints matters more
     * than how solid it is. The tint still carries the colour behind it: a red
     * wallpaper gives a dark red key.
     *
     * <p>The dark is a cool slate and not black. Black glass over a black app is
     * nothing at all, and it left the keys as bare outlines there.
     */
    static int top(boolean night, float opacityScale) {
        return Appearance.scaleAlpha(night ? 0xA8222938 : 0xE6FFFFFF, opacityScale);
    }

    /**
     * The bottom of a pane's gradient. A shallow range on purpose: a steep
     * top-to-bottom gradient is read as a moulded surface catching a light, a
     * flatter one as frosted.
     */
    static int bottom(boolean night, float opacityScale) {
        return Appearance.scaleAlpha(night ? 0xB31B202C : 0xCCF3F6FC, opacityScale);
    }

    /**
     * A pane that sits back a step, so the letters read as primary. A darker
     * tint rather than a thinner one: thinning it let a pale app wash the label
     * out.
     */
    static int backTop(boolean night, float opacityScale) {
        return Appearance.scaleAlpha(night ? 0x99141821 : 0xD9DDE4F0, opacityScale);
    }

    static int backBottom(boolean night, float opacityScale) {
        return Appearance.scaleAlpha(night ? 0xA60D1017 : 0xC7D0D8E6, opacityScale);
    }

    static Shader body(float height, boolean night, float opacityScale) {
        return vertical(height, top(night, opacityScale), bottom(night, opacityScale));
    }

    static Shader back(float height, boolean night, float opacityScale) {
        return vertical(height, backTop(night, opacityScale),
                backBottom(night, opacityScale));
    }

    /** Glass coloured all the way through, for the one key that acts. */
    static Shader accent(float height, int accent) {
        return vertical(height, withAlpha(accent, 0xF2), withAlpha(accent, 0xD9));
    }

    /** Glass with the accent shining through it: pressed, or switched on. */
    static Shader lit(float height, int accent) {
        return vertical(height, withAlpha(accent, 0x8C), withAlpha(accent, 0x66));
    }

    /**
     * The rim. Light enters a real edge at the top and leaves it at the bottom,
     * so it is bright, nearly gone, then bright again. An even outline is what a
     * drawn box has, and it is what made every key look boxed in.
     */
    static Shader rim(float height, boolean night, float opacityScale) {
        int[] colors = night
                ? new int[]{0x80FFFFFF, 0x1CFFFFFF, 0x14FFFFFF, 0x42FFFFFF}
                : new int[]{0xFFFFFFFF, 0x66FFFFFF, 0x1F5A6B8C, 0x335A6B8C};
        for (int i = 0; i < colors.length; i++) {
            colors[i] = Appearance.scaleAlpha(colors[i], opacityScale);
        }
        return new LinearGradient(0f, 0f, 0f, height, colors,
                new float[]{0f, 0.4f, 0.75f, 1f}, Shader.TileMode.CLAMP);
    }

    static int ink(boolean night) {
        return night ? 0xFFFFFFFF : 0xFF14161C;
    }

    /** What to write on solid accent glass, whichever tone the accent is. */
    static int inkOn(int accent) {
        return Appearance.isLight(accent) ? 0xFF10141C : 0xFFFFFFFF;
    }

    static int withAlpha(int argb, int alpha) {
        return (alpha << 24) | (argb & 0x00FFFFFF);
    }

    static Shader vertical(float height, int top, int bottom) {
        return new LinearGradient(0f, 0f, 0f, height, top, bottom, Shader.TileMode.CLAMP);
    }

    /** A hairline. Anything thicker outlines the pane instead of lighting it. */
    static float rimWidth(float density) {
        return Math.max(1f, density * 0.75f);
    }

    /**
     * Shadow, body and rim, at a rectangle.
     *
     * <p>The pane is drawn at the origin and moved into place, because the
     * shaders are built for a gradient running from y=0 to a given height.
     */
    static void drawPane(Canvas canvas, Paint fill, Paint rim, Paint shadow,
                         float density, float x, float y, float w, float h,
                         float radius, Shader body, Shader rimShade) {
        if (w <= 0f || h <= 0f) {
            return;
        }
        int save = canvas.save();
        canvas.translate(x, y);
        for (int i = 0; i < SHADOW_OFFSET_DP.length; i++) {
            float off = SHADOW_OFFSET_DP[i] * density;
            shadow.setColor(SHADOW_ALPHA[i] << 24);
            canvas.drawRoundRect(off * 0.4f, off, w - off * 0.4f, h + off,
                    radius, radius, shadow);
        }
        fill.setShader(body);
        canvas.drawRoundRect(0f, 0f, w, h, radius, radius, fill);
        rim.setShader(rimShade);
        float half = rim.getStrokeWidth() / 2f;
        canvas.drawRoundRect(half, half, w - half, h - half, radius, radius, rim);
        canvas.restoreToCount(save);
    }

    /**
     * Light coming up through a pane: a wash inside it and a soft bloom around
     * it. {@code amount} runs from 1, a finger on the glass, down to 0.
     *
     * <p>The bloom is stacked for the same reason the shadow is.
     */
    static void drawLight(Canvas canvas, Paint fill, float density, float x, float y,
                          float w, float h, float radius, int color, float amount) {
        if (amount <= 0f) {
            return;
        }
        fill.setShader(null);
        for (int i = 3; i >= 1; i--) {
            float out = i * 1.6f * density;
            fill.setColor(withAlpha(color, Math.round(0x1C * amount)));
            canvas.drawRoundRect(x - out, y - out, x + w + out, y + h + out,
                    radius + out, radius + out, fill);
        }
        fill.setColor(withAlpha(color, Math.round(0x66 * amount)));
        canvas.drawRoundRect(x, y, x + w, y + h, radius, radius, fill);
        // Back to opaque, or the next shader drawn with this paint is dimmed.
        fill.setColor(0xFF000000);
    }
}
