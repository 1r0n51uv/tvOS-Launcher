package com.techgenius.tvoslauncher;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.media.tv.TvInputInfo;
import android.media.tv.TvInputManager;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The devices plugged into the TV's inputs, shown as quick picks on Home (the Sources card).
 * A device counts as on while its input is CONNECTED; standby and unplugged both read as off.
 *
 * The list is set in Settings (Home screen widgets → Sources) and saved in the "sources"
 * preferences as JSON. Each source has a name, an input and a picture:
 * - input: a TV input id, or "hdmi:N" for the TV's N-th HDMI port (what the defaults use);
 * - picture: "asset:sources/x.jpg" (built in), "file:x.jpg" (a file the user copied to
 *   Android/data/&lt;package&gt;/files/sources/) or "" (a tile drawn with the source's name).
 */
final class Sources {

    static final int MAX = 4;

    /** Built-in pictures: label, path in assets. */
    static final String[][] BUILT_IN = {
            {"Nintendo Switch", "sources/switch.webp"},
            {"PlayStation 5", "sources/ps5.jpg"},
            {"PC Windows", "sources/pc.jpg"}};

    /** What a fresh install shows: the three devices of the fork's first TV. */
    private static final String[][] DEFAULTS = {
            {"Switch", "hdmi:1", "asset:sources/switch.webp"},
            {"PS5", "hdmi:2", "asset:sources/ps5.jpg"},
            {"PC", "hdmi:3", "asset:sources/pc.jpg"}};

    static final class Source {
        String label, input, picture;

        Source(String label, String input, String picture) {
            this.label = label == null ? "" : label;
            this.input = input == null ? "" : input;
            this.picture = picture == null ? "" : picture;
        }
    }

    static final ColorMatrixColorFilter GRAYSCALE;

    static {
        ColorMatrix m = new ColorMatrix();
        m.setSaturation(0f);
        GRAYSCALE = new ColorMatrixColorFilter(m);
    }

    private static final Map<String, Bitmap> PICTURES = new HashMap<>();
    private static List<Source> cache;

    private Sources() {
    }

    // ------------------------------------------------------------------ list

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("sources", Context.MODE_PRIVATE);
    }

    static synchronized List<Source> list(Context c) {
        if (cache != null) return cache;
        List<Source> out = new ArrayList<>();
        String json = prefs(c).getString("list", null);
        if (json != null) {
            try {
                JSONArray a = new JSONArray(json);
                for (int i = 0; i < a.length() && out.size() < MAX; i++) {
                    JSONObject o = a.getJSONObject(i);
                    out.add(new Source(o.optString("label"), o.optString("input"), o.optString("picture")));
                }
            } catch (Exception e) {
                out.clear();
                json = null;
            }
        }
        if (json == null) {
            for (String[] d : DEFAULTS) out.add(new Source(d[0], d[1], d[2]));
        }
        cache = out;
        return out;
    }

    static synchronized void save(Context c, List<Source> sources) {
        JSONArray a = new JSONArray();
        try {
            for (Source s : sources) {
                JSONObject o = new JSONObject();
                o.put("label", s.label);
                o.put("input", s.input);
                o.put("picture", s.picture);
                a.put(o);
            }
        } catch (Exception ignored) {
            // JSONObject.put only throws on NaN numbers
        }
        prefs(c).edit().putString("list", a.toString()).apply();
        cache = new ArrayList<>(sources);
    }

    static synchronized void reset(Context c) {
        prefs(c).edit().remove("list").apply();
        cache = null;
    }

    static int count(Context c) {
        return list(c).size();
    }

    static Source get(Context c, int i) {
        List<Source> l = list(c);
        return i >= 0 && i < l.size() ? l.get(i) : new Source("", "", "");
    }

    static String label(Context c, int i) {
        return get(c, i).label;
    }

    // ------------------------------------------------------------------ inputs

    static TvInputManager manager(Context c) {
        try {
            return (TvInputManager) c.getSystemService(Context.TV_INPUT_SERVICE);
        } catch (Exception e) {
            return null;
        }
    }

    /** The TV's own HDMI inputs, in the order of their labels (HDMI 1, HDMI 2, ...). */
    private static List<TvInputInfo> hdmiInputs(Context c) {
        List<TvInputInfo> out = new ArrayList<>();
        TvInputManager tm = manager(c);
        if (tm == null) return out;
        try {
            for (TvInputInfo i : tm.getTvInputList()) {
                if (i.getType() == TvInputInfo.TYPE_HDMI && i.getParentId() == null && !i.isHidden(c)
                        && i.getId().contains("/HW")) {
                    out.add(i);
                }
            }
        } catch (Exception ignored) {
            // no input service
        }
        java.util.Collections.sort(out, (a, b) -> infoLabel(c, a).compareToIgnoreCase(infoLabel(c, b)));
        return out;
    }

    private static String infoLabel(Context c, TvInputInfo i) {
        CharSequence l = i.loadLabel(c);
        return l != null ? l.toString() : i.getId();
    }

    /** The TV inputs a source can point at (HDMI, AV, antenna...), with their names in the TV's menu. */
    static List<Inputs.Input> choosableInputs(Context c) {
        List<Inputs.Input> out = new ArrayList<>();
        for (Inputs.Input in : Inputs.listAllForSettings(c)) {
            if (!in.usb && in.id != null && !in.id.startsWith("fallback:")) out.add(in);
        }
        return out;
    }

    /** The input id of a source, or null when the TV has no such input. */
    static String inputId(Context c, int device) {
        String input = get(c, device).input;
        if (input.startsWith("hdmi:")) {
            int port;
            try {
                port = Integer.parseInt(input.substring(5));
            } catch (NumberFormatException e) {
                return null;
            }
            List<TvInputInfo> hdmi = hdmiInputs(c);
            return port >= 1 && port <= hdmi.size() ? hdmi.get(port - 1).getId() : null;
        }
        return input.isEmpty() ? null : input;
    }

    private static Inputs.Input findInput(Context c, String id) {
        if (id == null) return null;
        for (Inputs.Input in : Inputs.listAllForSettings(c)) {
            if (id.equals(in.id)) return in;
        }
        return null;
    }

    /** True when the TV has inputs at all (a box like a Mi Box has none). */
    static boolean available(Context c) {
        return !choosableInputs(c).isEmpty();
    }

    static boolean isOn(Context c, int device) {
        String id = inputId(c, device);
        TvInputManager tm = manager(c);
        if (id == null || tm == null) return false;
        try {
            return tm.getInputState(id) == TvInputManager.INPUT_STATE_CONNECTED;
        } catch (Exception e) {
            return false;
        }
    }

    /** Switches the TV to a source's input, as the remote's Input button does. */
    static boolean open(Context c, int device) {
        Inputs.Input in = findInput(c, inputId(c, device));
        if (in == null) return false;
        in.label = label(c, device);
        return Inputs.open(c, in);
    }

    /** The input's name as the TV shows it ("HDMI 2", "AV"), or a note when it is missing. */
    static String portLabel(Context c, int device) {
        String input = get(c, device).input;
        Inputs.Input in = findInput(c, inputId(c, device));
        if (in != null) return in.origLabel != null && !in.origLabel.isEmpty() ? in.origLabel : in.label;
        if (input.startsWith("hdmi:")) return "HDMI " + input.substring(5);
        return I18n.s(c, "No input", "Giriş yok");
    }

    // ------------------------------------------------------------------ pictures

    /** Folder for the user's own pictures: Android/data/<package>/files/sources. */
    static File userPictureDir(Context c) {
        File base = c.getExternalFilesDir(null);
        return base == null ? null : new File(base, "sources");
    }

    /** JPG, PNG and WebP files in the user's folder, by name. */
    static List<String> userPictures(Context c) {
        List<String> out = new ArrayList<>();
        File dir = userPictureDir(c);
        if (dir == null) return out;
        if (!dir.isDirectory()) dir.mkdirs();
        String[] names = dir.list();
        if (names == null) return out;
        Arrays.sort(names, String.CASE_INSENSITIVE_ORDER);
        for (String n : names) {
            String l = n.toLowerCase(java.util.Locale.ROOT);
            if (l.endsWith(".jpg") || l.endsWith(".jpeg") || l.endsWith(".png") || l.endsWith(".webp")) out.add(n);
        }
        return out;
    }

    /** A short name for a picture setting, for Settings. */
    static String pictureName(Context c, String picture) {
        if (picture == null || picture.isEmpty()) return I18n.s(c, "Name only", "Yalnızca ad");
        if (picture.startsWith("asset:")) {
            for (String[] b : BUILT_IN) if (picture.equals("asset:" + b[1])) return b[0];
        }
        if (picture.startsWith("file:")) return picture.substring(5);
        return picture;
    }

    static synchronized Bitmap picture(Context c, int device) {
        Source s = get(c, device);
        String key = s.picture.isEmpty() ? "name:" + s.label : s.picture;
        Bitmap b = PICTURES.get(key);
        if (b != null && !b.isRecycled()) return b;
        b = s.picture.isEmpty() ? null : decode(c, s.picture);
        if (b == null) b = nameTile(s.label);
        if (b != null) PICTURES.put(key, b);
        return b;
    }

    private static InputStream openPicture(Context c, String picture) throws Exception {
        if (picture.startsWith("asset:")) return c.getAssets().open(picture.substring(6));
        if (picture.startsWith("file:")) {
            File dir = userPictureDir(c);
            String name = new File(picture.substring(5)).getName();
            if (dir == null) throw new java.io.FileNotFoundException(name);
            return new FileInputStream(new File(dir, name));
        }
        throw new java.io.FileNotFoundException(picture);
    }

    private static Bitmap decode(Context c, String picture) {
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            try (InputStream in = openPicture(c, picture)) {
                BitmapFactory.decodeStream(in, null, o);
            }
            o.inJustDecodeBounds = false;
            // Tiles are at most ~400 px wide: decode big pictures at a fraction.
            o.inSampleSize = 1;
            while (o.outWidth / (o.inSampleSize * 2) >= 480) o.inSampleSize *= 2;
            o.inPreferredConfig = Bitmap.Config.RGB_565;
            try (InputStream in = openPicture(c, picture)) {
                return BitmapFactory.decodeStream(in, null, o);
            }
        } catch (Exception e) {
            return null;
        }
    }

    /** A dark tile with the source's name, for sources without a picture. */
    private static Bitmap nameTile(String label) {
        int w = 480, h = 270;
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(b);
        Paint bg = new Paint();
        bg.setShader(new LinearGradient(0, 0, w, h, 0xFF3A3F4B, 0xFF16181D, Shader.TileMode.CLAMP));
        cv.drawRect(0, 0, w, h, bg);
        String text = label == null || label.trim().isEmpty() ? "?" : label.trim();
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(0xFFFFFFFF);
        p.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD));
        float size = 96f;
        p.setTextSize(size);
        while (p.measureText(text) > w * 0.84f && size > 28f) {
            size -= 4f;
            p.setTextSize(size);
        }
        Paint.FontMetrics fm = p.getFontMetrics();
        float x = (w - p.measureText(text)) / 2f;
        float y = h / 2f - (fm.ascent + fm.descent) / 2f;
        cv.drawText(text, x, y, p);
        return b;
    }

    /** Drops decoded pictures, after the list or a user picture changed. */
    static synchronized void clearPictures() {
        PICTURES.clear();
    }
}
