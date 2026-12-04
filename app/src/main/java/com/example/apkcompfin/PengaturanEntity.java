package com.example.apkcompfin;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/** Tabel pengaturan: info komplek & saldo awal kas (selalu satu baris, id = 1). */
@Entity(tableName = "pengaturan")
public class PengaturanEntity {
    @PrimaryKey
    public long id = 1;

    @ColumnInfo(name = "nama_komplek")
    public String namaKomplek = "Komplek Perumahan";

    @ColumnInfo(name = "alamat_komplek")
    public String alamatKomplek = "-";

    @ColumnInfo(name = "saldo_awal")
    public long saldoAwal;
}
