package hu.android.kotlinshoppinglist

import android.app.DatePickerDialog
import android.app.Dialog
import android.content.Context
import android.os.Bundle
import android.support.v4.app.DialogFragment
import android.support.v7.app.AlertDialog
import android.widget.Button
import android.widget.EditText
import hu.android.kotlinshoppinglist.data.WorkoutEntry
import kotlinx.android.synthetic.main.dialog_workout.view.*
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class WorkoutEntryDialog : DialogFragment() {

    interface Handler {
        fun workoutLetrehozva(entry: WorkoutEntry)
        fun workoutModositva(entry: WorkoutEntry)
    }

    companion object {
        const val KEY_ENTRY_TO_EDIT = "KEY_ENTRY_TO_EDIT"
        const val KEY_DEFAULT_DAY = "KEY_DEFAULT_DAY"
    }

    private lateinit var handler: Handler
    private lateinit var btnEdzesNap: Button
    private lateinit var etGyakorlat: EditText
    private lateinit var etSuly: EditText
    private lateinit var etIsmetles: EditText
    private lateinit var etSorozat: EditText
    private lateinit var etPiheno: EditText
    private lateinit var etRpe: EditText
    private lateinit var etMegjegyzes: EditText
    private val localeHU = Locale("hu", "HU")
    private val sdfNap = SimpleDateFormat("yyyy.MM.dd.", localeHU)
    private var selectedDayStart: Long = -1L

    override fun onAttach(context: Context?) {
        super.onAttach(context)

        val pf = parentFragment
        handler = when {
            pf is Handler -> pf
            context is Handler -> context
            else -> throw RuntimeException("Sem a parentFragment, sem az Activity nem implementálja a WorkoutEntryDialog.Handler interfészt!")
        }
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val builder = AlertDialog.Builder(requireContext())
        val root = requireActivity().layoutInflater.inflate(R.layout.dialog_workout, null)

        btnEdzesNap = root.btnEdzesNap
        etGyakorlat = root.etGyakorlat
        etSuly = root.etSuly
        etIsmetles = root.etIsmetles
        etSorozat = root.etSorozat
        etPiheno = root.etPiheno
        etRpe = root.etRpe
        etMegjegyzes = root.etMegjegyzes
        builder.setView(root)

        val entryToEdit = arguments?.getSerializable(KEY_ENTRY_TO_EDIT) as? WorkoutEntry

        selectedDayStart = if (entryToEdit != null) {
            dayStartMillis(entryToEdit.date)
        } else {
            val def = arguments?.getLong(KEY_DEFAULT_DAY, -1L) ?: -1L
            if (def > 0L) def else dayStartMillis(System.currentTimeMillis())
        }
        updateDayButtonText()

        btnEdzesNap.setOnClickListener {
            val c = Calendar.getInstance(localeHU)
            c.timeInMillis = if (selectedDayStart > 0L) selectedDayStart else System.currentTimeMillis()

            val y = c.get(Calendar.YEAR)
            val m = c.get(Calendar.MONTH)
            val d = c.get(Calendar.DAY_OF_MONTH)

            DatePickerDialog(requireContext(), { _, year, month, dayOfMonth ->
                val sel = Calendar.getInstance(localeHU)
                sel.set(Calendar.YEAR, year)
                sel.set(Calendar.MONTH, month)
                sel.set(Calendar.DAY_OF_MONTH, dayOfMonth)
                sel.set(Calendar.HOUR_OF_DAY, 0)
                sel.set(Calendar.MINUTE, 0)
                sel.set(Calendar.SECOND, 0)
                sel.set(Calendar.MILLISECOND, 0)

                selectedDayStart = sel.timeInMillis
                updateDayButtonText()
            }, y, m, d).show()
        }

        if (entryToEdit == null) {
            builder.setTitle("Új edzés bejegyzés")
        } else {
            builder.setTitle("Edzés bejegyzés szerkesztése")
            etGyakorlat.setText(entryToEdit.exerciseName)
            etSuly.setText(entryToEdit.weightKg.toString())
            etIsmetles.setText(entryToEdit.reps.toString())
            etSorozat.setText(entryToEdit.sets.toString())
            etPiheno.setText(entryToEdit.restSec.toString())
            etRpe.setText(entryToEdit.rpe.toString())
            etMegjegyzes.setText(entryToEdit.note)
        }

        builder.setPositiveButton("OK") { _, _ -> }
        builder.setNegativeButton("Mégse", null)

        return builder.create()
    }

    override fun onResume() {
        super.onResume()

        val alertDialog = dialog as AlertDialog
        val positiveButton = alertDialog.getButton(Dialog.BUTTON_POSITIVE)

        positiveButton.setOnClickListener {
            if (etGyakorlat.text.isNullOrBlank()) {
                etGyakorlat.error = "Kötelező mező"
                return@setOnClickListener
            }

            val suly = etSuly.text.toString().trim().replace(',', '.').toDoubleOrNull() ?: 0.0
            val ismetles = etIsmetles.text.toString().trim().toIntOrNull() ?: 0
            val sorozat = etSorozat.text.toString().trim().toIntOrNull() ?: 0
            val piheno = etPiheno.text.toString().trim().toIntOrNull() ?: 0
            val rpe = etRpe.text.toString().trim().toIntOrNull() ?: 0
            val megjegyzes = etMegjegyzes.text.toString()

            val entryToEdit = arguments?.getSerializable(KEY_ENTRY_TO_EDIT) as? WorkoutEntry

            val datum = if (selectedDayStart > 0L) {
                middayOf(selectedDayStart)
            } else {
                System.currentTimeMillis()
            }

            if (entryToEdit == null) {
                val newEntry = WorkoutEntry(
                    entryId = null,
                    date = datum,
                    exerciseName = etGyakorlat.text.toString(),
                    weightKg = suly,
                    reps = ismetles,
                    sets = sorozat,
                    restSec = piheno,
                    rpe = rpe,
                    note = megjegyzes,
                    done = false
                )
                handler.workoutLetrehozva(newEntry)
            } else {
                entryToEdit.exerciseName = etGyakorlat.text.toString()
                entryToEdit.weightKg = suly
                entryToEdit.reps = ismetles
                entryToEdit.sets = sorozat
                entryToEdit.restSec = piheno
                entryToEdit.rpe = rpe
                entryToEdit.note = megjegyzes
                entryToEdit.date = datum
                handler.workoutModositva(entryToEdit)
            }

            alertDialog.dismiss()
        }
    }

    private fun updateDayButtonText() {
        btnEdzesNap.text = if (selectedDayStart > 0L) {
            sdfNap.format(Date(selectedDayStart))
        } else {
            "Dátum kiválasztása"
        }
    }

    private fun dayStartMillis(ts: Long): Long {
        val c = Calendar.getInstance(localeHU)
        c.timeInMillis = ts
        c.set(Calendar.HOUR_OF_DAY, 0)
        c.set(Calendar.MINUTE, 0)
        c.set(Calendar.SECOND, 0)
        c.set(Calendar.MILLISECOND, 0)
        return c.timeInMillis
    }

    private fun middayOf(dayStart: Long): Long {
        return dayStart + 12L * 60L * 60L * 1000L
    }
}
