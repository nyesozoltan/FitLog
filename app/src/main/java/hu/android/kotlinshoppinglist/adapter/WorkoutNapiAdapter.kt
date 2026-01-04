package hu.android.kotlinshoppinglist.adapter

import android.content.Context
import android.graphics.Paint
import android.os.Handler
import android.os.Looper
import android.support.v7.widget.RecyclerView
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.TextView
import hu.android.kotlinshoppinglist.R
import hu.android.kotlinshoppinglist.data.AppDatabase
import hu.android.kotlinshoppinglist.data.WorkoutEntry
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class WorkoutNapiAdapter(
    private val context: Context,
    private val lista: MutableList<WorkoutEntry>,
    private val listener: Listener
) : RecyclerView.Adapter<WorkoutNapiAdapter.ViewHolder>() {

    interface Listener {
        fun onModositasKerve(entry: WorkoutEntry)
        fun onListaValtozott() { }
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private val localeHU = Locale("hu", "HU")
    private val sdf = SimpleDateFormat("yyyy.MM.dd. HH:mm", localeHU)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val row = LayoutInflater.from(parent.context).inflate(R.layout.row_workout, parent, false)
        return ViewHolder(row)
    }

    override fun getItemCount(): Int = lista.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val e = lista[position]

        holder.tvGyakorlat.text = e.exerciseName

        holder.tvChipSuly.text = String.format(localeHU, "%.1f kg", e.weightKg)
        holder.tvChipSorozat.text = "${e.sets}×${e.reps}"
        holder.tvChipPiheno.text = "${e.restSec} mp"
        holder.tvChipRpe.text = if (e.rpe > 0) "RPE ${e.rpe}" else "RPE -"

        holder.tvDatum.text = sdf.format(Date(e.date))
        holder.tvMegjegyzes.text = if (e.note.isBlank()) "-" else e.note

        applyDoneStyle(holder, e.done)

        holder.cbKesz.setOnCheckedChangeListener(null)
        holder.cbKesz.isChecked = e.done
        holder.cbKesz.setOnCheckedChangeListener { _, isChecked ->
            e.done = isChecked
            applyDoneStyle(holder, isChecked)

            Thread {
                AppDatabase.getInstance(context).workoutDao().update(e)
                mainHandler.post { listener.onListaValtozott() }
            }.start()
        }

        holder.btnModositas.setOnClickListener {
            val idx = holder.adapterPosition
            if (idx != RecyclerView.NO_POSITION) {
                listener.onModositasKerve(lista[idx])
            }
        }

        holder.btnTorles.setOnClickListener {
            val idx = holder.adapterPosition
            if (idx == RecyclerView.NO_POSITION) return@setOnClickListener
            torles(idx)
        }
    }

    private fun applyDoneStyle(holder: ViewHolder, done: Boolean) {
        holder.workoutContainer.isSelected = done
        holder.workoutContainer.isActivated = done

        if (done) {
            holder.tvGyakorlat.paintFlags =
                holder.tvGyakorlat.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
            holder.itemView.alpha = 0.92f
        } else {
            holder.tvGyakorlat.paintFlags =
                holder.tvGyakorlat.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
            holder.itemView.alpha = 1.0f
        }
    }

    private fun torles(position: Int) {
        val entryToDelete = lista[position]

        Thread {
            AppDatabase.getInstance(context).workoutDao().delete(entryToDelete)

            mainHandler.post {
                lista.removeAt(position)
                notifyItemRemoved(position)
                listener.onListaValtozott()
            }
        }.start()
    }

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val workoutContainer: LinearLayout = itemView.findViewById(R.id.workoutContainer)

        val tvGyakorlat: TextView = itemView.findViewById(R.id.tvGyakorlat)
        val cbKesz: CheckBox = itemView.findViewById(R.id.cbKesz)

        val tvChipSuly: TextView = itemView.findViewById(R.id.tvChipSuly)
        val tvChipSorozat: TextView = itemView.findViewById(R.id.tvChipSorozat)
        val tvChipPiheno: TextView = itemView.findViewById(R.id.tvChipPiheno)
        val tvChipRpe: TextView = itemView.findViewById(R.id.tvChipRpe)

        val tvDatum: TextView = itemView.findViewById(R.id.tvDatum)
        val tvMegjegyzes: TextView = itemView.findViewById(R.id.tvMegjegyzes)

        val btnModositas: Button = itemView.findViewById(R.id.btnModositas)
        val btnTorles: Button = itemView.findViewById(R.id.btnTorles)
    }
}


