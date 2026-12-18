package com.forgeedit.preview;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URL;
import java.net.URLEncoder;
import org.json.JSONArray;
import org.json.JSONObject;

public class MainActivity extends Activity {
    private WebView webView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            WindowManager.LayoutParams lp = getWindow().getAttributes();
            lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            getWindow().setAttributes(lp);
        }

        getWindow().setFlags(
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        );

        webView = new WebView(this);
        webView.setBackgroundColor(Color.parseColor("#16181C"));
        webView.setOverScrollMode(View.OVER_SCROLL_NEVER);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setUseWideViewPort(true);
        settings.setLoadWithOverviewMode(true);
        settings.setBuiltInZoomControls(false);
        settings.setDisplayZoomControls(false);
        settings.setMediaPlaybackRequiresUserGesture(false);

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String url = request.getUrl().toString();
                if (url.startsWith("http://") || url.startsWith("https://")) {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
                    return true;
                }
                return false;
            }
        });
        webView.addJavascriptInterface(new OAuthBridge(), "AndroidOAuth");
        webView.loadUrl("file:///android_asset/index.html");

        setContentView(webView);
        hideSystemUI();
        handleOAuthIntent(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleOAuthIntent(intent);
    }

    private void handleOAuthIntent(Intent intent) {
        if (intent == null || intent.getData() == null) return;
        Uri uri = intent.getData();
        if ("forgeedit".equals(uri.getScheme()) && "oauth".equals(uri.getHost())) {
            String code = uri.getQueryParameter("code");
            String error = uri.getQueryParameter("error");
            final String js = (code != null)
                ? "window.onRobloxOAuthCallback && window.onRobloxOAuthCallback('" + code.replace("'", "") + "', null);"
                : "window.onRobloxOAuthCallback && window.onRobloxOAuthCallback(null, '" + (error != null ? error.replace("'", "") : "cancelled") + "');";
            if (webView != null) {
                webView.post(() -> webView.evaluateJavascript(js, null));
            }
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            hideSystemUI();
        }
    }

    private void hideSystemUI() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            getWindow().setDecorFitsSystemWindows(false);
            WindowInsetsController controller = getWindow().getInsetsController();
            if (controller != null) {
                controller.hide(WindowInsets.Type.statusBars() | WindowInsets.Type.navigationBars());
                controller.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        } else {
            View decorView = getWindow().getDecorView();
            decorView.setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_FULLSCREEN
            );
        }
    }

    private ServerSocket oauthServer;

    private class OAuthBridge {
        @JavascriptInterface
        public void startLocalServer() {
            new Thread(() -> {
                try {
                    if (oauthServer != null && !oauthServer.isClosed()) oauthServer.close();
                    oauthServer = new ServerSocket(48291, 1, InetAddress.getByName("127.0.0.1"));
                    oauthServer.setSoTimeout(180000);
                    Socket client = oauthServer.accept();
                    BufferedReader in = new BufferedReader(new InputStreamReader(client.getInputStream()));
                    String reqLine = in.readLine();
                    String code = null, err = null;
                    if (reqLine != null && reqLine.contains("?")) {
                        String path = reqLine.split(" ")[1];
                        Uri parsed = Uri.parse("http://localhost:48291" + path);
                        code = parsed.getQueryParameter("code");
                        err = parsed.getQueryParameter("error");
                    }
                    String html = "<html><body style='background:#16181C;color:#fff;font-family:sans-serif;text-align:center;padding-top:60px;'>"
                        + "<h2>¡Autenticado con Roblox!</h2><p>Ya puedes volver a Forge Edit.</p>"
                        + "<script>location.href='forgeedit://oauth/callback" + (code != null ? "?code=" + code : "") + "';</script></body></html>";
                    OutputStream out = client.getOutputStream();
                    out.write(("HTTP/1.1 200 OK\r\nContent-Type: text/html; charset=utf-8\r\nConnection: close\r\n\r\n" + html).getBytes());
                    out.flush();
                    client.close();
                    oauthServer.close();
                    final String fCode = code, fErr = err;
                    if (webView != null) {
                        webView.post(() -> webView.evaluateJavascript(
                            fCode != null
                                ? "window.onRobloxOAuthCallback && window.onRobloxOAuthCallback('" + fCode.replace("'", "") + "', null);"
                                : "window.onRobloxOAuthCallback && window.onRobloxOAuthCallback(null, '" + (fErr != null ? fErr.replace("'", "") : "cancelled") + "');",
                            null
                        ));
                    }
                } catch (Exception ignored) {}
            }).start();
        }
        @JavascriptInterface
        public void fetchUserProfile(String clientId, String clientSecret, String code, String verifier) {
            new Thread(() -> {
                try {
                    String body = "grant_type=authorization_code"
                        + "&client_id=" + URLEncoder.encode(clientId, "UTF-8")
                        + (clientSecret != null && !clientSecret.isEmpty() ? "&client_secret=" + URLEncoder.encode(clientSecret, "UTF-8") : "")
                        + "&code=" + URLEncoder.encode(code, "UTF-8")
                        + "&code_verifier=" + URLEncoder.encode(verifier, "UTF-8")
                        + "&redirect_uri=" + URLEncoder.encode("http://localhost:48291/callback", "UTF-8");

                    HttpURLConnection conn = (HttpURLConnection) new URL("https://apis.roblox.com/oauth/v1/token").openConnection();
                    conn.setRequestMethod("POST");
                    conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
                    conn.setDoOutput(true);
                    OutputStream os = conn.getOutputStream();
                    os.write(body.getBytes("UTF-8"));
                    os.close();

                    int status = conn.getResponseCode();
                    InputStream is = (status >= 200 && status < 300) ? conn.getInputStream() : conn.getErrorStream();
                    BufferedReader br = new BufferedReader(new InputStreamReader(is));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = br.readLine()) != null) sb.append(line);
                    br.close();

                    if (status < 200 || status >= 300) {
                        sendProfileJs("{\"error\":\"token_http_" + status + "\"}");
                        return;
                    }

                    JSONObject tok = new JSONObject(sb.toString());
                    String accessToken = tok.optString("access_token", "");

                    HttpURLConnection uConn = (HttpURLConnection) new URL("https://apis.roblox.com/oauth/v1/userinfo").openConnection();
                    uConn.setRequestMethod("GET");
                    uConn.setRequestProperty("Authorization", "Bearer " + accessToken);
                    BufferedReader ubr = new BufferedReader(new InputStreamReader(uConn.getInputStream()));
                    StringBuilder usb = new StringBuilder();
                    while ((line = ubr.readLine()) != null) usb.append(line);
                    ubr.close();

                    String userJson = usb.toString();
                    sendProfileJs(userJson);

                    /* Also fetch the user's real Roblox experiences + icons */
                    JSONObject uObj = new JSONObject(userJson);
                    String userId = uObj.optString("sub", "");
                    if (!userId.isEmpty()) {
                        fetchAndSendGames(userId);
                    }
                } catch (Exception e) {
                    sendProfileJs("{\"error\":\"" + e.getClass().getSimpleName() + "\"}");
                }
            }).start();
        }

        private void fetchAndSendGames(String userId) {
            try {
                HttpURLConnection gConn = (HttpURLConnection) new URL("https://games.roblox.com/v2/users/" + userId + "/games?limit=10&sortOrder=Desc").openConnection();
                gConn.setRequestMethod("GET");
                BufferedReader gbr = new BufferedReader(new InputStreamReader(gConn.getInputStream()));
                StringBuilder gsb = new StringBuilder();
                String line;
                while ((line = gbr.readLine()) != null) gsb.append(line);
                gbr.close();

                JSONObject gObj = new JSONObject(gsb.toString());
                JSONArray data = gObj.optJSONArray("data");
                if (data == null || data.length() == 0) {
                    sendGamesJs("[]");
                    return;
                }

                StringBuilder ids = new StringBuilder();
                for (int i = 0; i < data.length(); i++) {
                    if (i > 0) ids.append(",");
                    ids.append(data.getJSONObject(i).optLong("id"));
                }

                java.util.HashMap<Long, String> iconMap = new java.util.HashMap<>();
                try {
                    HttpURLConnection tConn = (HttpURLConnection) new URL("https://thumbnails.roblox.com/v1/games/icons?universeIds=" + ids + "&returnPolicy=AutoGenerated&size=256x256&format=Png&isCircular=false").openConnection();
                    tConn.setRequestMethod("GET");
                    BufferedReader tbr = new BufferedReader(new InputStreamReader(tConn.getInputStream()));
                    StringBuilder tsb = new StringBuilder();
                    while ((line = tbr.readLine()) != null) tsb.append(line);
                    tbr.close();
                    JSONArray tData = new JSONObject(tsb.toString()).optJSONArray("data");
                    if (tData != null) {
                        for (int i = 0; i < tData.length(); i++) {
                            JSONObject ti = tData.getJSONObject(i);
                            String img = ti.optString("imageUrl", "");
                            if (!img.isEmpty()) iconMap.put(ti.optLong("targetId"), img);
                        }
                    }
                } catch (Exception ignored) {}

                /* Fallback to auto-generated 3D place thumbnail for games without custom icons */
                try {
                    HttpURLConnection mConn = (HttpURLConnection) new URL("https://thumbnails.roblox.com/v1/games/multiget/thumbnails?universeIds=" + ids + "&countPerUniverse=1&defaults=true&size=480x270&format=Png&isCircular=false").openConnection();
                    mConn.setRequestMethod("GET");
                    BufferedReader mbr = new BufferedReader(new InputStreamReader(mConn.getInputStream()));
                    StringBuilder msb = new StringBuilder();
                    while ((line = mbr.readLine()) != null) msb.append(line);
                    mbr.close();
                    JSONArray mData = new JSONObject(msb.toString()).optJSONArray("data");
                    if (mData != null) {
                        for (int i = 0; i < mData.length(); i++) {
                            JSONObject uItem = mData.getJSONObject(i);
                            long uid = uItem.optLong("universeId");
                            JSONArray thumbs = uItem.optJSONArray("thumbnails");
                            if (thumbs != null && thumbs.length() > 0) {
                                String img = thumbs.getJSONObject(0).optString("imageUrl", "");
                                if (!img.isEmpty() && (!iconMap.containsKey(uid) || iconMap.get(uid).contains("Placeholder"))) {
                                    iconMap.put(uid, img);
                                }
                            }
                        }
                    }
                } catch (Exception ignored) {}

                JSONArray out = new JSONArray();
                for (int i = 0; i < data.length(); i++) {
                    JSONObject g = data.getJSONObject(i);
                    long uid = g.optLong("id");
                    JSONObject item = new JSONObject();
                    item.put("id", uid);
                    item.put("name", g.optString("name", "Untitled"));
                    item.put("updated", g.optString("updated", ""));
                    item.put("icon", iconMap.containsKey(uid) ? iconMap.get(uid) : "");
                    out.put(item);
                }
                sendGamesJs(out.toString());
            } catch (Exception e) {
                sendGamesJs("[]");
            }
        }

        @JavascriptInterface
        public void searchToolbox(String keyword) {
            new Thread(() -> {
                try {
                    String q = (keyword == null) ? "" : URLEncoder.encode(keyword.trim(), "UTF-8");
                    String urlStr = "https://apis.roblox.com/toolbox-service/v1/marketplace/10?limit=12" + (q.isEmpty() ? "" : "&keyword=" + q);
                    HttpURLConnection c1 = (HttpURLConnection) new URL(urlStr).openConnection();
                    c1.setRequestMethod("GET");
                    BufferedReader r1 = new BufferedReader(new InputStreamReader(c1.getInputStream()));
                    StringBuilder s1 = new StringBuilder();
                    String line;
                    while ((line = r1.readLine()) != null) s1.append(line);
                    r1.close();

                    JSONArray arr = new JSONObject(s1.toString()).optJSONArray("data");
                    if (arr == null || arr.length() == 0) {
                        sendToolboxJs("[]");
                        return;
                    }
                    StringBuilder ids = new StringBuilder();
                    for (int i = 0; i < arr.length(); i++) {
                        if (i > 0) ids.append(",");
                        ids.append(arr.getJSONObject(i).optLong("id"));
                    }

                    java.util.HashMap<Long, String> names = new java.util.HashMap<>();
                    try {
                        HttpURLConnection c2 = (HttpURLConnection) new URL("https://apis.roblox.com/toolbox-service/v1/items/details?assetIds=" + ids).openConnection();
                        c2.setRequestMethod("GET");
                        BufferedReader r2 = new BufferedReader(new InputStreamReader(c2.getInputStream()));
                        StringBuilder s2 = new StringBuilder();
                        while ((line = r2.readLine()) != null) s2.append(line);
                        r2.close();
                        JSONArray d2 = new JSONObject(s2.toString()).optJSONArray("data");
                        if (d2 != null) {
                            for (int i = 0; i < d2.length(); i++) {
                                JSONObject a = d2.getJSONObject(i).optJSONObject("asset");
                                if (a != null) names.put(a.optLong("id"), a.optString("name", "Model"));
                            }
                        }
                    } catch (Exception ignored) {}

                    java.util.HashMap<Long, String> icons = new java.util.HashMap<>();
                    try {
                        HttpURLConnection c3 = (HttpURLConnection) new URL("https://thumbnails.roblox.com/v1/assets?assetIds=" + ids + "&returnPolicy=PlaceHolder&size=150x150&format=Png&isCircular=false").openConnection();
                        c3.setRequestMethod("GET");
                        BufferedReader r3 = new BufferedReader(new InputStreamReader(c3.getInputStream()));
                        StringBuilder s3 = new StringBuilder();
                        while ((line = r3.readLine()) != null) s3.append(line);
                        r3.close();
                        JSONArray d3 = new JSONObject(s3.toString()).optJSONArray("data");
                        if (d3 != null) {
                            for (int i = 0; i < d3.length(); i++) {
                                JSONObject ti = d3.getJSONObject(i);
                                icons.put(ti.optLong("targetId"), ti.optString("imageUrl", ""));
                            }
                        }
                    } catch (Exception ignored) {}

                    JSONArray out = new JSONArray();
                    for (int i = 0; i < arr.length(); i++) {
                        long id = arr.getJSONObject(i).optLong("id");
                        JSONObject item = new JSONObject();
                        item.put("id", id);
                        item.put("name", names.containsKey(id) ? names.get(id) : ("Model " + id));
                        item.put("icon", icons.containsKey(id) ? icons.get(id) : "");
                        out.put(item);
                    }
                    sendToolboxJs(out.toString());
                } catch (Exception e) {
                    sendToolboxJs("[]");
                }
            }).start();
        }

        private void sendToolboxJs(String jsonStr) {
            if (webView != null) {
                final String escaped = jsonStr.replace("\\", "\\\\").replace("'", "\\'").replace("\n", "");
                webView.post(() -> webView.evaluateJavascript("window.onToolboxLoaded && window.onToolboxLoaded('" + escaped + "');", null));
            }
        }

        private void sendGamesJs(String jsonStr) {
            if (webView != null) {
                final String escaped = jsonStr.replace("\\", "\\\\").replace("'", "\\'").replace("\n", "");
                webView.post(() -> webView.evaluateJavascript("window.onRobloxGamesLoaded && window.onRobloxGamesLoaded('" + escaped + "');", null));
            }
        }

        private void sendProfileJs(String jsonStr) {
            if (webView != null) {
                final String escaped = jsonStr.replace("\\", "\\\\").replace("'", "\\'").replace("\n", "");
                webView.post(() -> webView.evaluateJavascript("window.onRobloxProfileLoaded && window.onRobloxProfileLoaded('" + escaped + "');", null));
            }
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
