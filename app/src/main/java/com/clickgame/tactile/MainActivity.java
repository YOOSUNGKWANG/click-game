package com.clickgame.tactile;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebResourceRequest;
import android.webkit.JavascriptInterface;
import android.view.View;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.FrameLayout;
import android.widget.Button;
import android.os.Vibrator;
import android.os.VibrationEffect;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.graphics.Insets;
import com.google.android.gms.ads.AdView;
import com.google.android.gms.ads.AdSize;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdListener;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.MobileAds;
import com.google.android.ump.ConsentInformation;
import com.google.android.ump.ConsentRequestParameters;
import com.google.android.ump.UserMessagingPlatform;

public class MainActivity extends Activity {
    private static final String DEMO_BANNER = "ca-app-pub-3940256099942544/6300978111";
    private WebView web;
    private FrameLayout adSlot;
    private Button testButton, privacyButton;
    private AdView banner;
    private ConsentInformation consent;
    private boolean adsInitialized, busy;

    private int dp(float n) { return Math.round(n * getResources().getDisplayMetrics().density); }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xff17191d);
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER);
        adSlot = new FrameLayout(this);
        top.addView(adSlot, new LinearLayout.LayoutParams(0, dp(56), 1f));
        privacyButton = new Button(this);
        privacyButton.setText("Privacy");
        privacyButton.setVisibility(View.GONE);
        privacyButton.setOnClickListener(v -> {
            clearBanner();
            UserMessagingPlatform.showPrivacyOptionsForm(this, error -> {
                updatePrivacyButton();
                showTestButton("Load test ad");
            });
        });
        top.addView(privacyButton, new LinearLayout.LayoutParams(-2, dp(50)));
        root.addView(top, new LinearLayout.LayoutParams(-1, dp(56)));
        View separation = new View(this);
        root.addView(separation, new LinearLayout.LayoutParams(-1, dp(24)));

        web = new WebView(this);
        web.setBackgroundColor(0xff17191d);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setAllowFileAccess(false);
        web.getSettings().setAllowContentAccess(false);
        web.getSettings().setBlockNetworkLoads(true);
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) { return true; }
        });
        web.addJavascriptInterface(new Object() {
            @JavascriptInterface public void tap() {
                Vibrator v = (Vibrator)getSystemService(VIBRATOR_SERVICE);
                if (v != null && v.hasVibrator()) {
                    if (android.os.Build.VERSION.SDK_INT >= 26) v.vibrate(VibrationEffect.createOneShot(12,80));
                    else v.vibrate(12);
                }
            }
        }, "Haptic");
        root.addView(web, new LinearLayout.LayoutParams(-1, 0, 1f));
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            root.setOnApplyWindowInsetsListener((view, insets) -> {
                Insets safe = insets.getInsets(WindowInsets.Type.displayCutout() | WindowInsets.Type.systemBars());
                view.setPadding(safe.left,safe.top,safe.right,safe.bottom);
                return insets;
            });
        }
        setContentView(root);
        immersive();
        web.loadUrl("file:///android_asset/index.html");
        consent = UserMessagingPlatform.getConsentInformation(this);
        testButton = new Button(this);
        testButton.setAllCaps(false);
        testButton.setTextSize(12);
        testButton.setOnClickListener(v -> requestTestAd());
        showTestButton("Load test ad");
    }
    private void showTestButton(String text) {
        if (isDestroyed() || isFinishing()) return;
        busy = false;
        adSlot.removeAllViews();
        testButton.setText(text);
        testButton.setEnabled(true);
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(-2,dp(50),Gravity.CENTER);
        adSlot.addView(testButton,p);
    }
    private void updatePrivacyButton() {
        privacyButton.setVisibility(consent.getPrivacyOptionsRequirementStatus()
            == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED ? View.VISIBLE : View.GONE);
    }
    private void requestTestAd() {
        if (busy || isDestroyed()) return;
        busy = true;
        testButton.setEnabled(false);
        testButton.setText("Checking privacy...");
        consent.requestConsentInfoUpdate(this,new ConsentRequestParameters.Builder().build(),
            () -> UserMessagingPlatform.loadAndShowConsentFormIfRequired(this, error -> {
                updatePrivacyButton();
                if (consent.canRequestAds()) startAds();
                else showTestButton("Test ad unavailable · Retry");
            }),
            error -> {
                updatePrivacyButton();
                if (consent.canRequestAds()) startAds();
                else showTestButton("Test ad unavailable · Retry");
            });
    }
    private void startAds() {
        if (isDestroyed() || isFinishing()) return;
        if (adsInitialized) { loadBanner(); return; }
        testButton.setText("Loading test ad...");
        new Thread(() -> MobileAds.initialize(this, status -> runOnUiThread(() -> {
            adsInitialized = true;
            if (!isDestroyed() && !isFinishing()) loadBanner();
        }))).start();
    }
    private void clearBanner() {
        if (banner != null) {
            adSlot.removeView(banner);
            banner.destroy();
            banner = null;
        }
    }
    private void loadBanner() {
        if (isDestroyed() || isFinishing()) return;
        if (adSlot.getWidth() < dp(320)) {
            showTestButton("Test ad needs more width · Retry");
            return;
        }
        clearBanner();
        adSlot.removeAllViews();
        AdView candidate = new AdView(this);
        banner = candidate;
        candidate.setAdSize(AdSize.BANNER);
        candidate.setAdUnitId(DEMO_BANNER);
        candidate.setAdListener(new AdListener() {
            @Override public void onAdLoaded() { if (banner == candidate) busy = false; }
            @Override public void onAdFailedToLoad(LoadAdError e) {
                if (banner != candidate) return;
                clearBanner();
                showTestButton("Test ad unavailable · Retry");
            }
        });
        adSlot.addView(candidate,new FrameLayout.LayoutParams(dp(320),dp(50),Gravity.CENTER));
        candidate.loadAd(new AdRequest.Builder().build());
    }
    private void immersive() {
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            WindowInsetsController c = getWindow().getInsetsController();
            if (c != null) {
                c.hide(WindowInsets.Type.systemBars());
                c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        } else getWindow().getDecorView().setSystemUiVisibility(5894);
    }
    @Override public void onWindowFocusChanged(boolean focus) { super.onWindowFocusChanged(focus); if (focus) immersive(); }
    @Override protected void onPause() { if(banner != null) banner.pause(); if(web != null) web.onPause(); super.onPause(); }
    @Override protected void onResume() { super.onResume(); if(banner != null) banner.resume(); if(web != null) web.onResume(); }
    @Override protected void onDestroy() { clearBanner(); if(web != null) { web.removeJavascriptInterface("Haptic"); web.destroy(); } super.onDestroy(); }
}
