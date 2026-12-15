package com.techgenius.tvoslauncher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import java.util.Calendar;
import java.util.Random;

/**
 * Seasonal themes for Home, ported from the Mi TV launcher in debloated-tv: Christmas hangs a
 * string of twinkling lights along the top edge and lets snow fall over the screen; New Year
 * (fork) hangs gold lights and sets off fireworks instead of the snow. A theme
 * switches itself on between two dates; Settings can also pin one, or none.
 */
final class Themes {

    static final String PREF_KEY = "seasonal_theme";
    static final String AUTO = "auto";
    static final String NONE = "none";
    static final String CHRISTMAS = "christmas";
    static final String NEW_YEAR = "newyear";

    /** Christmas runs from 1 to 30 December, New Year from 31 December to 6 January (month * 100 + day). */
    private static final int CHRISTMAS_FROM = 1201, NEW_YEAR_FROM = 1231, NEW_YEAR_TO = 106;

    private Themes() {
    }

    static String choice(Context c) {
        return c.getSharedPreferences("settings", Context.MODE_PRIVATE).getString(PREF_KEY, AUTO);
    }

    static void setChoice(Context c, String choice) {
        c.getSharedPreferences("settings", Context.MODE_PRIVATE).edit().putString(PREF_KEY, choice).apply();
    }

    /** The automatic theme for a date: NEW_YEAR, CHRISTMAS or NONE. */
    static String seasonal(Calendar now) {
        int md = (now.get(Calendar.MONTH) + 1) * 100 + now.get(Calendar.DAY_OF_MONTH);
        if (md >= NEW_YEAR_FROM || md <= NEW_YEAR_TO) return NEW_YEAR;
        if (md >= CHRISTMAS_FROM) return CHRISTMAS;
        return NONE;
    }

    /** The theme on screen now: CHRISTMAS, NEW_YEAR or NONE. */
    static String active(Context c) {
        String choice = choice(c);
        if (CHRISTMAS.equals(choice) || NEW_YEAR.equals(choice) || NONE.equals(choice)) return choice;
        return seasonal(Calendar.getInstance());
    }

    /** The effects of the active theme over Home, or null for none. They never take focus or touches. */
    static Layer buildLayer(Context c) {
        String theme = active(c);
        if (NONE.equals(theme)) return null;
        return new Layer(c, NEW_YEAR.equals(theme));
    }

    /**
     * Snow (Christmas) or fireworks (New Year) over the whole screen and lights along the top;
     * animate only while Home is in front.
     */
    static final class Layer extends FrameLayout {
        private final View sky;
        private final LightsView lights;

        Layer(Context c, boolean newYear) {
            super(c);
            setFocusable(false);
            setClickable(false);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
            float dp = c.getResources().getDisplayMetrics().density;
            sky = newYear ? new FireworksView(c) : new SnowView(c);
            addView(sky, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            lights = new LightsView(c, newYear ? GOLD_COLORS : XMAS_COLORS);
            addView(lights, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.round(52 * dp), Gravity.TOP));
        }

        void setRunning(boolean on) {
            if (sky instanceof SnowView) ((SnowView) sky).setRunning(on);
            else ((FireworksView) sky).setRunning(on);
            lights.setRunning(on);
        }
    }

    /** Falling snow. ~30 fps: the TV's GPU is busy enough with the glass. */
    static final class SnowView extends View {
        private static final int COUNT = 70;
        private static final long FRAME_MS = 33;

        private final float[] baseX = new float[COUNT], y = new float[COUNT], radius = new float[COUNT],
                speed = new float[COUNT], phase = new float[COUNT], sway = new float[COUNT], freq = new float[COUNT];
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float dp;
        private boolean running;
        private long last;
        private float time;

        SnowView(Context c) {
            super(c);
            dp = c.getResources().getDisplayMetrics().density;
            paint.setColor(0xFFFFFFFF);
        }

        @Override
        protected void onSizeChanged(int w, int h, int ow, int oh) {
            Random r = new Random(7);
            for (int i = 0; i < COUNT; i++) {
                float size = r.nextFloat();                       // bigger = nearer = faster
                radius[i] = (1.1f + size * 2.6f) * dp;
                speed[i] = (20f + size * 42f) * dp;
                sway[i] = (6f + r.nextFloat() * 14f) * dp;
                freq[i] = 0.5f + r.nextFloat() * 0.8f;
                phase[i] = r.nextFloat() * 6.283f;
                baseX[i] = r.nextFloat() * w;
                y[i] = r.nextFloat() * h;
            }
        }

        void setRunning(boolean on) {
            running = on;
            last = 0;
            if (on) invalidate();
        }

        @Override
        protected void onDraw(Canvas c) {
            long now = System.nanoTime();
            float dt = last == 0 ? 0f : Math.min(0.05f, (now - last) / 1e9f);
            last = now;
            time += dt;
            int h = getHeight();
            for (int i = 0; i < COUNT; i++) {
                y[i] += speed[i] * dt;
                if (y[i] - radius[i] > h) y[i] = -radius[i];
                float x = baseX[i] + sway[i] * (float) Math.sin(time * freq[i] + phase[i]);
                paint.setAlpha(110 + Math.round(radius[i] / dp * 40f));
                c.drawCircle(x, y[i], radius[i], paint);
            }
            if (running) postInvalidateDelayed(FRAME_MS);
        }
    }

    static final int[] XMAS_COLORS = {0xFFFF3B30, 0xFFFFCC00, 0xFF34C759, 0xFF0A84FF};
    static final int[] GOLD_COLORS = {0xFFFFD60A, 0xFFF5F5F7, 0xFFFFB340, 0xFFE5C07B};

    /**
     * Fireworks: a rocket climbs from the bottom with a short trail, bursts into a ring of sparks
     * that fall with gravity and fade. A few at a time, ~30 fps, fixed pools (no allocation per frame).
     */
    static final class FireworksView extends View {
        private static final int[] COLORS = {0xFFFFD60A, 0xFFFF375F, 0xFF64D2FF, 0xFFBF5AF2, 0xFF30D158,
                0xFFFF9F0A, 0xFFFFFFFF};
        private static final int ROCKETS = 4, SPARKS = 4 * 44, PER_BURST = 44;
        private static final long FRAME_MS = 33;

        private final float dp;
        private final Random r = new Random();
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        // rockets
        private final boolean[] rOn = new boolean[ROCKETS];
        private final float[] rx = new float[ROCKETS], ry = new float[ROCKETS], rvx = new float[ROCKETS],
                rvy = new float[ROCKETS], rApex = new float[ROCKETS];
        private final int[] rColor = new int[ROCKETS];
        // sparks
        private final float[] sx = new float[SPARKS], sy = new float[SPARKS], svx = new float[SPARKS],
                svy = new float[SPARKS], sLife = new float[SPARKS], sMax = new float[SPARKS];
        private final int[] sColor = new int[SPARKS];
        private boolean running;
        private long last;
        private float untilNext = 0.4f;

        FireworksView(Context c) {
            super(c);
            dp = c.getResources().getDisplayMetrics().density;
            paint.setStrokeCap(Paint.Cap.ROUND);
        }

        void setRunning(boolean on) {
            running = on;
            last = 0;
            if (on) invalidate();
        }

        private void launch(int w, int h) {
            for (int i = 0; i < ROCKETS; i++) {
                if (rOn[i]) continue;
                rOn[i] = true;
                rx[i] = w * (0.12f + r.nextFloat() * 0.76f);
                ry[i] = h + 4 * dp;
                rApex[i] = h * (0.12f + r.nextFloat() * 0.30f);
                rvy[i] = -(h * (0.55f + r.nextFloat() * 0.2f));
                rvx[i] = (r.nextFloat() - 0.5f) * 60f * dp;
                rColor[i] = COLORS[r.nextInt(COLORS.length)];
                return;
            }
        }

        private void burst(float x, float y, int color, int h) {
            int placed = 0;
            float power = h * (0.16f + r.nextFloat() * 0.08f);
            int second = r.nextInt(3) == 0 ? COLORS[r.nextInt(COLORS.length)] : color;
            for (int j = 0; j < SPARKS && placed < PER_BURST; j++) {
                if (sLife[j] > 0) continue;
                double a = placed * (2 * Math.PI / PER_BURST) + r.nextFloat() * 0.12f;
                float v = power * (0.75f + r.nextFloat() * 0.35f);
                sx[j] = x;
                sy[j] = y;
                svx[j] = (float) Math.cos(a) * v;
                svy[j] = (float) Math.sin(a) * v;
                sMax[j] = sLife[j] = 1.3f + r.nextFloat() * 0.7f;
                sColor[j] = (placed % 2 == 0) ? color : second;
                placed++;
            }
        }

        @Override
        protected void onDraw(Canvas c) {
            long now = System.nanoTime();
            float dt = last == 0 ? 0f : Math.min(0.05f, (now - last) / 1e9f);
            last = now;
            int w = getWidth(), h = getHeight();
            if (w == 0 || h == 0) {
                if (running) postInvalidateDelayed(FRAME_MS);
                return;
            }
            untilNext -= dt;
            if (untilNext <= 0) {
                launch(w, h);
                untilNext = 0.7f + r.nextFloat() * 1.4f;
            }
            float gravity = h * 0.22f;
            paint.setStrokeWidth(2.2f * dp);
            for (int i = 0; i < ROCKETS; i++) {
                if (!rOn[i]) continue;
                rx[i] += rvx[i] * dt;
                ry[i] += rvy[i] * dt;
                if (ry[i] <= rApex[i]) {
                    rOn[i] = false;
                    burst(rx[i], ry[i], rColor[i], h);
                    continue;
                }
                paint.setColor(rColor[i]);
                paint.setAlpha(90);
                c.drawLine(rx[i], ry[i], rx[i] - rvx[i] * 0.06f, ry[i] - rvy[i] * 0.06f, paint);
                paint.setAlpha(230);
                c.drawCircle(rx[i], ry[i], 2.2f * dp, paint);
            }
            paint.setStrokeWidth(1.8f * dp);
            float drag = (float) Math.pow(0.35f, dt);   // sparks slow down quickly after the burst
            for (int j = 0; j < SPARKS; j++) {
                if (sLife[j] <= 0) continue;
                sLife[j] -= dt;
                if (sLife[j] <= 0) continue;
                svx[j] *= drag;
                svy[j] = svy[j] * drag + gravity * dt;
                sx[j] += svx[j] * dt;
                sy[j] += svy[j] * dt;
                float k = sLife[j] / sMax[j];
                // twinkle a little as they die out
                float tw = k < 0.35f ? (0.6f + 0.4f * (float) Math.sin(now / 4e7 + j)) : 1f;
                paint.setColor(sColor[j]);
                paint.setAlpha(Math.round(235 * k * tw));
                c.drawLine(sx[j], sy[j], sx[j] - svx[j] * 0.05f, sy[j] - svy[j] * 0.05f, paint);
            }
            if (running) postInvalidateDelayed(FRAME_MS);
        }
    }

    /** A string of twinkling lights hanging along the top edge. */
    static final class LightsView extends View {
        private final int[] COLORS;
        private static final int PER_SWAG = 4;

        private final float dp;
        private final Paint wire = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint socket = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint bulb = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint halo = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RadialGradient[] glows;
        private final Path wirePath = new Path();
        private final RectF oval = new RectF();
        private float[] bx = new float[0], by = new float[0];
        private boolean running;
        private float time;
        private long last;

        LightsView(Context c, int[] colors) {
            super(c);
            COLORS = colors;
            glows = new RadialGradient[colors.length];
            dp = c.getResources().getDisplayMetrics().density;
            wire.setStyle(Paint.Style.STROKE);
            wire.setStrokeWidth(1.6f * dp);
            wire.setColor(0xFF2B4A38);
            socket.setColor(0xFF1E2A24);
            for (int i = 0; i < COLORS.length; i++) {
                glows[i] = new RadialGradient(0, 0, 20 * dp, (COLORS[i] & 0xFFFFFF) | 0x99000000,
                        COLORS[i] & 0xFFFFFF, Shader.TileMode.CLAMP);
            }
        }

        @Override
        protected void onSizeChanged(int w, int h, int ow, int oh) {
            int swags = Math.max(1, Math.round(w / (170 * dp)));
            float width = (float) w / swags, sag = 15 * dp, top = 2 * dp;
            bx = new float[swags * PER_SWAG];
            by = new float[swags * PER_SWAG];
            wirePath.reset();
            wirePath.moveTo(0, top);
            for (int s = 0; s < swags; s++) {
                float x0 = s * width;
                wirePath.quadTo(x0 + width / 2f, top + sag * 2f, x0 + width, top);
                for (int k = 0; k < PER_SWAG; k++) {
                    float t = (k + 0.5f) / PER_SWAG;
                    bx[s * PER_SWAG + k] = x0 + width * t;
                    by[s * PER_SWAG + k] = top + sag * 2f * t * (1 - t) * 2f;   // point on the quad curve
                }
            }
        }

        void setRunning(boolean on) {
            running = on;
            last = 0;
            if (on) invalidate();
        }

        @Override
        protected void onDraw(Canvas c) {
            long now = System.nanoTime();
            if (last != 0) time += Math.min(0.2f, (now - last) / 1e9f);
            last = now;
            c.drawPath(wirePath, wire);
            for (int i = 0; i < bx.length; i++) {
                int ci = i % COLORS.length;
                float b = 0.6f + 0.4f * (float) Math.sin(time * 2.4f + i * 1.9f);
                c.save();
                c.translate(bx[i], by[i]);
                c.drawRect(-2.5f * dp, 0, 2.5f * dp, 5 * dp, socket);
                c.translate(0, 11 * dp);
                halo.setShader(glows[ci]);
                halo.setAlpha(Math.round(255 * b));
                c.drawCircle(0, 0, 20 * dp, halo);
                bulb.setColor(COLORS[ci]);
                bulb.setAlpha(Math.round(150 + 105 * b));
                oval.set(-4.5f * dp, -6.5f * dp, 4.5f * dp, 6.5f * dp);
                c.drawOval(oval, bulb);
                c.restore();
            }
            if (running) postInvalidateDelayed(50);
        }
    }
}
