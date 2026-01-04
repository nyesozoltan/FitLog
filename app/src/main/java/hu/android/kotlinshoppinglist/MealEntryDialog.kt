package hu.android.kotlinshoppinglist

import android.app.DatePickerDialog
import android.app.Dialog
import android.content.Context
import android.os.Bundle
import android.support.v4.app.DialogFragment
import android.support.v7.app.AlertDialog
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import hu.android.kotlinshoppinglist.data.MealEntry
import kotlinx.android.synthetic.main.dialog_meal.view.*
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class MealEntryDialog : DialogFragment() {

    interface Handler {
        fun etkezesLetrehozva(entry: MealEntry)
        fun etkezesModositva(entry: MealEntry)
    }

    companion object {
        const val KEY_MEAL_TO_EDIT = "KEY_MEAL_TO_EDIT"
    }

    private lateinit var handler: Handler

    private lateinit var btnEtkezesNap: Button
    private lateinit var spKategoria: Spinner

    private lateinit var etEtelNev: EditText
    private lateinit var etKaloria: EditText
    private lateinit var etFeherje: EditText
    private lateinit var etSzenhidrat: EditText
    private lateinit var etZsir: EditText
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
            else -> throw RuntimeException("Sem a parentFragment, sem az Activity nem implementálja a MealEntryDialog.Handler interfészt!")
        }
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val builder = AlertDialog.Builder(requireContext())
        val root = requireActivity().layoutInflater.inflate(R.layout.dialog_meal, null)

        btnEtkezesNap = root.btnEtkezesNap
        spKategoria = root.spKategoria

        etEtelNev = root.etEtelNev
        etKaloria = root.etKaloria
        etFeherje = root.etFeherje
        etSzenhidrat = root.etSzenhidrat
        etZsir = root.etZsir
        etMegjegyzes = root.etMegjegyzes

        builder.setView(root)

        val toEdit = arguments?.getSerializable(KEY_MEAL_TO_EDIT) as? MealEntry

        selectedDayStart = if (toEdit != null) dayStartMillis(toEdit.date)
        else dayStartMillis(System.currentTimeMillis())
        updateDayButtonText()

        btnEtkezesNap.setOnClickListener {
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

        if (toEdit == null) {
            builder.setTitle("Új étkezés")
            spKategoria.setSelection(0)
        } else {
            builder.setTitle("Étkezés szerkesztése")
            etEtelNev.setText(toEdit.etelNev)
            etKaloria.setText(toEdit.kaloria.toString())
            etFeherje.setText(toEdit.feherje.toString())
            etSzenhidrat.setText(toEdit.szenhidrat.toString())
            etZsir.setText(toEdit.zsir.toString())
            etMegjegyzes.setText(toEdit.megjegyzes)

            val cats = resources.getStringArray(R.array.meal_categories)
            val idx = cats.indexOfFirst { it.equals(toEdit.kategoria, ignoreCase = true) }
            spKategoria.setSelection(if (idx >= 0) idx else 0)
        }

        builder.setPositiveButton("OK") { _, _ -> }
        builder.setNegativeButton("Mégse", null)

        return builder.create()
    }

    override fun onResume() {
        super.onResume()

        val alert = dialog as AlertDialog
        val okBtn = alert.getButton(Dialog.BUTTON_POSITIVE)

        okBtn.setOnClickListener {
            if (etEtelNev.text.isNullOrBlank()) {
                etEtelNev.error = "Kötelező mező"
                return@setOnClickListener
            }

            val kal = etKaloria.text.toString().trim().toIntOrNull() ?: 0
            val feh = etFeherje.text.toString().trim().replace(',', '.').toDoubleOrNull() ?: 0.0
            val ch = etSzenhidrat.text.toString().trim().replace(',', '.').toDoubleOrNull() ?: 0.0
            val zs = etZsir.text.toString().trim().replace(',', '.').toDoubleOrNull() ?: 0.0
            val megj = etMegjegyzes.text.toString()
            val kategoria = spKategoria.selectedItem?.toString() ?: "Reggeli"
            val toEdit = arguments?.getSerializable(KEY_MEAL_TO_EDIT) as? MealEntry

            val dateMillis = if (selectedDayStart > 0L) {
                if (toEdit == null) {
                    val now = System.currentTimeMillis()
                    selectedDayStart + (now - dayStartMillis(now))
                } else {
                    selectedDayStart + (toEdit.date - dayStartMillis(toEdit.date))
                }
            } else {
                System.currentTimeMillis()
            }

            if (toEdit == null) {
                val newEntry = MealEntry(
                    entryId = null,
                    date = dateMillis,
                    kategoria = kategoria,
                    etelNev = etEtelNev.text.toString(),
                    kaloria = kal,
                    feherje = feh,
                    szenhidrat = ch,
                    zsir = zs,
                    megjegyzes = megj
                )
                handler.etkezesLetrehozva(newEntry)
            } else {
                toEdit.date = dateMillis
                toEdit.kategoria = kategoria
                toEdit.etelNev = etEtelNev.text.toString()
                toEdit.kaloria = kal
                toEdit.feherje = feh
                toEdit.szenhidrat = ch
                toEdit.zsir = zs
                toEdit.megjegyzes = megj

                handler.etkezesModositva(toEdit)
            }

            alert.dismiss()
        }
    }

    private fun updateDayButtonText() {
        btnEtkezesNap.text = if (selectedDayStart > 0L) {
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
}
