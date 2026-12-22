package com.ravi.pixelboy;

import android.app.Activity;
import android.app.DownloadManager;
import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.database.Cursor;
import android.view.View;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.widget.Toast;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import java.io.ByteArrayInputStream;
import java.io.File;

/**
 * Full screen Pixelboy. The emulator files are packed in the APK and served under a github.io
 * address, so saves made by the first APK (which loaded the website) are still found.
 * The path differs from the website's so that its old service worker is not involved.
 */
public class MainActivity extends Activity {
    private static final String BASE = "https://ravivarmak020.github.io/pixelboy-app/";
    private static final String HOME = BASE + "index.html";
    private static final String APK = "https://github.com/ravivarmak020/pixelboy/releases/latest/download/Pixelboy.apk";
    private static final int PICK = 1;
    private WebView web;
    private ValueCallback<Uri[]> pending;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        web = new WebView(this);
        web.setBackgroundColor(0xFF120F1D);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setTextZoom(100);
        web.addJavascriptInterface(new Bridge(), "PixelApp");
        web.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                String url = r.getUrl().toString();
                if (!url.startsWith(BASE)) return null;
                String path = url.substring(BASE.length()).split("[?#]")[0];
                String type = path.endsWith(".html") ? "text/html" : path.endsWith(".woff2") ? "font/woff2"
                        : path.endsWith(".png") ? "image/png" : "application/octet-stream";
                try {
                    return new WebResourceResponse(type, "utf-8", getAssets().open(path));
                } catch (Exception e) {
                    return new WebResourceResponse("text/plain", "utf-8", new ByteArrayInputStream(new byte[0]));
                }
            }

            @Override
            @SuppressWarnings("deprecation")
            public boolean shouldOverrideUrlLoading(WebView v, String url) {
                if (url.startsWith(HOME)) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); } catch (Exception ignored) { }
                return true;
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (pending != null) pending.onReceiveValue(null);
                pending = cb;
                boolean image = false;
                for (String t : p.getAcceptTypes()) if (t != null && t.startsWith("image")) image = true;
                Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType(image ? "image/*" : "*/*");
                i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, p.getMode() == FileChooserParams.MODE_OPEN_MULTIPLE);
                try {
                    startActivityForResult(i, PICK);
                } catch (Exception e) {
                    pending = null;
                    return false;
                }
                return true;
            }
        });
        setContentView(web);
        web.loadUrl(HOME);
    }

    private boolean downloading;

    private class Bridge {
        @JavascriptInterface
        public int versionCode() {
            try { return getPackageManager().getPackageInfo(getPackageName(), 0).versionCode; }
            catch (Exception e) { return Integer.MAX_VALUE; }
        }

        @JavascriptInterface
        public void installUpdate() {
            runOnUiThread(new Runnable() { public void run() { download(); } });
        }
    }

    private void download() {
        if (downloading) return;
        try {
            File old = new File(getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "Pixelboy.apk");
            old.delete();
            final DownloadManager dm = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
            DownloadManager.Request r = new DownloadManager.Request(Uri.parse(APK));
            r.setTitle("Pixelboy update");
            r.setMimeType("application/vnd.android.package-archive");
            r.setDestinationInExternalFilesDir(this, Environment.DIRECTORY_DOWNLOADS, "Pixelboy.apk");
            r.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            final long id = dm.enqueue(r);
            downloading = true;
            say("Downloading the update...");
            final Handler h = new Handler();
            h.postDelayed(new Runnable() {
                public void run() {
                    int status = DownloadManager.STATUS_FAILED;
                    Cursor c = dm.query(new DownloadManager.Query().setFilterById(id));
                    if (c != null) {
                        if (c.moveToFirst()) status = c.getInt(c.getColumnIndex(DownloadManager.COLUMN_STATUS));
                        c.close();
                    }
                    if (status == DownloadManager.STATUS_SUCCESSFUL) {
                        downloading = false;
                        install(dm.getUriForDownloadedFile(id));
                    } else if (status == DownloadManager.STATUS_FAILED) {
                        downloading = false;
                        say("Update download failed. Please try again.");
                    } else {
                        h.postDelayed(this, 1000);
                    }
                }
            }, 1000);
        } catch (Exception e) {
            downloading = false;
            say("Could not start the update");
        }
    }

    private void install(Uri apk) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(apk, "application/vnd.android.package-archive");
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Exception e) {
            say("Open the downloaded update from your notifications");
        }
    }

    private void say(String text) { Toast.makeText(this, text, Toast.LENGTH_LONG).show(); }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        if (request != PICK || pending == null) return;
        Uri[] out = null;
        if (result == RESULT_OK && data != null) {
            ClipData clip = data.getClipData();
            if (clip != null) {
                out = new Uri[clip.getItemCount()];
                for (int i = 0; i < out.length; i++) out[i] = clip.getItemAt(i).getUri();
            } else if (data.getData() != null) {
                out = new Uri[] { data.getData() };
            }
        }
        pending.onReceiveValue(out);
        pending = null;
    }

    @Override
    public void onWindowFocusChanged(boolean focus) {
        super.onWindowFocusChanged(focus);
        if (focus) web.setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
    }

    @Override protected void onPause() { web.onPause(); super.onPause(); }
    @Override protected void onResume() { super.onResume(); web.onResume(); }
    /* Back sends the app to the background instead of closing it, so a game is not lost. */
    @Override public void onBackPressed() { moveTaskToBack(true); }
}
