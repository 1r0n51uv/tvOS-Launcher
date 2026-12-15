package com.techgenius.tvoslauncher;

import android.content.Context;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.os.Handler;
import android.os.Looper;

import java.util.Random;

/**
 * Fork: soft background music on Home, chosen by the seasonal theme: Jingle Bells for Christmas,
 * Auld Lang Syne for New Year (both public domain), an original music-box tune otherwise.
 * Synthesised on the device (bell-like partials, a soft bass, sleigh bells at Christmas), so no
 * audio files ship with the app. Plays in a loop only while Home is in front.
 */
final class ThemeMusic {

    static final String PREF_VOLUME = "theme_music_volume";   // 0 off, 1 low, 2 medium, 3 high
    private static final int RATE = 22050;

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static AudioTrack track;
    private static String trackSong;
    private static int generation;
    private static String cachedSong;
    private static short[] cachedPcm;

    private ThemeMusic() {
    }

    static int volumeLevel(Context c) {
        return c.getSharedPreferences("settings", Context.MODE_PRIVATE).getInt(PREF_VOLUME, 1);
    }

    static String songFor(Context c) {
        String theme = Themes.active(c);
        if (Themes.CHRISTMAS.equals(theme)) return "christmas";
        if (Themes.NEW_YEAR.equals(theme)) return "newyear";
        return "default";
    }

    /** Starts (or resumes) the right song at the chosen volume; stops it when music is off. */
    static synchronized void start(Context c) {
        final int level = volumeLevel(c);
        if (level <= 0) {
            stop();
            return;
        }
        final float vol = level == 1 ? 0.18f : level == 2 ? 0.35f : 0.6f;
        final String song = songFor(c);
        if (track != null && song.equals(trackSong)) {
            try {
                setVolume(track, vol);
                if (track.getPlayState() != AudioTrack.PLAYSTATE_PLAYING) track.play();
                return;
            } catch (Throwable t) {
                release();
            }
        }
        release();
        final int gen = ++generation;
        new Thread(() -> {
            final short[] pcm = pcmFor(song);
            MAIN.post(() -> {
                synchronized (ThemeMusic.class) {
                    if (gen != generation) return;
                    try {
                        AudioTrack t = new AudioTrack(AudioManager.STREAM_MUSIC, RATE, AudioFormat.CHANNEL_OUT_MONO,
                                AudioFormat.ENCODING_PCM_16BIT, pcm.length * 2, AudioTrack.MODE_STATIC);
                        t.write(pcm, 0, pcm.length);
                        t.setLoopPoints(0, pcm.length, -1);
                        setVolume(t, vol);
                        t.play();
                        track = t;
                        trackSong = song;
                    } catch (Throwable ignored) {
                        release();
                    }
                }
            });
        }, "theme-music").start();
    }

    /** Pauses while another app (or the screen saver) is in front. */
    static synchronized void pause() {
        generation++;
        if (track != null) {
            try {
                track.pause();
            } catch (Throwable t) {
                release();
            }
        }
    }

    static synchronized void stop() {
        generation++;
        release();
    }

    private static void release() {
        if (track != null) {
            try {
                track.stop();
            } catch (Throwable ignored) {
            }
            track.release();
            track = null;
            trackSong = null;
        }
    }

    @SuppressWarnings("deprecation")
    private static void setVolume(AudioTrack t, float v) {
        t.setStereoVolume(v, v);
    }

    private static synchronized short[] pcmFor(String song) {
        if (song.equals(cachedSong) && cachedPcm != null) return cachedPcm;
        short[] pcm;
        switch (song) {
            case "christmas": pcm = jingleBells(); break;
            case "newyear": pcm = auldLangSyne(); break;
            default: pcm = musicBox(); break;
        }
        cachedSong = song;
        cachedPcm = pcm;
        return pcm;
    }

    // ------------------------------------------------------------------ synthesis

    /** Note names to MIDI numbers: "C5", "F#4", "Bb3"; "-" is a rest. */
    private static int midi(String n) {
        if (n.equals("-")) return -1;
        int base;
        switch (n.charAt(0)) {
            case 'C': base = 0; break;
            case 'D': base = 2; break;
            case 'E': base = 4; break;
            case 'F': base = 5; break;
            case 'G': base = 7; break;
            case 'A': base = 9; break;
            default: base = 11; break;
        }
        int i = 1;
        if (n.charAt(1) == '#') { base++; i++; } else if (n.charAt(1) == 'b') { base--; i++; }
        int oct = Integer.parseInt(n.substring(i));
        return 12 * (oct + 1) + base;
    }

    private static double freq(int midi) {
        return 440.0 * Math.pow(2, (midi - 69) / 12.0);
    }

    private static final class Mix {
        final float[] buf;
        final double beat;

        Mix(double beats, double beatSec) {
            beat = beatSec;
            buf = new float[(int) Math.ceil((beats + 2) * beatSec * RATE)];
        }

        /** Music-box / bell: a few partials (one slightly inharmonic) with an exponential decay. */
        void bell(int midi, double atBeat, double lenBeats, float amp) {
            if (midi < 0) return;
            double f = freq(midi);
            int start = (int) (atBeat * beat * RATE);
            int len = (int) (Math.min(lenBeats * beat + 1.2, 3.0) * RATE);
            for (int i = 0; i < len && start + i < buf.length; i++) {
                double t = i / (double) RATE;
                double env = Math.min(1.0, t / 0.004) * Math.exp(-t * 2.6);
                double v = Math.sin(2 * Math.PI * f * t)
                        + 0.35 * Math.sin(2 * Math.PI * f * 2 * t) * Math.exp(-t * 3)
                        + 0.12 * Math.sin(2 * Math.PI * f * 3 * t) * Math.exp(-t * 5)
                        + 0.06 * Math.sin(2 * Math.PI * f * 4.17 * t) * Math.exp(-t * 7);
                buf[start + i] += (float) (v * env * amp);
            }
        }

        /** Soft round bass. */
        void bass(int midi, double atBeat, double lenBeats, float amp) {
            if (midi < 0) return;
            double f = freq(midi);
            int start = (int) (atBeat * beat * RATE);
            int len = (int) ((lenBeats * beat + 0.3) * RATE);
            double rel = lenBeats * beat;
            for (int i = 0; i < len && start + i < buf.length; i++) {
                double t = i / (double) RATE;
                double env = Math.min(1.0, t / 0.02) * Math.exp(-t * 1.6) * (t > rel ? Math.exp(-(t - rel) * 18) : 1);
                double v = Math.sin(2 * Math.PI * f * t) + 0.2 * Math.sin(2 * Math.PI * f * 2 * t);
                buf[start + i] += (float) (v * env * amp);
            }
        }

        /** Sleigh bells: short bursts of bright noise. */
        void jingle(double atBeat, float amp, Random r) {
            int start = (int) (atBeat * beat * RATE);
            int len = (int) (0.18 * RATE);
            double prev = 0;
            for (int i = 0; i < len && start + i < buf.length; i++) {
                double t = i / (double) RATE;
                double noise = r.nextDouble() * 2 - 1;
                double hp = noise - prev;   // crude high-pass: keeps the shimmer
                prev = noise;
                double ring = Math.sin(2 * Math.PI * 5200 * t) * 0.4 + Math.sin(2 * Math.PI * 7400 * t) * 0.3;
                double env = Math.exp(-t * 28);
                buf[start + i] += (float) ((hp * 0.6 + ring) * env * amp);
            }
        }

        /** Normalises to 16 bit with a short fade at the loop seam. */
        short[] pcm() {
            float peak = 0.001f;
            for (float v : buf) peak = Math.max(peak, Math.abs(v));
            short[] out = new short[buf.length];
            int fade = RATE / 20;
            for (int i = 0; i < buf.length; i++) {
                float g = 1f;
                if (i < fade) g = i / (float) fade;
                else if (i > buf.length - fade) g = (buf.length - i) / (float) fade;
                out[i] = (short) (buf[i] / peak * 0.85f * g * 32767);
            }
            return out;
        }
    }

    /** Melody as "note:beats" tokens, placed one after another from beat 0. */
    private static double melody(Mix m, String notes, float amp) {
        double at = 0;
        for (String tok : notes.trim().split("\\s+")) {
            String[] p = tok.split(":");
            double len = Double.parseDouble(p[1]);
            m.bell(midi(p[0]), at, len, amp);
            at += len;
        }
        return at;
    }

    /** One chord root per bar of 4 beats: bass on beats 1 and 3, a soft fifth on 3. */
    private static void bassLine(Mix m, String roots, double fromBeat) {
        double at = fromBeat;
        for (String root : roots.trim().split("\\s+")) {
            int r = midi(root);
            m.bass(r, at, 1.8, 0.55f);
            m.bass(r + 7, at + 2, 1.8, 0.4f);
            at += 4;
        }
    }

    private static short[] jingleBells() {
        String verse = "E5:1 E5:1 E5:2 E5:1 E5:1 E5:2 E5:1 G5:1 C5:1.5 D5:0.5 E5:4 "
                + "F5:1 F5:1 F5:1.5 F5:0.5 F5:1 E5:1 E5:1 E5:0.5 E5:0.5 E5:1 D5:1 D5:1 E5:1 D5:2 G5:2 "
                + "E5:1 E5:1 E5:2 E5:1 E5:1 E5:2 E5:1 G5:1 C5:1.5 D5:0.5 E5:4 "
                + "F5:1 F5:1 F5:1.5 F5:0.5 F5:1 E5:1 E5:1 E5:0.5 E5:0.5 G5:1 G5:1 F5:1 D5:1 C5:4";
        Mix m = new Mix(64, 0.34);
        double beats = melody(m, verse, 0.6f);
        bassLine(m, "C3 C3 C3 C3 F2 C3 G2 G2 C3 C3 C3 C3 F2 C3 G2 C3", 0);
        Random r = new Random(3);
        for (double b = 1; b < beats; b += 2) m.jingle(b, 0.22f, r);
        return m.pcm();
    }

    private static short[] auldLangSyne() {
        String tune = "G4:1 C5:1.5 C5:0.5 C5:1 E5:1 D5:1.5 C5:0.5 D5:1 E5:0.5 D5:0.5 C5:1.5 C5:0.5 E5:1 G5:1 A5:3 "
                + "A5:1 G5:1.5 E5:0.5 E5:1 C5:1 D5:1.5 C5:0.5 D5:1 E5:0.5 D5:0.5 C5:1.5 A4:0.5 A4:1 G4:1 C5:3 "
                + "A5:1 G5:1.5 E5:0.5 E5:1 C5:1 D5:1.5 C5:0.5 D5:1 A5:1 G5:1.5 E5:0.5 E5:1 G5:1 A5:3 "
                + "C6:1 G5:1.5 E5:0.5 E5:1 C5:1 D5:1.5 C5:0.5 D5:1 E5:0.5 D5:0.5 C5:1.5 A4:0.5 A4:1 G4:1 C5:4";
        Mix m = new Mix(68, 0.52);
        melody(m, tune, 0.6f);
        // The pickup makes bars start on beat 1.
        bassLine(m, "C3 G2 C3 F2 C3 G2 F2 C3 F2 G2 C3 F2 C3 G2 F2 C3 C3", 1);
        return m.pcm();
    }

    /** Original: a calm music-box tune over C - Am - F - G. */
    private static short[] musicBox() {
        String tune = "E5:1 G5:1 C6:1 G5:1 E5:2 D5:1 C5:1 "
                + "C5:1 E5:1 A5:1 E5:1 C5:2 B4:1 A4:1 "
                + "A4:1 C5:1 F5:1 C5:1 A5:2 G5:1 F5:1 "
                + "D5:1 G5:1 B5:1 G5:1 D5:2 E5:1 F5:1 "
                + "E5:1 G5:1 C6:1 E6:1 D6:2 C6:1 G5:1 "
                + "A5:1 E5:1 C5:1 E5:1 A5:2 G5:1 E5:1 "
                + "F5:1 A5:1 C6:1 A5:1 G5:1 F5:1 E5:1 D5:1 "
                + "G4:1 B4:1 D5:1 F5:1 C5:4";
        Mix m = new Mix(64, 0.46);
        melody(m, tune, 0.55f);
        bassLine(m, "C3 A2 F2 G2 C3 A2 F2 G2 C3 A2 F2 G2 C3 A2 F2 C3", 0);
        return m.pcm();
    }
}
