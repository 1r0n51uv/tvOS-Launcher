package com.techgenius.tvoslauncher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Random;

/**
 * Seasonal themes for Home, ported from the Mi TV launcher in debloated-tv and grown in the fork.
 * Christmas: a fir garland along the top with baubles, bows and coloured lights that change
 * pattern, snowflakes of several shapes, and now and then Santa's sleigh crossing the sky. New Year:
 * gold lights, fireworks of several kinds and, now and then, a shower of banknotes and coins.
 * A theme switches itself on between two dates; Settings can also pin one, or none.
 */
final class Themes {

    static final String PREF_KEY = "seasonal_theme";
    static final String AUTO = "auto";
    static final String NONE = "none";
    static final String CHRISTMAS = "christmas";
    static final String NEW_YEAR = "newyear";

    /** Christmas runs from 1 to 30 December, New Year from 31 December to 6 January (month * 100 + day). */
    private static final int CHRISTMAS_FROM = 1201, NEW_YEAR_FROM = 1231, NEW_YEAR_TO = 106;

    /** ~30 fps for everything: the TV's GPU is busy enough with the glass. */
    private static final long FRAME_MS = 33;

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

    /** One view drawn every frame while Home is in front. */
    abstract static class Anim extends View {
        final float dp;
        boolean running;
        long last;

        Anim(Context c) {
            super(c);
            dp = c.getResources().getDisplayMetrics().density;
        }

        void setRunning(boolean on) {
            running = on;
            last = 0;
            if (on) invalidate();
        }

        /** Set by frame() when nothing is on screen (no sleigh, no banknotes): redraw only once a second. */
        boolean idle;

        long frameMs() {
            return FRAME_MS;
        }

        abstract void frame(Canvas c, float dt, int w, int h);

        @Override
        protected final void onDraw(Canvas c) {
            long now = System.nanoTime();
            float dt = last == 0 ? 0f : Math.min(0.05f, (now - last) / 1e9f);
            // After an idle second the step is capped, but time still passes for the timers.
            if (idle) dt = Math.min(1.1f, last == 0 ? 0f : (now - last) / 1e9f);
            last = now;
            int w = getWidth(), h = getHeight();
            if (w > 0 && h > 0) frame(c, idle ? Math.min(dt, 0.05f) : dt, w, h);
            if (idle && w > 0) timerTick(dt);
            if (running) postInvalidateDelayed(idle ? 1000L : frameMs());
        }

        /** Idle views advance their wait timers here, by the real time passed. */
        void timerTick(float dt) {
        }
    }

    /**
     * Christmas: falling flakes, Santa, the garland. New Year: fireworks, money,
     * gold lights. Only drawn while Home is in front.
     */
    static final class Layer extends FrameLayout {
        private final List<Anim> anims = new ArrayList<Anim>();

        Layer(Context c, boolean newYear) {
            super(c);
            setFocusable(false);
            setClickable(false);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
            float dp = c.getResources().getDisplayMetrics().density;
            if (newYear) {
                add(new FireworksView(c), ViewGroup.LayoutParams.MATCH_PARENT, Gravity.NO_GRAVITY);
                add(new MoneyView(c), ViewGroup.LayoutParams.MATCH_PARENT, Gravity.NO_GRAVITY);
                add(new LightsView(c, GOLD_COLORS), Math.round(52 * dp), Gravity.TOP);
            } else {
                add(new SantaView(c), ViewGroup.LayoutParams.MATCH_PARENT, Gravity.NO_GRAVITY);
                add(new SnowView(c), ViewGroup.LayoutParams.MATCH_PARENT, Gravity.NO_GRAVITY);
                add(new GarlandView(c), Math.round(70 * dp), Gravity.TOP);
            }
        }

        private void add(Anim v, int height, int gravity) {
            anims.add(v);
            addView(v, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, height, gravity));
        }

        void setRunning(boolean on) {
            for (Anim a : anims) a.setRunning(on);
        }
    }

    // ============================================================================ Christmas

    /** Falling snow: round flakes, six-armed crystals and small stars, turning slowly. */
    static final class SnowView extends Anim {
        private static final int COUNT = 42;

        private final float[] baseX = new float[COUNT], y = new float[COUNT], radius = new float[COUNT],
                speed = new float[COUNT], phase = new float[COUNT], sway = new float[COUNT], freq = new float[COUNT],
                spin = new float[COUNT];
        private final int[] shape = new int[COUNT];
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path star = new Path();
        private float time;

        SnowView(Context c) {
            super(c);
            fill.setColor(0xFFFFFFFF);
            stroke.setColor(0xFFFFFFFF);
            stroke.setStyle(Paint.Style.STROKE);
            stroke.setStrokeCap(Paint.Cap.ROUND);
        }

        @Override
        protected void onSizeChanged(int w, int h, int ow, int oh) {
            Random r = new Random(7);
            for (int i = 0; i < COUNT; i++) {
                float size = r.nextFloat();                       // bigger = nearer = faster
                int s = r.nextInt(10);
                shape[i] = s < 6 ? 0 : s < 9 ? 1 : 2;              // dots, crystals, stars
                radius[i] = (shape[i] == 0 ? 1.1f + size * 2.6f : 3.2f + size * 3.6f) * dp;
                speed[i] = (20f + size * 42f) * dp;
                sway[i] = (6f + r.nextFloat() * 14f) * dp;
                freq[i] = 0.5f + r.nextFloat() * 0.8f;
                phase[i] = r.nextFloat() * 6.283f;
                spin[i] = (r.nextFloat() - 0.5f) * 1.6f;
                baseX[i] = r.nextFloat() * w;
                y[i] = r.nextFloat() * h;
            }
        }

        @Override
        long frameMs() {
            return 40;
        }

        @Override
        void frame(Canvas c, float dt, int w, int h) {
            time += dt;
            for (int i = 0; i < COUNT; i++) {
                y[i] += speed[i] * dt;
                if (y[i] - radius[i] > h) y[i] = -radius[i];
                float x = baseX[i] + sway[i] * (float) Math.sin(time * freq[i] + phase[i]);
                int alpha = 110 + Math.min(130, Math.round(radius[i] / dp * 30f));
                if (shape[i] == 0) {
                    fill.setAlpha(alpha);
                    c.drawCircle(x, y[i], radius[i], fill);
                    continue;
                }
                c.save();
                c.translate(x, y[i]);
                c.rotate((time * spin[i] + phase[i]) * 57.3f);
                float r = radius[i];
                if (shape[i] == 1) {
                    // Six arms, each with a little V near the tip.
                    stroke.setAlpha(alpha);
                    stroke.setStrokeWidth(Math.max(1f, 0.9f * dp));
                    for (int k = 0; k < 6; k++) {
                        c.drawLine(0, 0, 0, -r, stroke);
                        c.drawLine(0, -r * 0.6f, -r * 0.28f, -r * 0.82f, stroke);
                        c.drawLine(0, -r * 0.6f, r * 0.28f, -r * 0.82f, stroke);
                        c.rotate(60f);
                    }
                } else {
                    star.reset();
                    for (int k = 0; k < 10; k++) {
                        double a = k * Math.PI / 5 - Math.PI / 2;
                        float rr = (k % 2 == 0) ? r : r * 0.42f;
                        float px = (float) Math.cos(a) * rr, py = (float) Math.sin(a) * rr;
                        if (k == 0) star.moveTo(px, py); else star.lineTo(px, py);
                    }
                    star.close();
                    fill.setAlpha(alpha);
                    c.drawPath(star, fill);
                }
                c.restore();
            }
        }
    }

    /** Santa's sleigh with four reindeer crossing the sky every minute or so, leaving gold sparkles. */
    static final class SantaView extends Anim {
        private final Random r = new Random();
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final RectF oval = new RectF();
        private static final int DUST = 90;
        private final float[] dx = new float[DUST], dy = new float[DUST], dl = new float[DUST];
        private int dustNext;
        private float wait = 5f, t = -1f, duration, yBase, yEnd, scale = 1f, gallop;

        @Override
        void timerTick(float dt) {
            wait -= dt;
        }
        private boolean toRight;

        SantaView(Context c) {
            super(c);
            line.setStyle(Paint.Style.STROKE);
            line.setStrokeCap(Paint.Cap.ROUND);
        }

        @Override
        void frame(Canvas c, float dt, int w, int h) {
            // Sparkles left behind keep fading even after the sleigh is gone.
            for (int i = 0; i < DUST; i++) {
                if (dl[i] <= 0) continue;
                dl[i] -= dt;
                dy[i] += 12 * dp * dt;
                p.setColor(0xFFFFE08A);
                p.setAlpha(Math.max(0, Math.round(230 * dl[i] / 1.4f)));
                c.drawCircle(dx[i], dy[i], 1.6f * dp, p);
            }
            if (t < 0) {
                boolean dust = false;
                for (int i = 0; i < DUST; i++) if (dl[i] > 0) { dust = true; break; }
                idle = !dust;
                if (!idle) { wait -= dt; }
                if (wait > 0) return;
                idle = false;
                t = 0;
                toRight = r.nextBoolean();
                duration = 9f + r.nextFloat() * 5f;
                // Anywhere on the screen, climbing, diving or level, and in different sizes (near / far).
                yBase = h * (0.10f + r.nextFloat() * 0.62f);
                yEnd = h * (0.08f + r.nextFloat() * 0.62f);
                scale = 0.7f + r.nextFloat() * 0.6f;
            }
            t += dt;
            gallop += dt;
            float s = dp * scale;
            float span = 240 * s;
            float k = t / duration;
            if (k >= 1f) {
                t = -1f;
                wait = 14f + r.nextFloat() * 22f;
                return;
            }
            float x = toRight ? -span + (w + span * 2) * k : w + span - (w + span * 2) * k;
            float y = yBase + (yEnd - yBase) * k - (float) Math.sin(k * Math.PI) * h * 0.05f
                    + (float) Math.sin(gallop * 3f) * 3 * dp;
            // Trail of sparkles from the sleigh's back.
            if (r.nextFloat() < 0.8f) {
                int i = dustNext++ % DUST;
                dx[i] = x + (toRight ? -6 * s : 6 * s) + (r.nextFloat() - 0.5f) * 8 * dp;
                dy[i] = y - 10 * s + (r.nextFloat() - 0.5f) * 10 * dp;
                dl[i] = 0.8f + r.nextFloat() * 0.6f;
            }
            c.save();
            c.translate(x, y);
            if (!toRight) c.scale(-1, 1);
            c.scale(s, s);
            drawTeam(c);
            c.restore();
        }

        /** Drawn facing right, in units of ~1dp, origin at the sleigh's back runner. */
        private void drawTeam(Canvas c) {
            // Reindeer, front one (Rudolph) last so the reins line up.
            float[] heads = new float[8];
            for (int i = 0; i < 4; i++) {
                float rx = 78 + i * 38;
                float bob = (float) Math.sin(gallop * 9f + i * 1.3f) * 2.2f;
                drawReindeer(c, rx, -20 + bob, i == 3, i);
                heads[i * 2] = rx + 17;
                heads[i * 2 + 1] = -34 + bob;
            }
            // Reins from Santa's hands to each reindeer's head.
            line.setColor(0xFF6B3A1E);
            line.setStrokeWidth(0.9f);
            for (int i = 0; i < 4; i++) c.drawLine(32, -27, heads[i * 2] - 4, heads[i * 2 + 1] + 4, line);
            // Runner.
            line.setColor(0xFFE8C15A);
            line.setStrokeWidth(2.4f);
            path.reset();
            path.moveTo(-6, 0);
            path.lineTo(52, 0);
            path.quadTo(62, 0, 62, -9);
            c.drawPath(path, line);
            line.setStrokeWidth(1.8f);
            c.drawLine(8, 0, 8, -7, line);
            c.drawLine(40, 0, 40, -7, line);
            // Gift sack.
            p.setColor(0xFF2E7D32);
            c.drawCircle(9, -24, 8.5f, p);
            p.setColor(0xFFE8C15A);
            c.drawRect(8, -33, 10, -16, p);
            // Santa.
            p.setColor(0xFFD32F2F);
            c.drawCircle(25, -25, 9.5f, p);
            p.setColor(0xFFFFD7B8);
            c.drawCircle(27, -37, 5f, p);
            p.setColor(0xFFFFFFFF);
            c.drawCircle(29, -33, 4.6f, p);
            p.setColor(0xFFD32F2F);
            path.reset();
            path.moveTo(21.5f, -40);
            path.lineTo(32, -40);
            path.lineTo(19, -49);
            path.close();
            c.drawPath(path, p);
            p.setColor(0xFFFFFFFF);
            oval.set(21, -42, 32.5f, -38.5f);
            c.drawRoundRect(oval, 2, 2, p);
            c.drawCircle(19, -49, 2.2f, p);
            // Sleigh body (in front of Santa's legs).
            p.setColor(0xFFB71C1C);
            path.reset();
            path.moveTo(0, -7);
            path.lineTo(46, -7);
            path.quadTo(57, -9, 55, -24);
            path.lineTo(47, -19);
            path.lineTo(15, -19);
            path.quadTo(3, -31, -5, -27);
            path.quadTo(-3, -15, 0, -7);
            path.close();
            c.drawPath(path, p);
            line.setColor(0xFFE8C15A);
            line.setStrokeWidth(1.4f);
            c.drawLine(2, -11, 47, -11, line);
        }

        private void drawReindeer(Canvas c, float x, float y, boolean rudolph, int i) {
            int fur = 0xFF8D5A2B;
            // Legs galloping: front pair and back pair swing opposite.
            float sw = (float) Math.sin(gallop * 9f + i * 1.3f) * 0.55f;
            line.setColor(0xFF6D4320);
            line.setStrokeWidth(2.2f);
            drawLeg(c, x + 7, y + 3, sw);
            drawLeg(c, x + 4, y + 3, -sw * 0.8f);
            drawLeg(c, x - 7, y + 3, -sw);
            drawLeg(c, x - 4, y + 3, sw * 0.8f);
            p.setColor(fur);
            oval.set(x - 12, y - 6, x + 12, y + 5);
            c.drawOval(oval, p);
            // Tail.
            p.setColor(0xFFF3E5D0);
            c.drawCircle(x - 12, y - 4, 2.2f, p);
            // Neck and head.
            p.setColor(fur);
            path.reset();
            path.moveTo(x + 6, y - 4);
            path.lineTo(x + 12, y - 15);
            path.lineTo(x + 16, y - 12);
            path.lineTo(x + 11, y + 1);
            path.close();
            c.drawPath(path, p);
            oval.set(x + 11, y - 18, x + 23, y - 11);
            c.drawOval(oval, p);
            // Antlers.
            line.setColor(0xFFC8A27A);
            line.setStrokeWidth(1.3f);
            c.drawLine(x + 14, y - 17, x + 11, y - 25, line);
            c.drawLine(x + 12, y - 22, x + 8, y - 24, line);
            c.drawLine(x + 11, y - 25, x + 14, y - 28, line);
            c.drawLine(x + 16, y - 17, x + 17, y - 26, line);
            c.drawLine(x + 17, y - 23, x + 20, y - 26, line);
            // Eye and nose.
            p.setColor(0xFF1A1A1A);
            c.drawCircle(x + 17, y - 15.5f, 0.9f, p);
            if (rudolph) {
                float glow = 0.6f + 0.4f * (float) Math.sin(gallop * 6f);
                p.setColor(0xFFFF1744);
                p.setAlpha(Math.round(90 * glow));
                c.drawCircle(x + 23, y - 14, 5f, p);
                p.setAlpha(255);
                c.drawCircle(x + 23, y - 14, 2.3f, p);
            } else {
                p.setColor(0xFF3E2723);
                c.drawCircle(x + 23, y - 14, 1.5f, p);
            }
            // Harness.
            p.setColor(0xFFC62828);
            c.drawRect(x + 2, y - 6, x + 4.5f, y + 5, p);
        }

        private void drawLeg(Canvas c, float x, float y, float angle) {
            float len = 10f;
            float ex = x + (float) Math.sin(angle) * len, ey = y + (float) Math.cos(angle) * len;
            c.drawLine(x, y, ex, ey, line);
        }
    }

    // ============================================================================ New Year

    /**
     * Fireworks of several kinds: peony, chrysanthemum (long trails), willow (gold, drooping), ring,
     * double ring, palm, glitter (strobing sparks) and crossette (sparks that split). Rockets go up one
     * at a time or in salvos. Fixed pools, no allocation per frame.
     */
    static final class FireworksView extends Anim {
        private static final int[] COLORS = {0xFFFFD60A, 0xFFFF375F, 0xFF64D2FF, 0xFFBF5AF2, 0xFF30D158,
                0xFFFF9F0A, 0xFFFFFFFF, 0xFFFF6482};
        private static final int PEONY = 0, CHRYS = 1, WILLOW = 2, RING = 3, DOUBLE = 4, PALM = 5,
                GLITTER = 6, CROSSETTE = 7, KINDS = 8;
        private static final int ROCKETS = 12, SPARKS = 1500;

        private final Random r = new Random();
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final boolean[] rOn = new boolean[ROCKETS];
        private final float[] rx = new float[ROCKETS], ry = new float[ROCKETS], rvx = new float[ROCKETS],
                rvy = new float[ROCKETS], rApex = new float[ROCKETS];
        private final int[] rColor = new int[ROCKETS], rKind = new int[ROCKETS];
        private final float[] sx = new float[SPARKS], sy = new float[SPARKS], svx = new float[SPARKS],
                svy = new float[SPARKS], sLife = new float[SPARKS], sMax = new float[SPARKS],
                sDrag = new float[SPARKS], sGrav = new float[SPARKS], sTrail = new float[SPARKS],
                sWidth = new float[SPARKS];
        private final int[] sColor = new int[SPARKS];
        private final boolean[] sStrobe = new boolean[SPARKS], sSplit = new boolean[SPARKS];
        private int sNext;
        private float untilNext = 0.3f, time;
        // Flash of light in the sky at each burst.
        private float flashX, flashY, flash;
        private int flashColor;

        FireworksView(Context c) {
            super(c);
            paint.setStrokeCap(Paint.Cap.ROUND);
        }

        @Override
        long frameMs() {
            return 40;
        }

        private void launch(int w, int h, float xFrac, int kind) {
            for (int i = 0; i < ROCKETS; i++) {
                if (rOn[i]) continue;
                rOn[i] = true;
                rx[i] = w * xFrac;
                ry[i] = h + 4 * dp;
                rApex[i] = h * (0.10f + r.nextFloat() * 0.32f);
                rvy[i] = -(h * (0.6f + r.nextFloat() * 0.2f));
                rvx[i] = (r.nextFloat() - 0.5f) * 70f * dp;
                rColor[i] = COLORS[r.nextInt(COLORS.length)];
                rKind[i] = kind;
                return;
            }
        }

        private int spark(float x, float y, double ang, float v, int color, float life, float drag, float grav,
                          float trail, float width, boolean strobe, boolean split) {
            int j = -1;
            for (int n = 0; n < SPARKS; n++) {
                int k = (sNext + n) % SPARKS;
                if (sLife[k] <= 0) {
                    j = k;
                    break;
                }
            }
            if (j < 0) return -1;
            sNext = (j + 1) % SPARKS;
            sx[j] = x;
            sy[j] = y;
            svx[j] = (float) Math.cos(ang) * v;
            svy[j] = (float) Math.sin(ang) * v;
            sMax[j] = sLife[j] = life;
            sColor[j] = color;
            sDrag[j] = drag;
            sGrav[j] = grav;
            sTrail[j] = trail;
            sWidth[j] = width;
            sStrobe[j] = strobe;
            sSplit[j] = split;
            return j;
        }

        private void burst(float x, float y, int color, int kind, int h) {
            float power = h * (0.17f + r.nextFloat() * 0.08f);
            int second = COLORS[r.nextInt(COLORS.length)];
            float g = h * 0.22f;
            flashX = x;
            flashY = y;
            flash = 1f;
            flashColor = color;
            switch (kind) {
                case CHRYS: {
                    int n = 70;
                    for (int i = 0; i < n; i++) {
                        spark(x, y, i * 2 * Math.PI / n + r.nextFloat() * 0.1f, power * (0.8f + r.nextFloat() * 0.3f),
                                color, 1.6f + r.nextFloat() * 0.6f, 0.4f, g, 0.12f, 1.6f * dp, false, false);
                    }
                    break;
                }
                case WILLOW: {
                    int n = 60;
                    for (int i = 0; i < n; i++) {
                        spark(x, y, r.nextFloat() * 2 * Math.PI, power * (0.5f + r.nextFloat() * 0.5f),
                                0xFFFFC857, 3.0f + r.nextFloat() * 1.0f, 0.25f, g * 0.6f, 0.22f, 1.4f * dp, false, false);
                    }
                    break;
                }
                case RING: {
                    int n = 48;
                    double tilt = r.nextFloat() * Math.PI;
                    for (int i = 0; i < n; i++) {
                        double a = i * 2 * Math.PI / n;
                        // A ring seen at an angle: an ellipse.
                        float vx = (float) Math.cos(a) * power, vy = (float) Math.sin(a) * power * 0.45f;
                        double ang = Math.atan2(vy, vx) + tilt;
                        float v = (float) Math.hypot(vx, vy);
                        spark(x, y, ang, v, color, 1.5f, 0.35f, g * 0.7f, 0.05f, 2.0f * dp, false, false);
                    }
                    break;
                }
                case DOUBLE: {
                    int n = 40;
                    for (int i = 0; i < n; i++) {
                        double a = i * 2 * Math.PI / n;
                        spark(x, y, a, power, color, 1.6f, 0.35f, g, 0.06f, 1.9f * dp, false, false);
                        spark(x, y, a + Math.PI / n, power * 0.55f, second, 1.4f, 0.35f, g, 0.06f, 1.9f * dp, false, false);
                    }
                    break;
                }
                case PALM: {
                    int n = 8;
                    for (int i = 0; i < n; i++) {
                        double a = i * 2 * Math.PI / n + r.nextFloat() * 0.2f;
                        for (int k = 0; k < 6; k++) {   // a thick branch made of sparks close together
                            spark(x, y, a + (r.nextFloat() - 0.5f) * 0.05f, power * (0.85f + k * 0.04f),
                                    0xFFFFD27A, 2.0f, 0.4f, g * 0.9f, 0.14f, 2.6f * dp, false, false);
                        }
                    }
                    break;
                }
                case GLITTER: {
                    int n = 90;
                    for (int i = 0; i < n; i++) {
                        spark(x, y, r.nextFloat() * 2 * Math.PI, power * (0.3f + r.nextFloat() * 0.7f),
                                0xFFFFFFFF, 1.8f + r.nextFloat() * 0.8f, 0.4f, g * 0.8f, 0.0f, 2.2f * dp, true, false);
                    }
                    break;
                }
                case CROSSETTE: {
                    int n = 14;
                    for (int i = 0; i < n; i++) {
                        spark(x, y, i * 2 * Math.PI / n, power * 0.75f, color, 0.9f, 0.5f, g * 0.6f, 0.1f,
                                2.2f * dp, false, true);
                    }
                    break;
                }
                default: { // PEONY
                    int n = 56;
                    for (int i = 0; i < n; i++) {
                        spark(x, y, i * 2 * Math.PI / n + r.nextFloat() * 0.12f, power * (0.75f + r.nextFloat() * 0.35f),
                                (i % 2 == 0) ? color : second, 1.3f + r.nextFloat() * 0.7f, 0.35f, g, 0.05f,
                                1.8f * dp, false, false);
                    }
                    break;
                }
            }
        }

        @Override
        void frame(Canvas c, float dt, int w, int h) {
            time += dt;
            untilNext -= dt;
            if (untilNext <= 0) {
                if (r.nextInt(5) == 0) {
                    // Salvo: 3 to 5 rockets of one kind fanned across the sky.
                    int n = 3 + r.nextInt(3), kind = r.nextInt(KINDS);
                    for (int i = 0; i < n; i++) launch(w, h, 0.12f + 0.76f * (i + 0.5f) / n, kind);
                    untilNext = 2.2f + r.nextFloat() * 1.2f;
                } else {
                    launch(w, h, 0.1f + r.nextFloat() * 0.8f, r.nextInt(KINDS));
                    untilNext = 0.35f + r.nextFloat() * 0.9f;
                }
            }
            if (flash > 0) {
                glow.setShader(new RadialGradient(flashX, flashY, h * 0.35f,
                        (flashColor & 0xFFFFFF) | (Math.round(40 * flash) << 24), flashColor & 0xFFFFFF,
                        Shader.TileMode.CLAMP));
                c.drawCircle(flashX, flashY, h * 0.35f, glow);
                flash -= dt * 2.5f;
            }
            paint.setStrokeWidth(2.2f * dp);
            for (int i = 0; i < ROCKETS; i++) {
                if (!rOn[i]) continue;
                rx[i] += rvx[i] * dt;
                ry[i] += rvy[i] * dt;
                if (ry[i] <= rApex[i]) {
                    rOn[i] = false;
                    burst(rx[i], ry[i], rColor[i], rKind[i], h);
                    continue;
                }
                paint.setColor(0xFFFFE3A3);
                paint.setAlpha(80);
                c.drawLine(rx[i], ry[i], rx[i] - rvx[i] * 0.08f, ry[i] - rvy[i] * 0.08f, paint);
                paint.setAlpha(230);
                c.drawCircle(rx[i], ry[i], 2.0f * dp, paint);
            }
            for (int j = 0; j < SPARKS; j++) {
                if (sLife[j] <= 0) continue;
                sLife[j] -= dt;
                if (sLife[j] <= 0) {
                    if (sSplit[j]) {   // crossette: four small sparks fly off where it dies
                        for (int k = 0; k < 4; k++) {
                            spark(sx[j], sy[j], k * Math.PI / 2 + Math.PI / 4, h * 0.07f, sColor[j], 0.8f, 0.4f,
                                    h * 0.2f, 0.06f, 1.6f * dp, false, false);
                        }
                    }
                    continue;
                }
                float drag = (float) Math.pow(sDrag[j], dt);
                svx[j] *= drag;
                svy[j] = svy[j] * drag + sGrav[j] * dt;
                sx[j] += svx[j] * dt;
                sy[j] += svy[j] * dt;
                float k = sLife[j] / sMax[j];
                float a = k;
                if (sStrobe[j]) a *= ((int) ((time + j * 0.37f) * 14f) % 3 == 0) ? 1f : 0.1f;
                else if (k < 0.35f) a *= 0.6f + 0.4f * (float) Math.sin(time * 25f + j);
                paint.setColor(sColor[j]);
                paint.setAlpha(Math.max(0, Math.round(240 * a)));
                paint.setStrokeWidth(sWidth[j]);
                float tr = sTrail[j];
                if (tr <= 0.001f) c.drawCircle(sx[j], sy[j], sWidth[j] * 0.6f, paint);
                else c.drawLine(sx[j], sy[j], sx[j] - svx[j] * tr, sy[j] - svy[j] * tr, paint);
            }
        }
    }

    /** Now and then a shower of banknotes and coins that flutter down, flipping over. */
    static final class MoneyView extends Anim {
        private static final int COUNT = 46;
        private static final int[] NOTE_COLORS = {0xFFE59A4C, 0xFF5B8BD6, 0xFF6BAF6B, 0xFFD46A6A, 0xFFB98BD0};
        private static final String[] NOTE_VALUES = {"50", "20", "100", "10", "500"};

        private final Random r = new Random();
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private final float[] x = new float[COUNT], y = new float[COUNT], vy = new float[COUNT], sway = new float[COUNT],
                phase = new float[COUNT], flip = new float[COUNT], rot = new float[COUNT];
        private final int[] kind = new int[COUNT];   // -1 off, 0 coin, 1.. note colour + 1
        private float wait = 18f, shower = 0f, spawn, time;

        @Override
        void timerTick(float dt) {
            wait -= dt;
        }

        MoneyView(Context c) {
            super(c);
            text.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
            text.setTextAlign(Paint.Align.CENTER);
            for (int i = 0; i < COUNT; i++) kind[i] = -1;
        }

        @Override
        void frame(Canvas c, float dt, int w, int h) {
            time += dt;
            boolean any = false;
            for (int i = 0; i < COUNT; i++) if (kind[i] >= 0) { any = true; break; }
            idle = shower <= 0 && !any;
            if (shower <= 0) {
                if (!idle) wait -= dt;
                if (wait <= 0) {
                    shower = 6f + r.nextFloat() * 3f;
                    wait = 35f + r.nextFloat() * 40f;
                    idle = false;
                }
            } else {
                shower -= dt;
                spawn -= dt;
                if (spawn <= 0) {
                    spawn = 0.12f + r.nextFloat() * 0.18f;
                    for (int i = 0; i < COUNT; i++) {
                        if (kind[i] >= 0) continue;
                        kind[i] = r.nextInt(3) == 0 ? 0 : 1 + r.nextInt(NOTE_COLORS.length);
                        x[i] = r.nextFloat() * w;
                        y[i] = -30 * dp;
                        vy[i] = (kind[i] == 0 ? 110 : 55 + r.nextFloat() * 40) * dp;
                        sway[i] = (kind[i] == 0 ? 6 : 26 + r.nextFloat() * 20) * dp;
                        phase[i] = r.nextFloat() * 6.28f;
                        flip[i] = 2f + r.nextFloat() * 3f;
                        rot[i] = (r.nextFloat() - 0.5f) * 50f;
                        break;
                    }
                }
            }
            for (int i = 0; i < COUNT; i++) {
                if (kind[i] < 0) continue;
                y[i] += vy[i] * dt;
                if (y[i] > h + 40 * dp) {
                    kind[i] = -1;
                    continue;
                }
                float px = x[i] + sway[i] * (float) Math.sin(time * 1.6f + phase[i]);
                float sx = (float) Math.cos(time * flip[i] + phase[i]);   // turning over
                c.save();
                c.translate(px, y[i]);
                c.rotate(rot[i] + 18f * (float) Math.sin(time * 1.6f + phase[i]));
                c.scale(Math.abs(sx) < 0.08f ? 0.08f : sx, 1f);
                if (kind[i] == 0) {
                    float rr = 7.5f * dp;
                    p.setColor(0xFFD4A017);
                    c.drawCircle(0, 0, rr, p);
                    p.setColor(0xFFF4CF4A);
                    c.drawCircle(0, 0, rr * 0.78f, p);
                    text.setColor(0xFFB8860B);
                    text.setTextSize(9 * dp);
                    c.drawText("€", 0, 3.2f * dp, text);
                } else {
                    int col = NOTE_COLORS[kind[i] - 1];
                    float hw = 19 * dp, hh = 9.5f * dp;
                    rect.set(-hw, -hh, hw, hh);
                    p.setColor(col);
                    c.drawRoundRect(rect, 1.5f * dp, 1.5f * dp, p);
                    p.setColor(0x55FFFFFF);
                    rect.set(-hw + 2.5f * dp, -hh + 2.5f * dp, hw - 2.5f * dp, hh - 2.5f * dp);
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(0.9f * dp);
                    c.drawRoundRect(rect, 1f * dp, 1f * dp, p);
                    p.setStyle(Paint.Style.FILL);
                    p.setColor(0x44FFFFFF);
                    c.drawCircle(-hw * 0.45f, 0, hh * 0.55f, p);
                    text.setColor(0xEEFFFFFF);
                    text.setTextSize(8.5f * dp);
                    c.drawText(NOTE_VALUES[kind[i] - 1] + "€", hw * 0.3f, 3 * dp, text);
                }
                c.restore();
            }
        }
    }

    /**
     * Christmas garland hanging in swags along the top: fir needles in two greens, small coloured
     * lights in it that change pattern, red and gold baubles at the low points, red bows where the
     * swags meet. Geometry is built once per size; a frame is a few batched line draws.
     */
    static final class GarlandView extends Anim {
        private static final int[] LIGHTS = {0xFFFF3B30, 0xFFFFCC00, 0xFF34C759, 0xFF0A84FF, 0xFFFF6FB5};
        private static final int[] BAUBLES = {0xFFD62828, 0xFFE9B949, 0xFFC0C6D0, 0xFF1F7A4D};
        private final Paint dark = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint light = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint halo = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RadialGradient[] glows = new RadialGradient[LIGHTS.length];
        private final Path bow = new Path();
        private float[] needlesDark = new float[0], needlesLight = new float[0];
        private android.graphics.Bitmap still;   // needles and bows, drawn once per size
        private float[] lx = new float[0], ly = new float[0];
        private float[] bx = new float[0], by = new float[0], bLen = new float[0];
        private float[] kx = new float[0], ky = new float[0];
        private float time;

        GarlandView(Context c) {
            super(c);
            dark.setColor(0xFF1B5E20);
            dark.setStrokeWidth(1.6f * dp);
            dark.setStrokeCap(Paint.Cap.ROUND);
            light.setColor(0xFF43A047);
            light.setStrokeWidth(1.2f * dp);
            light.setStrokeCap(Paint.Cap.ROUND);
            for (int i = 0; i < LIGHTS.length; i++) {
                glows[i] = new RadialGradient(0, 0, 11 * dp, (LIGHTS[i] & 0xFFFFFF) | 0xAA000000,
                        LIGHTS[i] & 0xFFFFFF, Shader.TileMode.CLAMP);
            }
        }

        @Override
        protected void onSizeChanged(int w, int h, int ow, int oh) {
            Random r = new Random(11);
            int swags = Math.max(1, Math.round(w / (230 * dp)));
            float width = (float) w / swags, sag = 20 * dp, top = 4 * dp;
            int samples = Math.max(40, Math.round(width / (2.2f * dp)));
            List<Float> dk = new ArrayList<Float>(), lt = new ArrayList<Float>();
            List<Float> lxs = new ArrayList<Float>(), lys = new ArrayList<Float>();
            bx = new float[swags];
            by = new float[swags];
            bLen = new float[swags];
            kx = new float[swags + 1];
            ky = new float[swags + 1];
            for (int s = 0; s < swags; s++) {
                float x0 = s * width;
                kx[s] = x0;
                ky[s] = top;
                for (int i = 0; i <= samples; i++) {
                    float t = i / (float) samples;
                    float x = x0 + width * t, y = top + sag * 4f * t * (1 - t);
                    // Tufts of needles around the rope, thicker at the bottom of the swag.
                    int n = 3;
                    for (int k = 0; k < n; k++) {
                        double a = r.nextFloat() * Math.PI * 2;
                        float len = (5f + r.nextFloat() * 5f) * dp;
                        float ox = (r.nextFloat() - 0.5f) * 4 * dp, oy = (r.nextFloat() - 0.5f) * 4 * dp;
                        List<Float> dst = r.nextInt(3) == 0 ? lt : dk;
                        dst.add(x + ox);
                        dst.add(y + oy);
                        dst.add(x + ox + (float) Math.cos(a) * len);
                        dst.add(y + oy + (float) Math.sin(a) * len * 0.8f);
                    }
                    if (i % 24 == 10) {
                        lxs.add(x + (r.nextFloat() - 0.5f) * 6 * dp);
                        lys.add(y + (r.nextFloat() - 0.2f) * 6 * dp);
                    }
                }
                bx[s] = x0 + width * 0.5f;
                by[s] = top + sag + 4 * dp;
                bLen[s] = (8 + r.nextFloat() * 10) * dp;
            }
            kx[swags] = w;
            ky[swags] = top;
            needlesDark = toArray(dk);
            needlesLight = toArray(lt);
            lx = toArray(lxs);
            ly = toArray(lys);
            bow.reset();
            bow.moveTo(0, 0);
            bow.cubicTo(-9 * dp, -7 * dp, -11 * dp, 5 * dp, 0, 0);
            bow.cubicTo(9 * dp, -7 * dp, 11 * dp, 5 * dp, 0, 0);
            bow.close();
            buildStill(w, h);
        }

        private void buildStill(int w, int h) {
            if (still != null) still.recycle();
            try {
                still = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888);
            } catch (Throwable t) {
                still = null;
                return;
            }
            Canvas c = new Canvas(still);
            c.drawLines(needlesDark, dark);
            c.drawLines(needlesLight, light);
            for (int k = 0; k < kx.length; k++) {
                c.save();
                c.translate(kx[k], ky[k] + 3 * dp);
                p.setColor(0xFFC62828);
                c.drawPath(bow, p);
                p.setColor(0xFF8E1B1B);
                c.drawCircle(0, 0, 2.4f * dp, p);
                c.drawLine(0, 0, -4 * dp, 10 * dp, p);
                c.drawLine(0, 0, 4 * dp, 10 * dp, p);
                c.restore();
            }
        }

        @Override
        protected void onDetachedFromWindow() {
            super.onDetachedFromWindow();
            if (still != null) {
                still.recycle();
                still = null;
            }
        }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            if (still == null && getWidth() > 0 && needlesDark.length > 0) buildStill(getWidth(), getHeight());
        }

        private static float[] toArray(List<Float> l) {
            float[] a = new float[l.size()];
            for (int i = 0; i < a.length; i++) a[i] = l.get(i);
            return a;
        }

        private float level(int mode, int i) {
            switch (mode) {
                case 1: return (i + (int) (time * 5f)) % 3 == 0 ? 1f : 0.2f;                 // chase
                case 2: return ((i % 2 == 0) == (((int) (time * 1.4f)) % 2 == 0)) ? 1f : 0.15f;  // alternate
                case 3: return 0.25f + 0.75f * (0.5f + 0.5f * (float) Math.sin(time * 2f)); // breathe
                default: return 0.55f + 0.45f * (float) Math.sin(time * 2.6f + i * 2.1f);  // twinkle
            }
        }

        @Override
        long frameMs() {
            return 50;
        }

        @Override
        void frame(Canvas c, float dt, int w, int h) {
            time += dt;
            if (still != null) c.drawBitmap(still, 0, 0, null);
            // Baubles on a thin thread at the bottom of each swag.
            for (int s = 0; s < bx.length; s++) {
                float sway = (float) Math.sin(time * 1.2f + s) * 3 * dp;
                float cx = bx[s] + sway, cy = by[s] + bLen[s];
                p.setColor(0x99D4AF37);
                p.setStrokeWidth(0.8f * dp);
                c.drawLine(bx[s], by[s], cx, cy, p);
                int col = BAUBLES[s % BAUBLES.length];
                p.setColor(0xFFB8860B);
                c.drawRect(cx - 2 * dp, cy - 1 * dp, cx + 2 * dp, cy + 2 * dp, p);
                p.setColor(col);
                c.drawCircle(cx, cy + 7 * dp, 7 * dp, p);
                p.setColor(0x66FFFFFF);
                c.drawCircle(cx - 2.4f * dp, cy + 4.6f * dp, 2 * dp, p);
            }
            // Lights tucked into the garland.
            int mode = ((int) (time / 8f)) % 4;
            for (int i = 0; i < lx.length; i++) {
                int ci = i % LIGHTS.length;
                float b = level(mode, i);
                c.save();
                c.translate(lx[i], ly[i]);
                halo.setShader(glows[ci]);
                halo.setAlpha(Math.round(230 * b));
                c.drawCircle(0, 0, 11 * dp, halo);
                p.setColor(LIGHTS[ci]);
                p.setAlpha(Math.round(120 + 135 * b));
                c.drawCircle(0, 0, 2.6f * dp, p);
                c.restore();
            }
        }
    }

    // ============================================================================ Lights

    static final int[] XMAS_COLORS = {0xFFFF3B30, 0xFFFFCC00, 0xFF34C759, 0xFF0A84FF, 0xFFFF6FB5, 0xFFFFF1D6};
    static final int[] GOLD_COLORS = {0xFFFFD60A, 0xFFF5F5F7, 0xFFFFB340, 0xFFE5C07B};

    /**
     * A string of lights hanging along the top edge. It changes pattern every few seconds: twinkle,
     * chase, alternate, all breathing together, random sparkle, colour wave.
     */
    static final class LightsView extends Anim {
        private static final int PER_SWAG = 4, MODES = 6;
        private static final float MODE_SECONDS = 9f;

        private final int[] colors;
        private final Paint wire = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint socket = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint bulb = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint shine = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint halo = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RadialGradient[] glows;
        private final Path wirePath = new Path();
        private final Path bulbPath = new Path();
        private final Random r = new Random();
        private float[] bx = new float[0], by = new float[0], spark = new float[0];
        private float time;

        @Override
        long frameMs() {
            return 50;
        }

        LightsView(Context c, int[] colors) {
            super(c);
            this.colors = colors;
            glows = new RadialGradient[colors.length];
            wire.setStyle(Paint.Style.STROKE);
            wire.setStrokeWidth(1.6f * dp);
            wire.setColor(0xFF2B4A38);
            socket.setColor(0xFF1E2A24);
            shine.setColor(0x88FFFFFF);
            for (int i = 0; i < colors.length; i++) {
                glows[i] = new RadialGradient(0, 0, 20 * dp, (colors[i] & 0xFFFFFF) | 0x99000000,
                        colors[i] & 0xFFFFFF, Shader.TileMode.CLAMP);
            }
            // C9-style bulb: rounded at the bottom, narrowing to the socket.
            bulbPath.moveTo(-3.2f * dp, 0);
            bulbPath.cubicTo(-6.5f * dp, 4 * dp, -5.5f * dp, 12 * dp, 0, 13.5f * dp);
            bulbPath.cubicTo(5.5f * dp, 12 * dp, 6.5f * dp, 4 * dp, 3.2f * dp, 0);
            bulbPath.close();
        }

        @Override
        protected void onSizeChanged(int w, int h, int ow, int oh) {
            int swags = Math.max(1, Math.round(w / (170 * dp)));
            float width = (float) w / swags, sag = 15 * dp, top = 2 * dp;
            bx = new float[swags * PER_SWAG];
            by = new float[swags * PER_SWAG];
            spark = new float[swags * PER_SWAG];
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

        /** Brightness 0..1 of bulb i in pattern mode m. */
        private float level(int m, int i, float dt) {
            switch (m) {
                case 1: { // chase: one in three lit, running along
                    int step = (int) (time * 6f);
                    return (i + step) % 3 == 0 ? 1f : 0.15f;
                }
                case 2: { // alternate halves
                    boolean on = ((int) (time * 1.5f)) % 2 == 0;
                    return (i % 2 == 0) == on ? 1f : 0.12f;
                }
                case 3: // all breathing together
                    return 0.2f + 0.8f * (0.5f + 0.5f * (float) Math.sin(time * 2.2f));
                case 4: { // random sparkle over a dim string
                    if (r.nextFloat() < dt * 1.2f) spark[i] = 1f;
                    spark[i] = Math.max(0f, spark[i] - dt * 2.2f);
                    return 0.25f + 0.75f * spark[i];
                }
                case 5: // wave running along the string
                    return 0.2f + 0.8f * (0.5f + 0.5f * (float) Math.sin(time * 4f - i * 0.55f));
                default: // gentle twinkle
                    return 0.6f + 0.4f * (float) Math.sin(time * 2.4f + i * 1.9f);
            }
        }

        @Override
        void frame(Canvas c, float dt, int w, int h) {
            time += dt;
            int mode = ((int) (time / MODE_SECONDS)) % MODES;
            c.drawPath(wirePath, wire);
            for (int i = 0; i < bx.length; i++) {
                int ci = mode == 5 ? ((i + (int) (time * 2f)) % colors.length) : i % colors.length;
                float b = level(mode, i, dt);
                c.save();
                c.translate(bx[i], by[i]);
                c.rotate((float) Math.sin(time * 1.3f + i) * 4f);    // swinging a little
                c.drawRect(-2.5f * dp, 0, 2.5f * dp, 5 * dp, socket);
                c.translate(0, 5 * dp);
                halo.setShader(glows[ci]);
                halo.setAlpha(Math.round(255 * b));
                c.drawCircle(0, 7 * dp, 20 * dp, halo);
                bulb.setColor(colors[ci]);
                bulb.setAlpha(Math.round(110 + 145 * b));
                c.drawPath(bulbPath, bulb);
                shine.setAlpha(Math.round(140 * b));
                c.drawCircle(-1.8f * dp, 5 * dp, 1.3f * dp, shine);
                c.restore();
            }
        }
    }
}
