package com.example.apkcompfin;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface PengumumanDao {
    @Insert
    long insert(PengumumanEntity p);

    @Query("SELECT * FROM pengumuman ORDER BY ts DESC, id DESC")
    List<PengumumanEntity> all();

    @Query("UPDATE pengumuman SET judul = :judul, isi = :isi WHERE id = :id")
    void update(long id, String judul, String isi);

    @Query("DELETE FROM pengumuman WHERE id = :id")
    void delete(long id);
}
