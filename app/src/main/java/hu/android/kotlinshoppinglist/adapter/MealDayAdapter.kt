package hu.android.kotlinshoppinglist.adapter

import android.content.Context
import android.support.v7.widget.LinearLayoutManager
import android.support.v7.widget.RecyclerView
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import hu.android.kotlinshoppinglist.R
import hu.android.kotlinshoppinglist.data.AppDatabase
import hu.android.kotlinshoppinglist.data.MealEntry
import hu.android.kotlinshoppinglist.touch.ShoppingTouchHelperAdapter
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Collections
import java.util.Locale

class MealDayAdapter(
    private val context: Context,
    items: List<MealEntry>,
    private val listener: Listener
) : RecyclerView.Adapter<MealDayAdapter.DayViewHolder>(), ShoppingTouchHelperAdapter {

    interface Listener {
        fun onEtkezesModositasKerve(entry: MealEntry)
    }

    private val osszesBejegyzes = mutableListOf<MealEntry>()
    private val napok = mutableListOf<NapCsoport>()
    private val nyitottNapok = mutableSetOf<Long>()
    private var aktualisKereses: String = ""

    private val localeHU = Locale("hu", "HU")
    private val sdfNap = SimpleDateFormat("yyyy.MM.dd. (EEEE)", localeHU)

    data class NapCsoport(
        val napStart: Long,
        val cim: String,
        val lista: MutableList<MealEntry>
    )

    init {
        osszesBejegyzes.addAll(items)
        ujraepitCsoportok(osszesBejegyzes)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DayViewHolder {
        val row = LayoutInflater.from(parent.context).inflate(R.layout.row_edzesnap, parent, false)
        return DayViewHolder(row)
    }

    override fun getItemCount(): Int = napok.size

    override fun onBindViewHolder(holder: DayViewHolder, position: Int) {
        val nap = napok[position]
        val nyitva = nyitottNapok.contains(nap.napStart)

        holder.tvNapDatum.text = nap.cim

        val kcalSum = nap.lista.sumBy { it.kaloria }
        holder.tvNapStat.text = "Tételek: ${nap.lista.size} | Össz: $kcalSum kcal"

        holder.recyclerNap.visibility = if (nyitva) View.VISIBLE else View.GONE
        holder.tvNyil.text = if (nyitva) "▴" else "▾"

        holder.napHeader.setOnClickListener {
            val idx = holder.adapterPosition
            if (idx == RecyclerView.NO_POSITION) return@setOnClickListener

            val day = napok[idx]
            if (nyitottNapok.contains(day.napStart)) nyitottNapok.remove(day.napStart)
            else nyitottNapok.add(day.napStart)

            notifyItemChanged(idx)
        }

        holder.recyclerNap.layoutManager = LinearLayoutManager(context)
        holder.recyclerNap.adapter = MealNapiAdapter(
            context = context,
            dayListRef = nap.lista,
            listener = object : MealNapiAdapter.Listener {
                override fun onModositasKerve(entry: MealEntry) {
                    listener.onEtkezesModositasKerve(entry)
                }

                override fun onEntryTorolve(entry: MealEntry) {
                    osszesBejegyzes.removeAll { it.entryId == entry.entryId }

                    val idxDay = napok.indexOfFirst { it.napStart == nap.napStart }
                    if (idxDay >= 0) {
                        if (napok[idxDay].lista.isEmpty()) {
                            nyitottNapok.remove(nap.napStart)
                            napok.removeAt(idxDay)
                            notifyDataSetChanged()
                        } else {
                            notifyItemChanged(idxDay)
                        }
                    }
                }
            }
        )
    }

    // keresés ételnévre
    fun filterByEtelNev(kereses: String) {
        aktualisKereses = kereses.trim()
        val q = aktualisKereses.toLowerCase(localeHU)

        if (q.isBlank()) {
            ujraepitCsoportok(osszesBejegyzes)
        } else {
            val szurt = osszesBejegyzes.filter {
                it.etelNev.toLowerCase(localeHU).contains(q)
            }
            ujraepitCsoportok(szurt)
        }
        notifyDataSetChanged()
    }

    fun addEntry(entry: MealEntry) {
        osszesBejegyzes.add(0, entry)

        if (aktualisKereses.isNotBlank()) {
            val q = aktualisKereses.toLowerCase(localeHU)
            if (!entry.etelNev.toLowerCase(localeHU).contains(q)) return
        }

        val napStart = napElejeMillis(entry.date)
        val idx = napok.indexOfFirst { it.napStart == napStart }

        if (idx >= 0) {
            napok[idx].lista.add(0, entry)
            notifyItemChanged(idx)
        } else {
            napok.add(0, NapCsoport(napStart, napCim(napStart), mutableListOf(entry)))
            notifyDataSetChanged()
        }
    }

    fun updateEntry(entry: MealEntry) {
        val idxAll = osszesBejegyzes.indexOfFirst { it.entryId == entry.entryId }
        if (idxAll >= 0) osszesBejegyzes[idxAll] = entry

        // stabil: rebuild az aktuális szűréssel
        filterByEtelNev(aktualisKereses)
    }

    private fun ujraepitCsoportok(lista: List<MealEntry>) {
        napok.clear()

        val map = linkedMapOf<Long, MutableList<MealEntry>>()
        for (e in lista) {
            val napStart = napElejeMillis(e.date)
            val l = map.getOrPut(napStart) { mutableListOf() }
            l.add(e)
        }

        val keysDesc = map.keys.sortedDescending()
        for (k in keysDesc) {
            napok.add(NapCsoport(k, napCim(k), map[k]!!))
        }

        if (aktualisKereses.isNotBlank()) nyitottNapok.clear()
    }

    private fun napCim(napStart: Long): String {
        val c = Calendar.getInstance(localeHU)
        c.timeInMillis = napStart
        return sdfNap.format(c.time)
    }

    private fun napElejeMillis(ts: Long): Long {
        val c = Calendar.getInstance(localeHU)
        c.timeInMillis = ts
        c.set(Calendar.HOUR_OF_DAY, 0)
        c.set(Calendar.MINUTE, 0)
        c.set(Calendar.SECOND, 0)
        c.set(Calendar.MILLISECOND, 0)
        return c.timeInMillis
    }

    // Swipe nap törlés: törli a nap összes tételét
    override fun onItemDismissed(position: Int) {
        if (position == RecyclerView.NO_POSITION) return
        if (position < 0 || position >= napok.size) return

        val napStart = napok[position].napStart

        val toDelete = osszesBejegyzes.filter { napElejeMillis(it.date) == napStart }

        nyitottNapok.remove(napStart)
        napok.removeAt(position)
        osszesBejegyzes.removeAll { napElejeMillis(it.date) == napStart }
        notifyItemRemoved(position)

        Thread {
            val dao = AppDatabase.getInstance(context).mealDao()
            for (e in toDelete) dao.delete(e)
        }.start()
    }

    override fun onItemMoved(fromPosition: Int, toPosition: Int) {
        if (fromPosition == RecyclerView.NO_POSITION || toPosition == RecyclerView.NO_POSITION) return
        if (fromPosition < 0 || toPosition < 0) return
        if (fromPosition >= napok.size || toPosition >= napok.size) return

        Collections.swap(napok, fromPosition, toPosition)
        notifyItemMoved(fromPosition, toPosition)
    }

    class DayViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val napHeader: LinearLayout = itemView.findViewById(R.id.napHeader)
        val tvNapDatum: TextView = itemView.findViewById(R.id.tvNapDatum)
        val tvNapStat: TextView = itemView.findViewById(R.id.tvNapStat)
        val tvNyil: TextView = itemView.findViewById(R.id.tvNyil)
        val recyclerNap: RecyclerView = itemView.findViewById(R.id.recyclerNap)
    }
}
