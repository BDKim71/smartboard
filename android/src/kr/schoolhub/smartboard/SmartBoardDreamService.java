package kr.schoolhub.smartboard;

import android.graphics.Color;
import android.service.dreams.DreamService;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

public class SmartBoardDreamService extends DreamService {
    private WebView webView;

    @Override
    public void onAttachedToWindow() {
        super.onAttachedToWindow();
        setInteractive(true);
        setFullscreen(true);
        setScreenBright(true);

        webView = new WebView(this);
        webView.setBackgroundColor(Color.parseColor("#0b132b"));
        WebSettings ws = webView.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        ws.setCacheMode(WebSettings.LOAD_NO_CACHE);
        ws.setUseWideViewPort(true);
        ws.setLoadWithOverviewMode(true);
        webView.setWebViewClient(new WebViewClient());
        setContentView(webView);
    }

    @Override
    public void onDreamingStarted() {
        super.onDreamingStarted();
        if (webView != null) {
            webView.loadUrl(BoardPrefs.getBoardUrl(this));
        }
    }

    @Override
    public void onDreamingStopped() {
        if (webView != null) {
            webView.stopLoading();
        }
        super.onDreamingStopped();
    }

    @Override
    public void onDetachedFromWindow() {
        if (webView != null) {
            webView.destroy();
            webView = null;
        }
        super.onDetachedFromWindow();
    }
}
