package com.starmaen.multiproxy;

import android.annotation.SuppressLint;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.webkit.HttpAuthHandler;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.EditText;
import android.widget.PopupMenu;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.webkit.ProxyConfig;
import androidx.webkit.ProxyController;
import androidx.webkit.WebViewFeature;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * One browser window for one profile.
 * The webview lives in the process of the profile slot, so its cookies, its storage and
 * its proxy belong to this profile only.
 */
public class BrowserActivity extends AppCompatActivity {

    private static final ExecutorService PROXY_EXECUTOR = Executors.newSingleThreadExecutor();

    protected Profile profile;
    private WebView web;
    private EditText urlBar;
    private ProgressBar progress;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_browser);

        long id = getIntent().getLongExtra("profileId", -1L);
        profile = ProfileStore.find(this, id);
        if (profile == null) {
            Toast.makeText(this, "The profile was not found.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        setTitle(profile.name);

        web = findViewById(R.id.web);
        urlBar = findViewById(R.id.url);
        progress = findViewById(R.id.progress);

        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setUseWideViewPort(true);
        settings.setLoadWithOverviewMode(true);
        settings.setSupportMultipleWindows(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);

        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return false;
            }

            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                progress.setVisibility(View.VISIBLE);
                if (url != null) {
                    urlBar.setText(url);
                }
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                progress.setVisibility(View.GONE);
                if (url != null) {
                    urlBar.setText(url);
                }
            }

            @Override
            public void onReceivedHttpAuthRequest(WebView view, HttpAuthHandler handler,
                                                  String host, String realm) {
                boolean proxyHost = host != null && profile.host != null
                        && host.equalsIgnoreCase(profile.host);
                if (profile.usesProxy() && proxyHost
                        && profile.username != null && !profile.username.isEmpty()) {
                    handler.proceed(profile.username,
                            profile.password == null ? "" : profile.password);
                } else {
                    super.onReceivedHttpAuthRequest(view, handler, host, realm);
                }
            }
        });

        findViewById(R.id.back).setOnClickListener(v -> finish());
        findViewById(R.id.go).setOnClickListener(v -> goToAddress());
        findViewById(R.id.menu).setOnClickListener(this::showMenu);

        urlBar.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_GO || actionId == EditorInfo.IME_ACTION_DONE) {
                goToAddress();
                return true;
            }
            return false;
        });

        setProxyThenLoad();
    }

    /** Applies the proxy of the profile to this process, then opens the home page. */
    private void setProxyThenLoad() {
        if (!profile.usesProxy()) {
            loadStartPage();
            return;
        }
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) {
            Toast.makeText(this,
                    "This phone does not support a proxy for a single window. "
                            + "The window uses a direct connection.",
                    Toast.LENGTH_LONG).show();
            loadStartPage();
            return;
        }
        ProxyConfig config;
        try {
            config = new ProxyConfig.Builder().addProxyRule(proxyRule()).build();
        } catch (Throwable t) {
            Toast.makeText(this, "The proxy address is not valid: " + t.getMessage(),
                    Toast.LENGTH_LONG).show();
            loadStartPage();
            return;
        }
        try {
            ProxyController.getInstance().setProxyOverride(config, PROXY_EXECUTOR,
                    () -> runOnUiThread(this::loadStartPage));
        } catch (Throwable t) {
            Toast.makeText(this, "Could not set the proxy: " + t.getMessage(),
                    Toast.LENGTH_LONG).show();
            loadStartPage();
        }
    }

    private String proxyRule() {
        String scheme;
        if ("https".equals(profile.type)) {
            scheme = "https";
        } else if ("socks5".equals(profile.type) || "socks4".equals(profile.type)) {
            scheme = "socks";
        } else {
            scheme = "http";
        }
        return scheme + "://" + profile.host + ":" + profile.port;
    }

    private void loadStartPage() {
        if (profile == null || web == null) {
            return;
        }
        String home = profile.homePage;
        if (home == null || home.trim().isEmpty()) {
            home = "https://www.google.com";
        }
        web.loadUrl(normalize(home));
    }

    private void goToAddress() {
        web.loadUrl(normalize(urlBar.getText().toString()));
    }

    /** Adds https:// when the user typed only a host name. */
    static String normalize(String raw) {
        String text = raw == null ? "" : raw.trim();
        if (text.isEmpty()) {
            return "about:blank";
        }
        if (text.contains("://") || text.startsWith("about:") || text.startsWith("file:")) {
            return text;
        }
        if (text.contains(" ") || !text.contains(".")) {
            return "https://www.google.com/search?q=" + Uri.encode(text);
        }
        return "https://" + text;
    }

    private void showMenu(View anchor) {
        PopupMenu menu = new PopupMenu(this, anchor);
        menu.getMenu().add(0, 1, 0, R.string.my_ip);
        menu.getMenu().add(0, 2, 1, R.string.reload);
        menu.getMenu().add(0, 3, 2, R.string.home);
        menu.getMenu().add(0, 4, 3, R.string.close);
        menu.setOnMenuItemClickListener(item -> {
            switch (item.getItemId()) {
                case 1:
                    web.loadUrl("https://api.ipify.org/?format=json");
                    return true;
                case 2:
                    web.reload();
                    return true;
                case 3:
                    loadStartPage();
                    return true;
                case 4:
                    finish();
                    return true;
                default:
                    return false;
            }
        });
        menu.show();
    }

    @Override
    public void onBackPressed() {
        if (web != null && web.canGoBack()) {
            web.goBack();
        } else {
            super.onBackPressed();
        }
    }
}
