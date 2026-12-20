package app.local.schafkopf.web;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Insets;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager.LayoutParams;
import android.webkit.CookieManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Locale;

import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;
import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;

@SuppressWarnings("deprecation")
public final class MainActivity extends Activity {
    private static final String GAME = "https://www.sauspiel.de/schafkopf/spielen";
    private FrameLayout root;
    private WebView browser;
    private ProgressBar progress;
    private View errorPanel;
    private View fullscreen;
    private WebChromeClient.CustomViewCallback exitFullscreen;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        root = new FrameLayout(this);
        configureCutout(getResources().getConfiguration());
        if (Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(false);
            // Keep the full landscape width on either side of the camera.
            root.setOnApplyWindowInsetsListener((v, insets) -> {
                int types = WindowInsets.Type.captionBar() | WindowInsets.Type.ime();
                if (getResources().getConfiguration().orientation != Configuration.ORIENTATION_LANDSCAPE) {
                    types |= WindowInsets.Type.displayCutout();
                }
                Insets safe = insets.getInsets(types);
                v.setPadding(safe.left, safe.top, safe.right, safe.bottom);
                return WindowInsets.CONSUMED;
            });
        }
        browser = new WebView(this);
        root.addView(browser, MATCH_PARENT, MATCH_PARENT);
        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setProgressTintList(android.content.res.ColorStateList.valueOf(0xfff5bc4b));
        root.addView(progress, MATCH_PARENT, dp(3));
        errorPanel = makeErrorPanel();
        root.addView(errorPanel, MATCH_PARENT, MATCH_PARENT);
        setContentView(root);
        hideSystemBars();

        WebSettings settings = browser.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setUseWideViewPort(true);
        settings.setLoadWithOverviewMode(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(browser, false);
        browser.setWebViewClient(new Navigation());
        browser.setWebChromeClient(new Chrome());
        browser.loadUrl(GAME);
    }

    private void configureCutout(Configuration config) {
        if (Build.VERSION.SDK_INT < 28) return;
        LayoutParams params = getWindow().getAttributes();
        if (Build.VERSION.SDK_INT >= 30) {
            // Portrait protection is applied by the insets listener.
            params.layoutInDisplayCutoutMode = LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
        } else {
            params.layoutInDisplayCutoutMode = config.orientation == Configuration.ORIENTATION_LANDSCAPE
                    ? LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                    : LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_DEFAULT;
        }
        getWindow().setAttributes(params);
    }

    @Override public void onConfigurationChanged(Configuration config) {
        super.onConfigurationChanged(config);
        configureCutout(config);
        root.requestApplyInsets();
    }

    private void hideSystemBars() {
        if (Build.VERSION.SDK_INT >= 30) {
            WindowInsetsController controller = getWindow().getInsetsController();
            if (controller != null) {
                controller.setSystemBarsBehavior(
                        WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                controller.hide(WindowInsets.Type.systemBars());
            }
        } else {
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        }
    }

    @Override public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) hideSystemBars();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private View makeErrorPanel() {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setGravity(Gravity.CENTER);
        panel.setBackgroundColor(0xff085541);
        panel.setPadding(dp(24), 0, dp(24), 0);
        TextView message = new TextView(this);
        message.setText("Sauspiel konnte nicht geladen werden.\nBitte prüfe deine Internetverbindung.");
        message.setTextSize(17);
        message.setTextColor(Color.WHITE);
        message.setGravity(Gravity.CENTER);
        message.setPadding(0, 0, 0, dp(16));
        panel.addView(message, WRAP_CONTENT, WRAP_CONTENT);
        Button retry = new Button(this);
        retry.setText("Erneut versuchen");
        retry.setAllCaps(false);
        retry.setTextColor(0xff123c32);
        GradientDrawable fill = new GradientDrawable();
        fill.setColor(0xfff5bc4b);
        fill.setCornerRadius(dp(12));
        retry.setBackground(fill);
        retry.setPadding(dp(24), 0, dp(24), 0);
        retry.setOnClickListener(v -> {
            panel.setVisibility(View.GONE);
            browser.setVisibility(View.VISIBLE);
            browser.loadUrl(GAME);
        });
        panel.addView(retry, WRAP_CONTENT, WRAP_CONTENT);
        panel.setVisibility(View.GONE);
        return panel;
    }

    private final class Navigation extends WebViewClient {
        @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req) {
            if (!req.isForMainFrame()) return false;
            Uri uri = req.getUrl();
            String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase(Locale.ROOT);
            boolean https = "https".equalsIgnoreCase(uri.getScheme());
            if (https && (host.equals("sauspiel.de") || host.endsWith(".sauspiel.de"))) {
                return false;
            }
            if (https || "http".equalsIgnoreCase(uri.getScheme())
                    || "mailto".equalsIgnoreCase(uri.getScheme())) {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE));
                } catch (ActivityNotFoundException e) {
                    Toast.makeText(MainActivity.this, "Keine passende App gefunden.", Toast.LENGTH_SHORT).show();
                }
            }
            return true;
        }

        @Override public void onReceivedError(WebView view, WebResourceRequest req, WebResourceError error) {
            if (!req.isForMainFrame()) return;
            leaveFullscreen();
            browser.setVisibility(View.INVISIBLE);
            errorPanel.setVisibility(View.VISIBLE);
        }
    }

    private final class Chrome extends WebChromeClient {
        @Override public void onProgressChanged(WebView view, int value) {
            progress.setProgress(value);
            progress.setVisibility(value == 100 ? View.GONE : View.VISIBLE);
        }

        @Override public void onShowCustomView(View view, CustomViewCallback callback) {
            if (fullscreen != null) {
                callback.onCustomViewHidden();
                return;
            }
            fullscreen = view;
            exitFullscreen = callback;
            root.addView(view, MATCH_PARENT, MATCH_PARENT);
            hideSystemBars();
        }

        @Override public void onHideCustomView() { leaveFullscreen(); }
    }

    private void leaveFullscreen() {
        if (fullscreen == null) return;
        root.removeView(fullscreen);
        fullscreen = null;
        WebChromeClient.CustomViewCallback callback = exitFullscreen;
        exitFullscreen = null;
        callback.onCustomViewHidden();
        hideSystemBars();
    }

    @Override public void onBackPressed() {
        if (fullscreen != null) {
            leaveFullscreen();
        } else if (browser.canGoBack() && errorPanel.getVisibility() != View.VISIBLE) {
            browser.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override protected void onResume() {
        super.onResume();
        browser.onResume();
    }

    @Override protected void onPause() {
        browser.onPause();
        CookieManager.getInstance().flush();
        super.onPause();
    }

    @Override protected void onDestroy() {
        leaveFullscreen();
        root.removeView(browser);
        browser.destroy();
        super.onDestroy();
    }
}
