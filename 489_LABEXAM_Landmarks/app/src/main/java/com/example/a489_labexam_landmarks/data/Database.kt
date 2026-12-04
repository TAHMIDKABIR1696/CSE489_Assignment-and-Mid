package com.example.landmarks.data

import android.content.Context
import androidx.lifecycle.LiveData
import androidx.room.*

@Dao
interface LandmarkDao {
    @Query("SELECT * FROM landmarks")
    fun observeAll(): LiveData<List<LandmarkEntity>>

    @Query("DELETE FROM landmarks")
    suspend fun clear()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<LandmarkEntity>)

    @Query("DELETE FROM landmarks WHERE id = :id")
    suspend fun deleteById(id: Int)
}

@Dao
interface VisitDao {
    @Query("SELECT * FROM visits ORDER BY createdAt DESC LIMIT 100")
    fun observeAll(): LiveData<List<VisitEntity>>

    @Insert
    suspend fun insert(v: VisitEntity): Long

    @Update
    suspend fun update(v: VisitEntity)

    @Query("SELECT * FROM visits WHERE status = :status ORDER BY createdAt ASC")
    suspend fun getByStatus(status: String): List<VisitEntity>
}

@Database(entities = [LandmarkEntity::class, VisitEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun landmarkDao(): LandmarkDao
    abstract fun visitDao(): VisitDao

    companion object {
        fun create(ctx: Context): AppDatabase =
            Room.databaseBuilder(ctx.applicationContext, AppDatabase::class.java, "landmarks.db").build()
    }
}