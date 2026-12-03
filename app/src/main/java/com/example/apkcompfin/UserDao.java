package com.example.apkcompfin;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface UserDao {
    /** Melempar SQLiteConstraintException kalau email dobel. */
    @Insert
    long insert(UserEntity u);

    @Update
    int update(UserEntity u);

    @Query("SELECT COUNT(*) FROM users")
    int count();

    @Query("SELECT * FROM users WHERE id = :id")
    UserEntity byId(long id);

    @Query("SELECT * FROM users WHERE LOWER(email) = LOWER(:email) AND password_hash = :hash AND status = 'AKTIF' LIMIT 1")
    UserEntity login(String email, String hash);

    @Query("SELECT * FROM users WHERE role = :role ORDER BY id LIMIT 1")
    UserEntity firstByRole(String role);

    @Query("SELECT * FROM users WHERE role = :role ORDER BY id")
    List<UserEntity> allByRole(String role);

    @Query("SELECT * FROM users WHERE role = :role AND status = 'AKTIF' ORDER BY blok COLLATE NOCASE, CAST(no_rumah AS INTEGER), nama COLLATE NOCASE")
    List<UserEntity> listByRole(String role);

    @Query("SELECT COUNT(*) FROM users WHERE LOWER(email) = LOWER(:email) AND id <> :exceptId")
    int countEmail(String email, long exceptId);

    @Query("SELECT COUNT(*) FROM users WHERE role = 'WARGA' AND status = 'AKTIF' AND LOWER(blok) = LOWER(:blok) AND LOWER(no_rumah) = LOWER(:no) AND id <> :exceptId")
    int countUnit(String blok, String no, long exceptId);

    @Query("SELECT COUNT(*) FROM users WHERE id = :id AND password_hash = :hash")
    int countPassword(long id, String hash);


    @Query("UPDATE users SET status = 'NONAKTIF' WHERE id = :id")
    void nonaktifkan(long id);

    @Query("SELECT * FROM users WHERE role = :role AND status = 'NONAKTIF' ORDER BY nama COLLATE NOCASE")
    List<UserEntity> listNonaktif(String role);

    @Query("UPDATE users SET status = 'AKTIF' WHERE id = :id")
    void aktifkan(long id);

    @Query("UPDATE users SET hp = :hp WHERE id = :id")
    void updateHp(long id, String hp);

    @Query("UPDATE users SET password_hash = :hash WHERE id = :id")
    void updatePassword(long id, String hash);

    @Query("UPDATE users SET blok = :blok, no_rumah = :no WHERE id = :id")
    void updateRumah(long id, String blok, String no);
}
