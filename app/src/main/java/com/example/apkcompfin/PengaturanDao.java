package com.example.apkcompfin;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

@Dao
public interface PengaturanDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void save(PengaturanEntity p);

    @Query("SELECT * FROM pengaturan WHERE id = 1")
    PengaturanEntity get();
}
