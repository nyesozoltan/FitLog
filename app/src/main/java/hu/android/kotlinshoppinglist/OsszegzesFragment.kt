package hu.android.kotlinshoppinglist

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.support.v4.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import hu.android.kotlinshoppinglist.data.AppDatabase
import kotlinx.android.synthetic.main.fragment_osszegzes.*
import java.util.Calendar
import java.util.Locale

class OsszegzesFragment : Fragment() {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val localeHU = Locale("hu", "HU")

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        return inflater.inflate(R.layout.fragment_osszegzes, container, false)
    }

    override fun onResume() {
        super.onResume()
        frissites()
    }

    private fun napElejeMillis(ms: Long): Long {
        val c = Calendar.getInstance()
        c.timeInMillis = ms
        c.set(Calendar.HOUR_OF_DAY, 0)
        c.set(Calendar.MINUTE, 0)
        c.set(Calendar.SECOND, 0)
        c.set(Calendar.MILLISECOND, 0)
        return c.timeInMillis
    }

    private fun frissites() {
        Thread {
            val db = AppDatabase.getInstance(requireContext())

            val workoutAll = db.workoutDao().findAll()
            val mealAll = db.mealDao().findAll()
            val workoutDoneAll = workoutAll.filter { it.done }
            val now = System.currentTimeMillis()
            val oneDay = 24L * 60L * 60L * 1000L

            val todayStart = napElejeMillis(now)
            val weekStart = todayStart - 6L * oneDay
            val weekEnd = todayStart + oneDay

            val workoutsPast7Done = workoutDoneAll.filter {
                val d = napElejeMillis(it.date)
                d in weekStart until weekEnd
            }

            val todayWorkoutsDone = workoutDoneAll.count {
                napElejeMillis(it.date) == todayStart
            }

            val totalWorkoutsDone = workoutDoneAll.size
            val weeklyWorkoutsDone = workoutsPast7Done.size

            val topGyakorlatNev: String = run {
                val normNevek = workoutsPast7Done
                    .map { it.exerciseName.trim() }
                    .filter { it.isNotBlank() }

                if (normNevek.isEmpty()) {
                    "-"
                } else {
                    val counts = normNevek
                        .groupBy { it.toLowerCase(localeHU) }
                        .mapValues { it.value.size }

                    val topEntry = counts.maxBy { it.value }
                    val topKey = topEntry?.key

                    if (topKey == null) "-" else {
                        normNevek.firstOrNull { it.toLowerCase(localeHU) == topKey } ?: topKey
                    }
                }
            }

            val mealsPast7 = mealAll.filter { it.date >= (now - 7L * oneDay) }
            val totalMeals = mealAll.size
            val todayCalories = mealAll.filter { it.date >= todayStart }.sumBy { it.kaloria }
            val weeklyCalories = mealsPast7.sumBy { it.kaloria }

            val topEtelNev: String = run {
                val normNevek = mealsPast7
                    .map { it.etelNev.trim() }
                    .filter { it.isNotBlank() }

                if (normNevek.isEmpty()) {
                    "-"
                } else {
                    val counts = normNevek
                        .groupBy { it.toLowerCase(localeHU) }
                        .mapValues { it.value.size }

                    val topEntry = counts.maxBy { it.value }
                    val topKey = topEntry?.key

                    if (topKey == null) "-" else {
                        normNevek.firstOrNull { it.toLowerCase(localeHU) == topKey } ?: topKey
                    }
                }
            }

            mainHandler.post {
                tvOsszesEdzes.text = "Összes gyakorlat: $totalWorkoutsDone"
                tvHetiEdzes.text = "Utolsó 7 nap gyakorlatai: $weeklyWorkoutsDone"
                tvMaiEdzes.text = "Mai gyakorlatok: $todayWorkoutsDone"
                tvTopGyakorlat.text = "Top gyakorlat (utolsó 7 nap): $topGyakorlatNev"

                tvOsszesEtkezes.text = "Összes étel: $totalMeals"
                tvMaiKaloria.text = "Mai össz kalória: $todayCalories kcal"
                tvHetiKaloria.text = "Utolsó 7 nap össz kalória: $weeklyCalories kcal"
                tvTopEtel.text = "Top étel (7 nap): $topEtelNev"
            }
        }.start()
    }
}

