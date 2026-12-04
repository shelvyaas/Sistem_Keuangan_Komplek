package com.example.apkcompfin;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface NotifikasiDao {
    @Insert
    long insert(NotifikasiEntity n);

    @Query("SELECT COUNT(*) FROM notifikasi WHERE user_id = :userId AND judul = :judul")
    int countJudul(long userId, String judul);

    @Query("SELECT * FROM notifikasi WHERE user_id = :userId ORDER BY ts DESC, id DESC")
    List<NotifikasiEntity> byUser(long userId);

    @Query("SELECT COUNT(*) FROM notifikasi WHERE user_id = :userId AND dibaca = 0")
    int countUnread(long userId);

    @Query("UPDATE notifikasi SET dibaca = 1 WHERE user_id = :userId")
    void markAllRead(long userId);

    @Query("SELECT * FROM notifikasi WHERE user_id = :userId AND shown = 0 ORDER BY ts ASC")
    List<NotifikasiEntity> unshown(long userId);

    @Query("UPDATE notifikasi SET shown = 1 WHERE user_id = :userId AND shown = 0")
    void markShown(long userId);
}
