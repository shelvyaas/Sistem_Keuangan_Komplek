package com.example.apkcompfin;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/** Tabel iuran: tarif iuran per periode (bulan/tahun). */
@Entity(tableName = "iuran", indices = {@Index(value = {"periode"}, unique = true)})
public class IuranEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;

    public String periode = "";

    /** tahun * 100 + bulan, dipakai untuk mengurutkan. */
    @ColumnInfo(name = "periode_key")
    public int periodeKey;

    public long nominal;

    @ColumnInfo(name = "tanggal_dibuat")
    public String tanggalDibuat = "";
}
