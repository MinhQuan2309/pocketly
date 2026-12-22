package com.example.pocketly;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.appcompat.app.AppCompatActivity;

public class SplashActivity extends AppCompatActivity {
    private static final long SPLASH_DELAY_MS = 1200;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable goNext = this::openNextScreen;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);
        handler.postDelayed(goNext, SPLASH_DELAY_MS);
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(goNext);
        super.onDestroy();
    }

    private void openNextScreen() {
        Class<?> next = Session.isLoggedIn(this) ? MainActivity.class : LoginActivity.class;
        startActivity(new Intent(this, next));
        finish();
    }
}
