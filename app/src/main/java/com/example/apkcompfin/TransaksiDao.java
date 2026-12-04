package com.example.apkcompfin;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface TransaksiDao {
    @Insert
    long insert(TransaksiEntity t);

    @Query("SELECT * FROM transaksi ORDER BY ts DESC, id DESC")
    List<TransaksiEntity> all();

    @Query("SELECT * FROM transaksi WHERE warga_id = :wargaId ORDER BY ts DESC, id DESC")
    List<TransaksiEntity> byWarga(long wargaId);

    @Query("SELECT * FROM transaksi WHERE id = :id")
    TransaksiEntity byId(long id);

    @Query("UPDATE transaksi SET bukti = :path WHERE id = :id")
    void updateBukti(long id, String path);

    @Query("DELETE FROM transaksi WHERE id = :id")
    void delete(long id);

    @Query("SELECT COUNT(*) FROM transaksi WHERE tipe = :tipe AND periode = :periode")
    int countTipePeriode(String tipe, String periode);

    @Query("SELECT COALESCE(SUM(nominal), 0) FROM transaksi WHERE tipe = :tipe AND periode = :periode")
    long sumTipePeriode(String tipe, String periode);

    @Query("SELECT COALESCE(SUM(nominal), 0) FROM transaksi WHERE tipe IN (:tipe)")
    long sumTipe(List<String> tipe);

    @Query("SELECT warga_id AS wargaId, periode AS periode, SUM(nominal) AS total FROM transaksi WHERE tipe = :tipe AND warga_id IS NOT NULL GROUP BY warga_id, periode")
    List<PaidRow> paidRows(String tipe);
}
