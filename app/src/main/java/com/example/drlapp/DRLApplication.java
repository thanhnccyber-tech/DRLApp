package com.example.drlapp;

import android.app.Application;

import androidx.appcompat.app.AppCompatDelegate;

/** Áp dụng lựa chọn giao diện sáng/tối đã lưu ngay khi mở ứng dụng. */
public class DRLApplication extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        boolean darkMode = getSharedPreferences("profile_preferences", MODE_PRIVATE)
                .getBoolean("dark_mode", false);
        AppCompatDelegate.setDefaultNightMode(darkMode
                ? AppCompatDelegate.MODE_NIGHT_YES
                : AppCompatDelegate.MODE_NIGHT_NO);
    }
}
