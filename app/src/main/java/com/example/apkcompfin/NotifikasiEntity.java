package com.example.apkcompfin;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/** Tabel notifikasi: pesan untuk satu user (warga atau admin). */
@Entity(tableName = "notifikasi",
        foreignKeys = @ForeignKey(entity = UserEntity.class, parentColumns = "id",
                childColumns = "user_id", onDelete = ForeignKey.CASCADE),
        indices = {@Index("user_id")})
public class NotifikasiEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;

    @ColumnInfo(name = "user_id")
    public long userId;

    public String judul = "";
    public String isi = "";
    public long ts;

    /** Sudah dibuka di halaman notifikasi? (menentukan angka merah di lonceng) */
    public boolean dibaca;

    /** Sudah pernah muncul sebagai popup notifikasi sistem? */
    public boolean shown;
}
