package com.techgenius.tvoslauncher;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.media.tv.TvContract;
import android.media.tv.TvInputManager;
import android.media.tv.TvView;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.TextView;

/**
 * Shows an HDMI (or other passthrough) input full screen through Android's TvView.
 *
 * Used where the TV's own player can't be started by other apps: on Fire OS only Amazon-signed
 * apps may open its passthrough player (com.amazon.tv.permission.TUNE_INPUT), and Amazon's Live TV
 * app opens its settings instead of an HDMI input. Back closes it.
 */
public class SourcePlayerActivity extends Activity {

    static final String EXTRA_INPUT = "input_id", EXTRA_LABEL = "label";

    private final Handler main = new Handler(Looper.getMainLooper());
    private TvView tv;
    private TextView badge, notice;
    private String inputId;
    private boolean stopped;

    static boolean start(Context c, String inputId, String label) {
        try {
            c.startActivity(new Intent(c, SourcePlayerActivity.class)
                    .putExtra(EXTRA_INPUT, inputId)
                    .putExtra(EXTRA_LABEL, label)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        tv = new TvView(this);
        root.addView(tv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        notice = new TextView(this);
        notice.setTextColor(0xCCFFFFFF);
        notice.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f);
        notice.setGravity(Gravity.CENTER);
        notice.setVisibility(View.GONE);
        root.addView(notice, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));

        badge = new TextView(this);
        badge.setTextColor(Color.WHITE);
        badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
        int p = (int) (14 * getResources().getDisplayMetrics().density);
        badge.setPadding(p * 2, p, p * 2, p);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(p * 2);
        bg.setColor(0xB3000000);
        badge.setBackground(bg);
        FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.END);
        blp.setMargins(0, p * 3, p * 3, 0);
        root.addView(badge, blp);
        setContentView(root);

        tv.setCallback(new TvView.TvInputCallback() {
            @Override
            public void onVideoAvailable(String id) {
                notice.setVisibility(View.GONE);
            }

            @Override
            public void onVideoUnavailable(String id, int reason) {
                notice.setText(reason == TvInputManager.VIDEO_UNAVAILABLE_REASON_TUNING
                        ? I18n.s(SourcePlayerActivity.this, "Switching…", "Geçiliyor…")
                        : I18n.s(SourcePlayerActivity.this, "No signal", "Sinyal yok"));
                notice.setVisibility(View.VISIBLE);
            }

            @Override
            public void onConnectionFailed(String id) {
                notice.setText(I18n.s(SourcePlayerActivity.this, "This input can't be shown", "Bu giriş gösterilemiyor"));
                notice.setVisibility(View.VISIBLE);
            }

            @Override
            public void onDisconnected(String id) {
                onConnectionFailed(id);
            }
        });
        handle(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handle(intent);
    }

    private void handle(Intent i) {
        inputId = i.getStringExtra(EXTRA_INPUT);
        String label = i.getStringExtra(EXTRA_LABEL);
        badge.setText(label == null ? "" : label);
        badge.setAlpha(1f);
        badge.setVisibility(label == null || label.isEmpty() ? View.GONE : View.VISIBLE);
        main.removeCallbacksAndMessages(null);
        main.postDelayed(() -> badge.animate().alpha(0f).setDuration(400).start(), 2500);
        tune();
    }

    private void tune() {
        if (inputId == null) {
            finish();
            return;
        }
        try {
            tv.tune(inputId, TvContract.buildChannelUriForPassthroughInput(inputId));
        } catch (Exception e) {
            notice.setText(I18n.s(this, "This input can't be shown", "Bu giriş gösterilemiyor"));
            notice.setVisibility(View.VISIBLE);
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (stopped && tv != null && inputId != null && !isFinishing()) tune();
        stopped = false;
    }

    @Override
    protected void onStop() {
        // Release the input so the TV's own player (or another app) can use it.
        if (tv != null) tv.reset();
        stopped = true;
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        main.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
