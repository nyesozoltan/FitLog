package hu.android.kotlinshoppinglist.data

import android.arch.persistence.room.*

@Dao
interface MealDao {

    @Query("SELECT * FROM etelnaplo ORDER BY datum DESC")
    fun findAll(): List<MealEntry>

    @Insert
    fun insert(entry: MealEntry): Long

    @Update
    fun update(entry: MealEntry)

    @Delete
    fun delete(entry: MealEntry)
}
