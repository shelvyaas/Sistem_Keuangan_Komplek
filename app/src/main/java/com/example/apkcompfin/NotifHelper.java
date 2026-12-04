package com.example.apkcompfin;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.view.View;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import java.util.List;

/** Lonceng notifikasi (titik merah + angka) dan popup notifikasi sistem untuk Admin & Warga. */
public final class NotifHelper {
    private NotifHelper() {}

    /** Pasang klik lonceng -> halaman notifikasi. Panggil sekali di onCreate dashboard. */
    public static void bindBell(final Activity a) {
        View bell = a.findViewById(R.id.btnBell);
        if (bell != null) {
            bell.setOnClickListener(v -> a.startActivity(new Intent(a, NotifikasiActivity.class)));
        }
    }

    /** Perbarui titik merah: tersembunyi kalau 0, tampil angka (maks "99+") kalau ada yang belum dibaca. */
    public static void updateBadge(Activity a, long userId) {
        TextView badge = a.findViewById(R.id.tvBellBadge);
        if (badge == null) return;
        int unread = DbHelper.get(a).countUnread(userId);
        if (unread <= 0) {
            badge.setVisibility(View.GONE);
        } else {
            badge.setText(unread > 99 ? "99+" : String.valueOf(unread));
            badge.setVisibility(View.VISIBLE);
        }
    }

    /** Android 13+ butuh izin POST_NOTIFICATIONS; versi lebih lama otomatis boleh. */
    public static boolean canPost(Context c) {
        return Build.VERSION.SDK_INT < 33
                || ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED;
    }

    public static String permissionName() {
        return Manifest.permission.POST_NOTIFICATIONS;
    }

    /** Munculkan popup (heads-up) untuk notifikasi yang belum pernah tampil. Setiap notifikasi hanya sekali. */
    public static void showNewPopups(Context c, long userId) {
        List<Models.Notif> baru = DbHelper.get(c).takeUnshown(userId);
        if (baru.isEmpty()) return;
        int id = 1000;
        int max = 3;
        if (baru.size() <= max + 1) {
            for (Models.Notif n : baru) Utils.showSystemNotification(c, id++, n.judul, n.isi);
        } else {
            // terlalu banyak sekaligus: tampilkan 3 terbaru + satu ringkasan
            for (int i = baru.size() - max; i < baru.size(); i++) {
                Models.Notif n = baru.get(i);
                Utils.showSystemNotification(c, id++, n.judul, n.isi);
            }
            Utils.showSystemNotification(c, id, "Notifikasi baru",
                    "dan " + (baru.size() - max) + " notifikasi lainnya. Ketuk untuk melihat semuanya.");
        }
    }
}
