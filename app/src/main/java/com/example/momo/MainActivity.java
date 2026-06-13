package com.example.momo;

import android.os.Bundle;
import android.view.WindowManager;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import androidx.appcompat.app.AppCompatActivity;

import android.view.View;
import android.webkit.GeolocationPermissions;
import android.webkit.WebChromeClient;

import android.content.Context;
import android.media.AudioManager;
import android.view.KeyEvent;
import android.webkit.JavascriptInterface;

import android.content.BroadcastReceiver;
import android.content.Intent;
import android.content.IntentFilter;
import android.provider.Settings;

import android.Manifest;
import androidx.core.app.ActivityCompat;
import android.content.pm.PackageManager;

public class MainActivity extends AppCompatActivity {
    WebView webView;

    private final BroadcastReceiver musicReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String title = intent.getStringExtra("title");
            String artist = intent.getStringExtra("artist");
            boolean isPlaying = intent.getBooleanExtra("isPlaying", false);

            if (title != null && artist != null && webView != null) {
                title = title.replace("'", "\\'");
                artist = artist.replace("'", "\\'");

                // Pass the title, artist, and isPlaying state to JavaScript
                webView.evaluateJavascript("javascript:updateMusicUI('" + title + "', '" + artist + "', " + isPlaying + ");", null);
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, 1);
        }

        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        setContentView(R.layout.activity_main);

        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_FULLSCREEN);

        webView = findViewById(R.id.webView);

        registerReceiver(musicReceiver, new IntentFilter("com.example.momo.UPDATE_MUSIC"));

        String enabledListeners = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
        if (enabledListeners == null || !enabledListeners.contains(getPackageName())) {
            startActivity(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"));
        }

        WebSettings webSettings = webView.getSettings();
        webSettings.setJavaScriptEnabled(true);
        webSettings.setDomStorageEnabled(true);

        webView.setWebViewClient(new WebViewClient());
        webView.getSettings().setGeolocationEnabled(true);
        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onGeolocationPermissionsShowPrompt(String origin, GeolocationPermissions.Callback callback) {
                callback.invoke(origin, true, false);
            }
        });

        webView.addJavascriptInterface(new AndroidHardware(this), "AndroidHardware");
        webView.loadUrl("file:///android_asset/index.html");
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        unregisterReceiver(musicReceiver);
    }

    public class AndroidHardware {
        Context mContext;

        AndroidHardware(Context c) {
            mContext = c;
        }

        @JavascriptInterface
        public void sendMediaKey(String action) {
            AudioManager audioManager = (AudioManager) mContext.getSystemService(Context.AUDIO_SERVICE);
            if (audioManager == null) return;

            // Handle Volume Up/Down natively to show the system volume slider
            if ("volup".equals(action)) {
                audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI);
                return;
            } else if ("voldown".equals(action)) {
                audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI);
                return;
            }

            int keyCode = KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE;
            if ("next".equals(action)) keyCode = KeyEvent.KEYCODE_MEDIA_NEXT;
            else if ("previous".equals(action)) keyCode = KeyEvent.KEYCODE_MEDIA_PREVIOUS;

            KeyEvent eventDown = new KeyEvent(KeyEvent.ACTION_DOWN, keyCode);
            KeyEvent eventUp = new KeyEvent(KeyEvent.ACTION_UP, keyCode);

            audioManager.dispatchMediaKeyEvent(eventDown);
            audioManager.dispatchMediaKeyEvent(eventUp);
        }
    }
}