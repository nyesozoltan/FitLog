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
import hu.android.kotlinshoppinglist.touch.ShoppingTouchHelperAdapter
import kotlinx.android.synthetic.main.row_meal.view.*
import java.text.SimpleDateFormat
import java.util.Collections
import java.util.Date
import java.util.Locale

class MealAdapter(
    private val context: Context,
    items: List<MealEntry>,
    private val listener: Listener
) : RecyclerView.Adapter<MealAdapter.ViewHolder>(), ShoppingTouchHelperAdapter {

    interface Listener {
        fun onEtkezesModositasKerve(entry: MealEntry)
    }

    private val osszesLista = mutableListOf<MealEntry>()
    private val szurtLista = mutableListOf<MealEntry>()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val sdf = SimpleDateFormat("yyyy.MM.dd. HH:mm", Locale("hu", "HU"))

    private var utolsoKereses: String = ""

    init {
        osszesLista.addAll(items)
        szurtLista.addAll(items)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val row = LayoutInflater.from(parent.context).inflate(R.layout.row_meal, parent, false)
        return ViewHolder(row)
    }

    override fun getItemCount(): Int = szurtLista.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val e = szurtLista[position]

        holder.itemView.tvEtelNev.text = e.etelNev
        holder.itemView.tvKategoria.text = e.kategoria

        val feh = String.format(Locale("hu", "HU"), "%.1f", e.feherje)
        val ch = String.format(Locale("hu", "HU"), "%.1f", e.szenhidrat)
        val zs = String.format(Locale("hu", "HU"), "%.1f", e.zsir)

        holder.itemView.tvMakro.text =
            "${e.kaloria} kcal | F: ${feh}g CH: ${ch}g Zs: ${zs}g"

       // holder.itemView.tvDatum.text = sdf.format(Date(e.date))
        holder.itemView.tvMegjegyzes.text = if (e.megjegyzes.isBlank()) "-" else e.megjegyzes

        holder.itemView.btnTorles.setOnClickListener {
            deleteEntry(holder.adapterPosition)
        }

        holder.itemView.btnModositas.setOnClickListener {
            val idx = holder.adapterPosition
            if (idx != RecyclerView.NO_POSITION) {
                listener.onEtkezesModositasKerve(szurtLista[idx])
            }
        }
    }

    fun filterByEtelNev(kereses: String) {
        utolsoKereses = kereses.trim()
        val q = utolsoKereses.toLowerCase(Locale("hu", "HU"))

        szurtLista.clear()

        if (q.isBlank()) {
            szurtLista.addAll(osszesLista)
        } else {
            szurtLista.addAll(
                osszesLista.filter { it.etelNev.toLowerCase(Locale("hu", "HU")).contains(q) }
            )
        }
        notifyDataSetChanged()
    }

    fun addEntry(entry: MealEntry) {
        osszesLista.add(0, entry)

        val q = utolsoKereses.trim().toLowerCase(Locale("hu", "HU"))
        val illik = q.isBlank() || entry.etelNev.toLowerCase(Locale("hu", "HU")).contains(q)

        if (illik) {
            szurtLista.add(0, entry)
            notifyItemInserted(0)
        } else {
            notifyDataSetChanged()
        }
    }

    fun updateEntry(entry: MealEntry) {
        val id = entry.entryId

        val idxAll = indexById(osszesLista, id)
        if (idxAll >= 0) osszesLista[idxAll] = entry

        val q = utolsoKereses.trim().toLowerCase(Locale("hu", "HU"))
        val illik = q.isBlank() || entry.etelNev.toLowerCase(Locale("hu", "HU")).contains(q)

        val idxFiltered = indexById(szurtLista, id)

        if (illik) {
            if (idxFiltered >= 0) {
                szurtLista[idxFiltered] = entry
                notifyItemChanged(idxFiltered)
            } else {
                szurtLista.add(0, entry)
                notifyItemInserted(0)
            }
        } else {
            if (idxFiltered >= 0) {
                szurtLista.removeAt(idxFiltered)
                notifyItemRemoved(idxFiltered)
            } else {
                notifyDataSetChanged()
            }
        }
    }

    fun deleteEntry(position: Int) {
        if (position == RecyclerView.NO_POSITION) return
        val entryToDelete = szurtLista[position]

        Thread {
            AppDatabase.getInstance(context).mealDao().delete(entryToDelete)

            mainHandler.post {
                szurtLista.removeAt(position)

                val idxAll = indexById(osszesLista, entryToDelete.entryId)
                if (idxAll >= 0) osszesLista.removeAt(idxAll)

                notifyItemRemoved(position)
            }
        }.start()
    }

    override fun onItemDismissed(position: Int) {
        deleteEntry(position)
    }

    override fun onItemMoved(fromPosition: Int, toPosition: Int) {
        if (utolsoKereses.isNotBlank()) {
            notifyDataSetChanged()
            return
        }

        Collections.swap(szurtLista, fromPosition, toPosition)
        Collections.swap(osszesLista, fromPosition, toPosition)
        notifyItemMoved(fromPosition, toPosition)
    }

    private fun indexById(list: List<MealEntry>, id: Long?): Int {
        if (id == null) return -1
        for (i in list.indices) {
            if (list[i].entryId == id) return i
        }
        return -1
    }

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView)
}

