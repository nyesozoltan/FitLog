package hu.android.kotlinshoppinglist.data

import android.arch.persistence.room.ColumnInfo
import android.arch.persistence.room.Entity
import android.arch.persistence.room.PrimaryKey
import java.io.Serializable

@Entity(tableName = "etelnaplo")
data class MealEntry(
    @PrimaryKey(autoGenerate = true) var entryId: Long?,

    @ColumnInfo(name = "datum") var date: Long,

    @ColumnInfo(name = "kategoria") var kategoria: String,

    @ColumnInfo(name = "etel_nev") var etelNev: String,

    @ColumnInfo(name = "kaloria") var kaloria: Int,

    @ColumnInfo(name = "feherje") var feherje: Double,

    @ColumnInfo(name = "szenhidrat") var szenhidrat: Double,

    @ColumnInfo(name = "zsir") var zsir: Double,

    @ColumnInfo(name = "megjegyzes") var megjegyzes: String
) : Serializable
