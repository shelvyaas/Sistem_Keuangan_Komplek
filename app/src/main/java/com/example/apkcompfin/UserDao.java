package com.example.apkcompfin;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface UserDao {

    @Insert
    void insertAll(List<UserEntity> users);

    @Query("SELECT * FROM users WHERE LOWER(email) = LOWER(:email)  AND password = :password LIMIT 1")
    UserEntity login(String email, String password);
}