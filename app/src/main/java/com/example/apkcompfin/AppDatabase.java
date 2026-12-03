package com.example.apkcompfin;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

/**
 * Database utama aplikasi (SQLite lewat Room).
 * File database tersimpan di penyimpanan internal masing-masing HP/emulator,
 * jadi datanya TIDAK otomatis sama antar perangkat.
 */
@Database(
        entities = {
                UserEntity.class,
                IuranEntity.class,
                TransaksiEntity.class,
                PengumumanEntity.class,
                PengajuanEntity.class,
                NotifikasiEntity.class,
                PengaturanEntity.class
        },
        version = 1,
        exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {

    public static final String DB_NAME = "keuangan_komplek_room.db";

    private static volatile AppDatabase INSTANCE;

    public abstract UserDao userDao();

    public abstract IuranDao iuranDao();

    public abstract TransaksiDao transaksiDao();

    public abstract PengumumanDao pengumumanDao();

    public abstract PengajuanDao pengajuanDao();

    public abstract NotifikasiDao notifikasiDao();

    public abstract PengaturanDao pengaturanDao();

    public static AppDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(context.getApplicationContext(), AppDatabase.class, DB_NAME)
                            // Query-nya kecil & sudah dipakai sinkron di seluruh Activity.
                            .allowMainThreadQueries()
                            .build();
                }
            }
        }
        return INSTANCE;
    }
}
