package hu.android.kotlinshoppinglist.data

import android.arch.persistence.room.ColumnInfo
import android.arch.persistence.room.Entity
import android.arch.persistence.room.PrimaryKey
import java.io.Serializable

@Entity(tableName = "workoutentry")
data class WorkoutEntry(
    @PrimaryKey(autoGenerate = true)
    var entryId: Long?,
    @ColumnInfo(name = "date")
    var date: Long,
    @ColumnInfo(name = "exerciseName")
    var exerciseName: String,
    @ColumnInfo(name = "weightKg")
    var weightKg: Double,
    @ColumnInfo(name = "reps")
    var reps: Int,
    @ColumnInfo(name = "sets")
    var sets: Int,
    @ColumnInfo(name = "restSec")
    var restSec: Int,
    @ColumnInfo(name = "rpe")
    var rpe: Int,
    @ColumnInfo(name = "note")
    var note: String,
    @ColumnInfo(name = "done")
    var done: Boolean
) : Serializable

