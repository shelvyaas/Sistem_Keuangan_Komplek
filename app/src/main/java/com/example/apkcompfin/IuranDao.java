package com.example.apkcompfin;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface IuranDao {
    @Insert
    long insert(IuranEntity i);

    @Update
    int update(IuranEntity i);

    @Query("SELECT * FROM iuran ORDER BY periode_key DESC")
    List<IuranEntity> all();

    @Query("SELECT * FROM iuran WHERE periode = :periode LIMIT 1")
    IuranEntity byPeriode(String periode);

    @Query("DELETE FROM iuran WHERE id = :id")
    void delete(long id);
}
