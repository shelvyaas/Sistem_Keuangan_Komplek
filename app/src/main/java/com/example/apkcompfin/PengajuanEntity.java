package com.example.apkcompfin;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/** Tabel pengajuan: permintaan warga mengubah blok / nomor rumah (diverifikasi admin). */
@Entity(tableName = "pengajuan",
        foreignKeys = @ForeignKey(entity = UserEntity.class, parentColumns = "id",
                childColumns = "warga_id", onDelete = ForeignKey.CASCADE),
        indices = {@Index("warga_id")})
public class PengajuanEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;

    @ColumnInfo(name = "warga_id")
    public long wargaId;

    @ColumnInfo(name = "warga_nama")
    public String wargaNama = "";

    @ColumnInfo(name = "blok_lama")
    public String blokLama = "";

    @ColumnInfo(name = "no_lama")
    public String noLama = "";

    @ColumnInfo(name = "blok_baru")
    public String blokBaru = "";

    @ColumnInfo(name = "no_baru")
    public String noBaru = "";

    public String status = Models.STATUS_PENDING;
    public long ts;
}
