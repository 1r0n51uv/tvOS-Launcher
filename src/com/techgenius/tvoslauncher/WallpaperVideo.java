package com.techgenius.tvoslauncher;

import android.content.Context;
import android.graphics.Matrix;
import android.graphics.SurfaceTexture;
import android.media.MediaPlayer;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;

import java.io.File;

/**
 * Fork: the animated Reddit wallpaper, a looping muted video behind Home. A TextureView that sits
 * under the clock and the dock; the still first frame stays the glass backdrop, so the glass does not
 * have to follow the video. Only plays while Home is in front.
 */
final class WallpaperVideo extends TextureView implements TextureView.SurfaceTextureListener {

    private MediaPlayer player;
    private Surface surface;
    private File file;
    private boolean wantPlay;
    private int vw, vh;
    private boolean rendering;

    WallpaperVideo(Context c) {
        super(c);
        setSurfaceTextureListener(this);
        setOpaque(true);
        setFocusable(false);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        // Never INVISIBLE/GONE: a TextureView that is not drawn never gets its surface. Nearly
        // transparent until the first frame is on screen.
        setAlpha(0.01f);
    }

    /** Called when the video starts or stops showing, so Home can stop painting the still behind it. */
    Runnable onStateChange;

    boolean isRendering() {
        return rendering;
    }

    private void hide() {
        boolean was = rendering;
        rendering = false;
        setAlpha(0.01f);
        if (was && onStateChange != null) onStateChange.run();
    }

    /** What to play: a file, or null for none. Starts only when {@link #resume()} has been called. */
    void setSource(File f) {
        boolean same = f != null && file != null && f.equals(file) && f.lastModified() == lastMod;
        file = f;
        lastMod = f != null ? f.lastModified() : 0L;
        if (f == null) {
            stopPlayer();
            hide();
            return;
        }
        if (same && player != null) return;
        stopPlayer();
        if (wantPlay) startPlayer();
    }

    private long lastMod;

    void resume() {
        wantPlay = true;
        if (file != null && player == null) startPlayer();
        else if (player != null) {
            try {
                if (!player.isPlaying()) player.start();
            } catch (Throwable t) {
                stopPlayer();
                startPlayer();
            }
        }
    }

    void pause() {
        wantPlay = false;
        stopPlayer();
        hide();
    }

    private void startPlayer() {
        if (file == null || surface == null) return;
        try {
            final MediaPlayer mp = new MediaPlayer();
            mp.setDataSource(file.getPath());
            mp.setSurface(surface);
            mp.setVolume(0f, 0f);
            mp.setLooping(true);
            rendering = false;
            mp.setOnVideoSizeChangedListener((m, w, h) -> {
                vw = w;
                vh = h;
                applyCrop();
            });
            mp.setOnInfoListener((m, what, extra) -> {
                if (what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START && player == m) {
                    rendering = true;
                    setAlpha(1f);
                    if (onStateChange != null) onStateChange.run();
                }
                return false;
            });
            mp.setOnErrorListener((m, what, extra) -> {
                android.util.Log.w("tvOSWallVideo", "player error " + what + "/" + extra);
                stopPlayer();
                hide();
                return true;
            });
            mp.setOnPreparedListener(m -> {
                try {
                    if (wantPlay && player == m) m.start();
                } catch (Throwable ignored) {
                }
            });
            player = mp;
            mp.prepareAsync();
        } catch (Throwable t) {
            android.util.Log.w("tvOSWallVideo", "start failed: " + t);
            stopPlayer();
            hide();
        }
    }

    private void stopPlayer() {
        MediaPlayer mp = player;
        player = null;
        if (mp != null) {
            try {
                mp.setOnErrorListener(null);
                mp.stop();
            } catch (Throwable ignored) {
            }
            try {
                mp.release();
            } catch (Throwable ignored) {
            }
        }
    }

    /** Centre-crop the video to the view, like the wallpaper ImageView does. */
    private void applyCrop() {
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0 || vw <= 0 || vh <= 0) return;
        float scale = Math.max(w / (float) vw, h / (float) vh);
        float sx = vw * scale / w, sy = vh * scale / h;
        Matrix m = new Matrix();
        m.setScale(sx, sy, w / 2f, h / 2f);
        setTransform(m);
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        applyCrop();
    }

    @Override
    public void onSurfaceTextureAvailable(SurfaceTexture st, int w, int h) {
        surface = new Surface(st);
        if (wantPlay && file != null && player == null) startPlayer();
    }

    @Override
    public void onSurfaceTextureSizeChanged(SurfaceTexture st, int w, int h) {
        applyCrop();
    }

    @Override
    public boolean onSurfaceTextureDestroyed(SurfaceTexture st) {
        stopPlayer();
        if (surface != null) {
            surface.release();
            surface = null;
        }
        return true;
    }

    @Override
    public void onSurfaceTextureUpdated(SurfaceTexture st) {
    }
}
