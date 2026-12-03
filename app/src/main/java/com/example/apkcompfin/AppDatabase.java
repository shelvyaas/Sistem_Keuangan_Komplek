package com.example.apkcompfin;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.sqlite.db.SupportSQLiteDatabase;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Database(entities = {UserEntity.class}, version = 1, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {

    private static volatile AppDatabase INSTANCE;
    private static final ExecutorService DB_EXECUTOR = Executors.newSingleThreadExecutor();

    public abstract UserDao userDao();

    public static AppDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    Context appContext = context.getApplicationContext();
                    INSTANCE = Room.databaseBuilder(
                                    appContext,
                                    AppDatabase.class,
                                    "keuangan_komplek_db"
                            )
                            .addCallback(new Callback() {
                                @Override
                                public void onCreate(@NonNull SupportSQLiteDatabase db) {
                                    super.onCreate(db);
                                    DB_EXECUTOR.execute(() -> {
                                        AppDatabase seededDb = Room.databaseBuilder(
                                                appContext,
                                                AppDatabase.class,
                                                "keuangan_komplek_db"
                                        ).build();

                                        List<UserEntity> initialUsers = new ArrayList<>();
                                        initialUsers.add(new UserEntity(
                                                "Admin Komplek",
                                                "admin@komplek.id",
                                                "admin123",
                                                "admin",
                                                "081200000000",
                                                "-",
                                                "-"
                                        ));
                                        initialUsers.add(new UserEntity(
                                                "Budi Santoso",
                                                "budi@komplek.id",
                                                "warga123",
                                                "warga",
                                                "081234567891",
                                                "Blok A",
                                                "01"
                                        ));
                                        initialUsers.add(new UserEntity(
                                                "Siti Aminah",
                                                "siti@komplek.id",
                                                "warga123",
                                                "warga",
                                                "081234567892",
                                                "Blok A",
                                                "02"
                                        ));

                                        seededDb.userDao().insertAll(initialUsers);
                                        seededDb.close();
                                    });
                                }
                            })
                            .build();
                }
            }
        }
        return INSTANCE;
    }
}