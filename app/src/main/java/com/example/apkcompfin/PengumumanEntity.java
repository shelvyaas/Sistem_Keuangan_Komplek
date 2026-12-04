package com.example.apkcompfin;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

/** Tabel pengumuman: pengumuman & kegiatan komplek. */
@Entity(tableName = "pengumuman")
public class PengumumanEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;

    public String judul = "";
    public String isi = "";
    public String tanggal = "";
    public long ts;
}
