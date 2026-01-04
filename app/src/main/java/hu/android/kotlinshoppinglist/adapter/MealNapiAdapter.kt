package hu.android.kotlinshoppinglist.adapter

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.support.v7.widget.RecyclerView
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import hu.android.kotlinshoppinglist.R
import hu.android.kotlinshoppinglist.data.AppDatabase
import hu.android.kotlinshoppinglist.data.MealEntry
import kotlinx.android.synthetic.main.row_meal.view.*
import kotlinx.android.synthetic.main.row_meal_header.view.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MealNapiAdapter(
    private val context: Context,
    private val dayListRef: MutableList<MealEntry>,
    private val listener: Listener
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    interface Listener {
        fun onModositasKerve(entry: MealEntry)
        fun onEntryTorolve(entry: MealEntry)
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private val localeHU = Locale("hu", "HU")
    private val sdf = SimpleDateFormat("yyyy.MM.dd. HH:mm", localeHU)

    private val categoryOrder = listOf("Reggeli", "Tízórai", "Ebéd", "Uzsonna", "Vacsora")

    sealed class Row {
        data class Header(val title: String) : Row()
        data class Item(val entry: MealEntry) : Row()
    }

    private val rows = mutableListOf<Row>()

    init {
        rebuildRows()
    }

    fun rebuildRows() {
        rows.clear()

        val groups = dayListRef.groupBy { it.kategoria.trim() }

        for (cat in categoryOrder) {
            val list = groups[cat].orEmpty()
            if (list.isNotEmpty()) {
                val kcalSum = list.sumBy { it.kaloria }
                rows.add(Row.Header("$cat (${list.size}) – $kcalSum kcal"))
                list.forEach { rows.add(Row.Item(it)) }
            }
        }

        val others = groups.keys
            .filter { it.isNotBlank() && !categoryOrder.any { c -> c.equals(it, ignoreCase = true) } }
            .sorted()

        for (cat in others) {
            val list = groups[cat].orEmpty()
            if (list.isNotEmpty()) {
                val kcalSum = list.sumBy { it.kaloria }
                rows.add(Row.Header("$cat (${list.size}) – $kcalSum kcal"))
                list.forEach { rows.add(Row.Item(it)) }
            }
        }

        notifyDataSetChanged()
    }

    override fun getItemViewType(position: Int): Int {
        return when (rows[position]) {
            is Row.Header -> 0
            is Row.Item -> 1
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return if (viewType == 0) {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.row_meal_header, parent, false)
            HeaderVH(v)
        } else {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.row_meal, parent, false)
            ItemVH(v)
        }
    }

    override fun getItemCount(): Int = rows.size

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val r = rows[position]) {
            is Row.Header -> {
                val h = holder as HeaderVH
                h.itemView.tvMealHeader.text = r.title
            }
            is Row.Item -> {
                val h = holder as ItemVH
                val e = r.entry

                h.itemView.tvEtelNev.text = e.etelNev

                h.itemView.tvKategoria.visibility = View.GONE

                val feh = String.format(localeHU, "%.1f", e.feherje)
                val ch = String.format(localeHU, "%.1f", e.szenhidrat)
                val zs = String.format(localeHU, "%.1f", e.zsir)

                h.itemView.tvMakro.text = "${e.kaloria} kcal | F: ${feh}g CH: ${ch}g Zs: ${zs}g"
               // h.itemView.tvDatum.text = sdf.format(Date(e.date))
                h.itemView.tvMegjegyzes.text = if (e.megjegyzes.isBlank()) "-" else e.megjegyzes

                h.itemView.btnModositas.setOnClickListener {
                    listener.onModositasKerve(e)
                }

                h.itemView.btnTorles.setOnClickListener {
                    torles(e)
                }
            }
        }
    }

    private fun torles(entry: MealEntry) {
        Thread {
            AppDatabase.getInstance(context).mealDao().delete(entry)

            mainHandler.post {
                val idx = dayListRef.indexOfFirst { it.entryId == entry.entryId }
                if (idx >= 0) dayListRef.removeAt(idx)
                rebuildRows()
                listener.onEntryTorolve(entry)
            }
        }.start()
    }

    class HeaderVH(itemView: View) : RecyclerView.ViewHolder(itemView)
    class ItemVH(itemView: View) : RecyclerView.ViewHolder(itemView)
}
