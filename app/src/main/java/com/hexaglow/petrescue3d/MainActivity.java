package com.hexaglow.petrescue3d;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import com.unity3d.ads.IUnityAdsInitializationListener;
import com.unity3d.ads.IUnityAdsLoadListener;
import com.unity3d.ads.IUnityAdsShowListener;
import com.unity3d.ads.UnityAds;
import com.unity3d.ads.UnityAdsShowOptions;

public class MainActivity extends Activity implements IUnityAdsInitializationListener {
    private WebView webView;
    private static final String UNITY_GAME_ID = "800459457";
    private static final String INTERSTITIAL_ID = "BP_Interstitial_Android";
    private static final String REWARDED_ID = "BP_Rewarded_Android";
    private static final boolean TEST_MODE = false;

    private boolean interstitialReady = false;
    private boolean rewardedReady = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        webView = new WebView(this);
        setContentView(webView);

        WebSettings ws = webView.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        ws.setAllowFileAccess(true);
        ws.setMediaPlaybackRequiresUserGesture(false);

        webView.setWebViewClient(new WebViewClient());
        webView.addJavascriptInterface(new AdBridge(), "AndroidAdBridge");
        webView.loadUrl("file:///android_asset/index.html");

        UnityAds.initialize(getApplicationContext(), UNITY_GAME_ID, TEST_MODE, this);
    }

    @Override
    public void onInitializationComplete() {
        loadInterstitialAd();
        loadRewardedAd();
    }

    @Override
    public void onInitializationFailed(UnityAds.UnityAdsInitializationError error, String message) {
        interstitialReady = false;
        rewardedReady = false;
    }

    private void loadInterstitialAd() {
        UnityAds.load(INTERSTITIAL_ID, new IUnityAdsLoadListener() {
            @Override
            public void onUnityAdsAdLoaded(String placementId) {
                interstitialReady = true;
            }
            @Override
            public void onUnityAdsFailedToLoad(String placementId, UnityAds.UnityAdsLoadError error, String message) {
                interstitialReady = false;
            }
        });
    }

    private void loadRewardedAd() {
        UnityAds.load(REWARDED_ID, new IUnityAdsLoadListener() {
            @Override
            public void onUnityAdsAdLoaded(String placementId) {
                rewardedReady = true;
            }
            @Override
            public void onUnityAdsFailedToLoad(String placementId, UnityAds.UnityAdsLoadError error, String message) {
                rewardedReady = false;
            }
        });
    }

    public class AdBridge {
        @JavascriptInterface
        public void showInterstitial() {
            runOnUiThread(() -> {
                if (interstitialReady) {
                    UnityAds.show(MainActivity.this, INTERSTITIAL_ID, new UnityAdsShowOptions(), new IUnityAdsShowListener() {
                        @Override
                        public void onUnityAdsShowComplete(String placementId, UnityAds.UnityAdsShowCompletionState state) {
                            interstitialReady = false;
                            loadInterstitialAd();
                            onInterstitialDone();
                        }
                        @Override
                        public void onUnityAdsShowFailure(String placementId, UnityAds.UnityAdsShowError error, String message) {
                            interstitialReady = false;
                            loadInterstitialAd();
                            onInterstitialDone();
                        }
                        @Override public void onUnityAdsShowStart(String placementId) {}
                        @Override public void onUnityAdsShowClick(String placementId) {}
                    });
                } else {
                    loadInterstitialAd();
                    onInterstitialDone();
                }
            });
        }

        @JavascriptInterface
        public void showRewarded() {
            runOnUiThread(() -> {
                if (rewardedReady) {
                    UnityAds.show(MainActivity.this, REWARDED_ID, new UnityAdsShowOptions(), new IUnityAdsShowListener() {
                        @Override
                        public void onUnityAdsShowComplete(String placementId, UnityAds.UnityAdsShowCompletionState state) {
                            rewardedReady = false;
                            loadRewardedAd();
                            if (state == UnityAds.UnityAdsShowCompletionState.COMPLETED) {
                                grantWebReward();
                            }
                        }
                        @Override
                        public void onUnityAdsShowFailure(String placementId, UnityAds.UnityAdsShowError error, String message) {
                            rewardedReady = false;
                            loadRewardedAd();
                            grantWebReward();
                        }
                        @Override public void onUnityAdsShowStart(String placementId) {}
                        @Override public void onUnityAdsShowClick(String placementId) {}
                    });
                } else {
                    loadRewardedAd();
                    grantWebReward();
                }
            });
        }
    }

    private void onInterstitialDone() {
        webView.post(() -> webView.evaluateJavascript("if(window.onUnityInterstitialClosed){window.onUnityInterstitialClosed();}", null));
    }

    private void grantWebReward() {
        webView.post(() -> webView.evaluateJavascript("if(window.onUnityRewardEarned){window.onUnityRewardEarned();}", null));
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
    }
}
