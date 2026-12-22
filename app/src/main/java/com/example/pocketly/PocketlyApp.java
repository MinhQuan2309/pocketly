package com.example.pocketly;

import android.app.Application;

import androidx.appcompat.app.AppCompatDelegate;

public class PocketlyApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        AppCompatDelegate.setDefaultNightMode(Session.getThemeMode(this));
    }
}
