package com.omegascan.pacsopener;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.TextView;

public class WebViewActivity extends Activity {

    private WebView webView;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_webview);

        String url = getIntent().getStringExtra("url");
        String title = getIntent().getStringExtra("title");

        TextView tvTitle = findViewById(R.id.tvTitle);
        Button btnBack = findViewById(R.id.btnBack);
        Button btnOpenBrowser = findViewById(R.id.btnOpenBrowser);
        webView = findViewById(R.id.webView);

        if (title != null) tvTitle.setText(title);

        btnBack.setOnClickListener(v -> finish());
        btnOpenBrowser.setOnClickListener(v -> {
            if (url != null) {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
            }
        });

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setBuiltInZoomControls(true);
        settings.setDisplayZoomControls(false);
        settings.setUseWideViewPort(true);
        settings.setLoadWithOverviewMode(true);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);

        webView.setWebViewClient(new WebViewClient());
        if (url != null) {
            webView.loadUrl(url);
        }
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }
}
```[span_6](start_span)[span_6](end_span)

---

كده معاك كل الملفات اللي فوق + التلات ملفات الأساسية اللي في الرد اللي فات (`AndroidManifest.xml`، `ShareWebViewActivity.java`، `MainActivity.java`)، كل اللي هتحتاج تعمله إنك تحفظ كل ملف في مساره وترفع الريبو على GitHub عشان يبدأ الـ Build فوراً. (وممكن تحتفظ بملفات أيقونة التطبيق `ic_launcher.png` الموجودة في `mipmap-*` زي ما هي).
