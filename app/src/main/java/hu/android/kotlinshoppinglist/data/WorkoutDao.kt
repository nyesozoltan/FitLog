package hu.android.kotlinshoppinglist.data

import android.arch.persistence.room.Dao
import android.arch.persistence.room.Delete
import android.arch.persistence.room.Insert
import android.arch.persistence.room.Query
import android.arch.persistence.room.Update

@Dao
interface WorkoutDao {

    @Query("SELECT * FROM workoutentry ORDER BY date DESC")
    fun findAll(): List<WorkoutEntry>

    @Query("SELECT * FROM workoutentry WHERE date >= :from AND date < :to ORDER BY date DESC")
    fun findByDateRange(from: Long, to: Long): List<WorkoutEntry>

    @Insert
    fun insert(entry: WorkoutEntry): Long

    @Delete
    fun delete(entry: WorkoutEntry)

    @Update
    fun update(entry: WorkoutEntry)
}
