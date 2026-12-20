package ru.akhmad.workout;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

public class MainActivity extends Activity {

    private static final String START_URL = "https://akhmadullinaizat06-lab.github.io/-/";
    private static final int FILE_CHOOSER_REQUEST = 1001;
    private WebView webView;
    private ValueCallback<Uri[]> filePathCallback;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        webView = new WebView(this);
        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setCacheMode(WebSettings.LOAD_NO_CACHE);
        webView.setWebViewClient(new WebViewClient());
        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback,
                                             FileChooserParams params) {
                if (filePathCallback != null) {
                    filePathCallback.onReceiveValue(null);
                }
                filePathCallback = callback;
                if (Build.VERSION.SDK_INT >= 33
                        && checkSelfPermission(Manifest.permission.READ_MEDIA_IMAGES)
                                != PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(new String[]{Manifest.permission.READ_MEDIA_IMAGES}, 12);
                } else if (Build.VERSION.SDK_INT < 33
                        && checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE)
                                != PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(new String[]{Manifest.permission.READ_EXTERNAL_STORAGE}, 12);
                }
                Intent i = new Intent(Intent.ACTION_GET_CONTENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("image/*");
                try {
                    startActivityForResult(Intent.createChooser(i, "Выбрать фото"), FILE_CHOOSER_REQUEST);
                } catch (Exception e) {
                    filePathCallback = null;
                    return false;
                }
                return true;
            }
        });
        webView.setOverScrollMode(WebView.OVER_SCROLL_NEVER);
        webView.addJavascriptInterface(new Bridge(), "AndroidBridge");
        setContentView(webView);

        if (savedInstanceState != null) {
            webView.restoreState(savedInstanceState);
        } else {
            webView.loadUrl(START_URL);
        }

        rescheduleFromPrefs();
    }

    private class Bridge {

        @JavascriptInterface
        public String askReminders(int hour, int minute) {
            SharedPreferences p = getSharedPreferences("workout", MODE_PRIVATE);
            p.edit().putBoolean("remOn", true).putInt("remHour", hour).putInt("remMin", minute).apply();
            if (Build.VERSION.SDK_INT >= 33
                    && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 11);
                return "Разреши уведомления в открывшемся окне";
            }
            BootReceiver.schedule(MainActivity.this, hour, minute);
            Notifier.show(MainActivity.this, 2,
                    "Напоминания включены",
                    "Буду напоминать каждый день");
            return "Напоминания включены";
        }

        @JavascriptInterface
        public String getServerSecret() {
            return BuildConfig.SERVER_SECRET;
        }

        @JavascriptInterface
        public void cancelReminders() {
            getSharedPreferences("workout", MODE_PRIVATE).edit().putBoolean("remOn", false).apply();
            try {
                int flags = android.app.PendingIntent.FLAG_UPDATE_CURRENT;
                if (Build.VERSION.SDK_INT >= 23) flags |= android.app.PendingIntent.FLAG_IMMUTABLE;
                android.app.PendingIntent pi = android.app.PendingIntent.getBroadcast(
                        MainActivity.this, 7, new Intent(MainActivity.this, RemindReceiver.class), flags);
                AlarmManagerWrapper.cancel(MainActivity.this, pi);
            } catch (Exception ignored) {
            }
        }
    }

    private void rescheduleFromPrefs() {
        SharedPreferences p = getSharedPreferences("workout", MODE_PRIVATE);
        if (p.getBoolean("remOn", false)) {
            BootReceiver.schedule(this, p.getInt("remHour", 19), p.getInt("remMin", 0));
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        if (requestCode == 11 && grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            SharedPreferences p = getSharedPreferences("workout", MODE_PRIVATE);
            BootReceiver.schedule(this, p.getInt("remHour", 19), p.getInt("remMin", 0));
            Notifier.show(this, 2, "Напоминания включены", "Буду напоминать каждый день");
            webView.post(new Runnable() {
                @Override
                public void run() {
                    if (Build.VERSION.SDK_INT >= 19) {
                        webView.evaluateJavascript(
                                "if(window.toast)toast('Напоминания включены');"
                              + "if(document.getElementById('rem-on'))document.getElementById('rem-on').checked=true;",
                                null);
                    }
                }
            });
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == FILE_CHOOSER_REQUEST) {
            Uri[] results = null;
            if (resultCode == RESULT_OK && data != null && data.getData() != null) {
                results = new Uri[]{data.getData()};
            }
            if (filePathCallback != null) {
                filePathCallback.onReceiveValue(results);
                filePathCallback = null;
            }
            return;
        }
        super.onActivityResult(requestCode, resultCode, data);
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
    }
}
