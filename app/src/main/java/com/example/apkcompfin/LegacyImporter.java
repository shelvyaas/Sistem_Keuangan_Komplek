package com.example.apkcompfin;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.io.File;
import java.util.HashSet;
import java.util.Set;

/**
 * Versi lama aplikasi menyimpan data di "keuangan_komplek.db" (SQLiteOpenHelper biasa).
 * Kalau file itu masih ada di HP, isinya disalin sekali ke database Room supaya data lama tidak hilang.
 */
final class LegacyImporter {
    private static final String LEGACY_NAME = "keuangan_komplek.db";

    private LegacyImporter() {}

    /** @return true kalau ada data lama dan berhasil disalin. */
    static boolean importIfAny(Context ctx, final AppDatabase room) {
        File f = ctx.getDatabasePath(LEGACY_NAME);
        if (f == null || !f.exists()) return false;
        SQLiteDatabase old = null;
        try {
            old = SQLiteDatabase.openDatabase(f.getPath(), null, SQLiteDatabase.OPEN_READONLY);
            final SQLiteDatabase src = old;
            room.runInTransaction(new Runnable() {
                @Override
                public void run() {
                    copy(src, room);
                }
            });
            return room.userDao().count() > 0;
        } catch (Exception e) {
            return false;
        } finally {
            if (old != null) old.close();
        }
    }

    private static void copy(SQLiteDatabase src, AppDatabase room) {
        Set<Long> userIds = new HashSet<>();

        Cursor c = src.rawQuery("SELECT * FROM users", null);
        try {
            while (c.moveToNext()) {
                UserEntity u = new UserEntity();
                u.id = l(c, "id");
                u.nama = s(c, "nama");
                u.email = s(c, "email");
                u.passwordHash = s(c, "password");
                u.role = s(c, "role");
                u.status = "AKTIF";
                u.blok = s(c, "blok");
                u.noRumah = s(c, "no_rumah");
                u.hp = s(c, "hp");
                u.dibuatPada = System.currentTimeMillis();
                room.userDao().insert(u);
                userIds.add(u.id);
            }
        } finally {
            c.close();
        }

        c = src.rawQuery("SELECT * FROM iuran", null);
        try {
            while (c.moveToNext()) {
                IuranEntity i = new IuranEntity();
                i.id = l(c, "id");
                i.periode = s(c, "periode");
                i.periodeKey = (int) l(c, "periode_key");
                i.nominal = l(c, "nominal");
                room.iuranDao().insert(i);
            }
        } finally {
            c.close();
        }

        c = src.rawQuery("SELECT * FROM transaksi", null);
        try {
            while (c.moveToNext()) {
                TransaksiEntity t = new TransaksiEntity();
                t.id = l(c, "id");
                t.tipe = s(c, "tipe");
                t.judul = s(c, "judul");
                t.nominal = l(c, "nominal");
                t.tanggal = s(c, "tanggal");
                t.ts = l(c, "ts");
                long w = l(c, "warga_id");
                t.wargaId = userIds.contains(w) ? Long.valueOf(w) : null;
                t.wargaNama = s(c, "warga_nama");
                t.wargaUnit = s(c, "warga_unit");
                t.periode = s(c, "periode");
                t.keterangan = s(c, "keterangan");
                t.bukti = s(c, "bukti");
                room.transaksiDao().insert(t);
            }
        } finally {
            c.close();
        }

        c = src.rawQuery("SELECT * FROM pengumuman", null);
        try {
            while (c.moveToNext()) {
                PengumumanEntity p = new PengumumanEntity();
                p.id = l(c, "id");
                p.judul = s(c, "judul");
                p.isi = s(c, "isi");
                p.tanggal = s(c, "tanggal");
                p.ts = l(c, "ts");
                room.pengumumanDao().insert(p);
            }
        } finally {
            c.close();
        }

        c = src.rawQuery("SELECT * FROM pengajuan", null);
        try {
            while (c.moveToNext()) {
                long w = l(c, "warga_id");
                if (!userIds.contains(w)) continue;
                PengajuanEntity p = new PengajuanEntity();
                p.id = l(c, "id");
                p.wargaId = w;
                p.wargaNama = s(c, "warga_nama");
                p.blokLama = s(c, "blok_lama");
                p.noLama = s(c, "no_lama");
                p.blokBaru = s(c, "blok_baru");
                p.noBaru = s(c, "no_baru");
                p.status = s(c, "status");
                p.ts = l(c, "ts");
                room.pengajuanDao().insert(p);
            }
        } finally {
            c.close();
        }

        c = src.rawQuery("SELECT * FROM notifikasi", null);
        try {
            while (c.moveToNext()) {
                long uid = l(c, "user_id");
                if (!userIds.contains(uid)) continue;
                NotifikasiEntity n = new NotifikasiEntity();
                n.id = l(c, "id");
                n.userId = uid;
                n.judul = s(c, "judul");
                n.isi = s(c, "isi");
                n.ts = l(c, "ts");
                n.dibaca = l(c, "dibaca") == 1;
                n.shown = l(c, "shown") == 1;
                room.notifikasiDao().insert(n);
            }
        } finally {
            c.close();
        }
    }

    private static String s(Cursor c, String col) {
        int i = c.getColumnIndex(col);
        return (i < 0 || c.isNull(i)) ? "" : c.getString(i);
    }

    private static long l(Cursor c, String col) {
        int i = c.getColumnIndex(col);
        return (i < 0 || c.isNull(i)) ? 0 : c.getLong(i);
    }
}
