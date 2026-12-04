package com.example.apkcompfin;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface PengajuanDao {
    @Insert
    long insert(PengajuanEntity p);

    @Query("SELECT * FROM pengajuan WHERE warga_id = :wargaId ORDER BY ts DESC")
    List<PengajuanEntity> byWarga(long wargaId);

    @Query("SELECT * FROM pengajuan ORDER BY CASE status WHEN 'MENUNGGU' THEN 0 ELSE 1 END, ts DESC")
    List<PengajuanEntity> all();

    @Query("SELECT * FROM pengajuan WHERE id = :id")
    PengajuanEntity byId(long id);

    @Query("SELECT COUNT(*) FROM pengajuan WHERE warga_id = :wargaId AND status = :status")
    int countByWargaStatus(long wargaId, String status);

    @Query("SELECT COUNT(*) FROM pengajuan WHERE status = :status")
    int countByStatus(String status);

    @Query("UPDATE pengajuan SET status = :status WHERE id = :id")
    void setStatus(long id, String status);
}
