package com.example.apkcompfin;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/** Tabel users: akun login (ADMIN / WARGA) sekaligus data kepala keluarga & rumahnya. */
@Entity(tableName = "users", indices = {@Index(value = {"email"}, unique = true)})
public class UserEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;

    public String nama = "";

    /** Unik, tidak membedakan huruf besar/kecil. */
    @ColumnInfo(collate = ColumnInfo.NOCASE)
    public String email = "";

    @ColumnInfo(name = "password_hash")
    public String passwordHash = "";

    /** ADMIN atau WARGA. */
    public String role = Models.ROLE_WARGA;

    /** AKTIF atau NONAKTIF. */
    public String status = "AKTIF";

    public String blok = "";

    @ColumnInfo(name = "no_rumah")
    public String noRumah = "";

    public String hp = "";

    @ColumnInfo(name = "dibuat_pada")
    public long dibuatPada;
}
