package com.example.apkcompfin;

import android.content.Context;
import android.content.SharedPreferences;

/** Menyimpan sesi login (siapa yang sedang masuk). */
public class SessionManager {
    private static final String PREF = "session_keuangan_komplek";
    private static final String KEY_ID = "user_id";

    private final SharedPreferences prefs;

    public SessionManager(Context ctx) {
        prefs = ctx.getApplicationContext().getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    public void login(long userId) { prefs.edit().putLong(KEY_ID, userId).apply(); }

    public void logout() { prefs.edit().clear().apply(); }

    public long getUserId() { return prefs.getLong(KEY_ID, -1); }

    public boolean isLoggedIn() { return getUserId() > 0; }

    /** Ambil data user yang sedang login (null kalau belum login / sudah dihapus). */
    public Models.User currentUser(Context ctx) {
        if (!isLoggedIn()) return null;
        return DbHelper.get(ctx).getUser(getUserId());
    }
}
