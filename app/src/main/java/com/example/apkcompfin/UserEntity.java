package com.example.apkcompfin;

import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

@Entity(tableName = "users")
public class UserEntity {

    @PrimaryKey(autoGenerate = true)
    public long id;

    public String nama = "";
    public String email = "";
    public String password = "";
    public String role = "WARGA";
    public String blok = "";
    public String noRumah = "";
    public String hp = "";

    public UserEntity() {
    }

    @Ignore
    public UserEntity(String nama, String email, String password, String role,
                      String blok, String noRumah, String hp) {
        this.nama = nama;
        this.email = email;
        this.password = password;
        this.role = role;
        this.blok = blok;
        this.noRumah = noRumah;
        this.hp = hp;
    }
}