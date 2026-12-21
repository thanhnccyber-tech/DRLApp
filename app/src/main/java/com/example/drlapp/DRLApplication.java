package com.example.drlapp;

import android.app.Application;

import androidx.appcompat.app.AppCompatDelegate;

// Class Application toàn cục của ứng dụng
public class DRLApplication extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        // Áp dụng chế độ sáng/tối đã lưu từ SharedPreferences
        boolean darkMode = getSharedPreferences("profile_preferences", MODE_PRIVATE)
                .getBoolean("dark_mode", false);
        AppCompatDelegate.setDefaultNightMode(darkMode
                ? AppCompatDelegate.MODE_NIGHT_YES
                : AppCompatDelegate.MODE_NIGHT_NO);
    }
}
