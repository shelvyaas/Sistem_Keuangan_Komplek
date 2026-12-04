package com.example.apkcompfin;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Tabel transaksi: pembayaran iuran (IURAN), pemasukan kas (MASUK) dan pengeluaran kas (KELUAR).
 * Satu tabel supaya saldo tidak terhitung dobel.
 */
@Entity(tableName = "transaksi",
        foreignKeys = @ForeignKey(entity = UserEntity.class, parentColumns = "id",
                childColumns = "warga_id", onDelete = ForeignKey.SET_NULL),
        indices = {@Index("warga_id"), @Index("periode"), @Index("tipe")})
public class TransaksiEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;

    public String tipe = Models.TIPE_IURAN;
    public String judul = "";
    public long nominal;
    public String tanggal = "";
    public long ts;

    /** Null untuk pemasukan/pengeluaran kas umum atau kalau warganya sudah dihapus. */
    @ColumnInfo(name = "warga_id")
    public Long wargaId;

    @ColumnInfo(name = "warga_nama")
    public String wargaNama = "";

    @ColumnInfo(name = "warga_unit")
    public String wargaUnit = "";

    public String periode = "";
    public String keterangan = "";
    public String bukti = "";
}
