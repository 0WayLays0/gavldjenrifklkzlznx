package com.waylays.arcanes.rp.client;

import net.minecraft.client.gui.GuiGraphics;

/**
 * The screen as a film frames it, shared by everything that tells a scene: the black bands at the top and the bottom
 * (/narration's, an incursion's climax), and a dark frame round the edges.
 */
public final class Cinema {
    private Cinema() {}

    /** The film's black bands, {@code f} (0 to 1) of their full height (a tenth of the screen each), eased in and out. */
    public static void bars(GuiGraphics g, int w, int h, float f) {
        if (f <= 0) {
            return;
        }
        float t = Math.min(1, f);
        float ease = t * t * (3 - 2 * t);
        int band = (int) (h * .1f * ease);
        if (band <= 0) {
            return;
        }
        g.fill(0, 0, w, band, 0xF0000000);
        g.fill(0, h - band, w, h, 0xF0000000);
    }

    /** How far down from the top the bands reach at {@code f} (for what is drawn inside them). */
    public static int band(int h, float f) {
        float t = Math.max(0, Math.min(1, f));
        return (int) (h * .1f * t * t * (3 - 2 * t));
    }

    /** A dark frame round the screen, {@code strength} its darkest at the very edge. */
    public static void vignette(GuiGraphics g, int w, int h, int rgb, float strength) {
        int steps = 24;
        int band = Math.max(steps, Math.min(w, h) / 4);
        for (int i = 0; i < steps; i++) {
            float t = 1 - i / (float) steps;
            int alpha = (int) (255 * Math.min(1, strength) * t * t * .85f);
            int c = alpha << 24 | rgb;
            int in = band * i / steps, step = Math.max(1, band * (i + 1) / steps - in);
            // Each strip of the frame once: top and bottom across, the sides between them
            g.fill(in, in, w - in, in + step, c);
            g.fill(in, h - in - step, w - in, h - in, c);
            g.fill(in, in + step, in + step, h - in - step, c);
            g.fill(w - in - step, in + step, w - in, h - in - step, c);
        }
    }
}
