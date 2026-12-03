package com.example.apkcompfin;

import android.app.Application;

import androidx.appcompat.app.AppCompatDelegate;

public class App extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        // Desain aplikasi memakai palet terang (krem/biru muda) -> kunci mode terang
        // supaya tampilannya sama persis di semua HP, termasuk yang memakai dark mode.
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
    }
}
