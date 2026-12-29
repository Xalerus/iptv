package com.vault.tv;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** The Vault for TV: a full-screen window onto your own server (server.py). */
public class MainActivity extends Activity {

    private WebView web;
    private WebChromeClient chrome;
    private FrameLayout root;
    private LinearLayout setup;
    private EditText urlIn;
    private View customView;
    private WebChromeClient.CustomViewCallback customCb;
    private SharedPreferences prefs;
    private String serverUrl = "";

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("vault", MODE_PRIVATE);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        setContentView(root);
        buildWeb();
        buildSetup();
        serverUrl = prefs.getString("url", "");
        if (serverUrl.isEmpty()) {
            showSetup();
        } else {
            setup.setVisibility(View.GONE);
            web.loadUrl(serverUrl);
        }
        immersive();
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    private void buildWeb() {
        web = new WebView(this);
        web.setBackgroundColor(Color.BLACK);
        web.setFocusable(true);
        web.setFocusableInTouchMode(true);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        s.setAllowFileAccess(false);
        // The word "SmartTV" switches the page into its TV (remote control) mode.
        s.setUserAgentString(s.getUserAgentString() + " SmartTV VaultTV");

        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, String url) {
                return false; // stay inside the app
            }

            @Override
            public void onReceivedError(WebView v, WebResourceRequest req, WebResourceError err) {
                if (req.isForMainFrame()) showError(v);
            }

            @SuppressWarnings("deprecation")
            @Override
            public void onReceivedError(WebView v, int code, String desc, String failingUrl) {
                if (Build.VERSION.SDK_INT < 23 && failingUrl != null && failingUrl.equals(v.getUrl())) showError(v);
            }
        });

        chrome = new WebChromeClient() {
            @Override
            public void onShowCustomView(View v, CustomViewCallback cb) {
                if (customView != null) {
                    cb.onCustomViewHidden();
                    return;
                }
                customView = v;
                customCb = cb;
                root.addView(v, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
                web.setVisibility(View.GONE);
            }

            @Override
            public void onHideCustomView() {
                if (customView == null) return;
                root.removeView(customView);
                customView = null;
                if (customCb != null) customCb.onCustomViewHidden();
                customCb = null;
                web.setVisibility(View.VISIBLE);
                web.requestFocus();
            }
        };
        web.setWebChromeClient(chrome);
        root.addView(web, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    private void showError(WebView v) {
        String html = "<html><body style='background:#141414;color:#eee;font-family:sans-serif;text-align:center;padding-top:14%'>"
                + "<h1>Can't reach The Vault</h1>"
                + "<p>Check that server.py is running on your PC and that this TV is on the same Wi-Fi.</p>"
                + "<p style='opacity:.7'>" + serverUrl + "</p>"
                + "<button autofocus style='font-size:28px;padding:16px 44px;border-radius:40px;border:0' onclick=\"location.href='" + serverUrl + "'\">Try again</button>"
                + "<p style='opacity:.55;margin-top:40px'>Press MENU to change the address</p>"
                + "</body></html>";
        v.loadDataWithBaseURL(serverUrl, html, "text/html", "UTF-8", null);
    }

    private void buildSetup() {
        setup = new LinearLayout(this);
        setup.setOrientation(LinearLayout.VERTICAL);
        setup.setGravity(Gravity.CENTER);
        setup.setBackgroundColor(Color.parseColor("#141414"));
        setup.setPadding(dp(60), dp(30), dp(60), dp(30));

        TextView title = new TextView(this);
        title.setText("THE VAULT");
        title.setTextColor(Color.parseColor("#d9b45a"));
        title.setTextSize(40);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setGravity(Gravity.CENTER);
        setup.addView(title);

        TextView help = new TextView(this);
        help.setText("Type the address of your server, the one server.py prints on your PC.\nExample: http://192.168.1.23:4500");
        help.setTextColor(Color.parseColor("#bbbbbb"));
        help.setTextSize(20);
        help.setGravity(Gravity.CENTER);
        help.setPadding(0, dp(18), 0, dp(24));
        setup.addView(help);

        urlIn = new EditText(this);
        urlIn.setHint("http://192.168.1.23:4500");
        urlIn.setHintTextColor(Color.parseColor("#777777"));
        urlIn.setTextColor(Color.WHITE);
        urlIn.setTextSize(24);
        urlIn.setSingleLine(true);
        urlIn.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        urlIn.setImeOptions(EditorInfo.IME_ACTION_GO);
        urlIn.setGravity(Gravity.CENTER);
        urlIn.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int actionId, KeyEvent ev) {
                connect();
                return true;
            }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(640), ViewGroup.LayoutParams.WRAP_CONTENT);
        setup.addView(urlIn, lp);

        Button go = new Button(this);
        go.setText("Connect");
        go.setTextSize(22);
        go.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                connect();
            }
        });
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(dp(300), ViewGroup.LayoutParams.WRAP_CONTENT);
        bp.topMargin = dp(24);
        setup.addView(go, bp);

        root.addView(setup, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    private void showSetup() {
        urlIn.setText(serverUrl);
        setup.setVisibility(View.VISIBLE);
        urlIn.requestFocus();
    }

    private void connect() {
        String u = urlIn.getText().toString().trim();
        if (u.isEmpty()) return;
        if (!u.startsWith("http://") && !u.startsWith("https://")) u = "http://" + u;
        serverUrl = u;
        prefs.edit().putString("url", u).apply();
        setup.setVisibility(View.GONE);
        web.loadUrl(u);
        web.requestFocus();
    }

    private void immersive() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) immersive();
    }

    @Override
    public boolean onKeyDown(int code, KeyEvent e) {
        if (code == KeyEvent.KEYCODE_MENU) {
            showSetup();
            return true;
        }
        if (code == KeyEvent.KEYCODE_BACK) {
            if (customView != null) {
                chrome.onHideCustomView();
                return true;
            }
            if (setup.getVisibility() == View.VISIBLE) {
                if (!serverUrl.isEmpty()) {
                    setup.setVisibility(View.GONE);
                    web.requestFocus();
                    return true;
                }
                return super.onKeyDown(code, e);
            }
            if (web.canGoBack()) {
                web.goBack();
                return true;
            }
        }
        return super.onKeyDown(code, e);
    }

    @Override
    protected void onPause() {
        super.onPause();
        web.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        web.onResume();
    }
}
