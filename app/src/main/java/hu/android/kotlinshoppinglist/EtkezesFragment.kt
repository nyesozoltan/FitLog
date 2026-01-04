package hu.android.kotlinshoppinglist

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.support.v4.app.Fragment
import android.support.v7.widget.helper.ItemTouchHelper
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import hu.android.kotlinshoppinglist.adapter.MealDayAdapter
import hu.android.kotlinshoppinglist.data.AppDatabase
import hu.android.kotlinshoppinglist.data.MealEntry
import hu.android.kotlinshoppinglist.touch.ShoppingTouchHelperCallback
import kotlinx.android.synthetic.main.fragment_etkezes.*

class EtkezesFragment : Fragment(),
    MealEntryDialog.Handler,
    MealDayAdapter.Listener {

    private lateinit var adapter: MealDayAdapter
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        return inflater.inflate(R.layout.fragment_etkezes, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        fabUjEtkezes.setOnClickListener {
            MealEntryDialog().show(childFragmentManager, "TAG_MEAL_NEW")
        }

        initRecycler()

        etKeresesEtkezes.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                if (::adapter.isInitialized) adapter.filterByEtelNev(s?.toString() ?: "")
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
    }

    private fun initRecycler() {
        Thread {
            val entries = AppDatabase.getInstance(requireContext()).mealDao().findAll()

            mainHandler.post {
                adapter = MealDayAdapter(requireContext(), entries, this)
                recyclerEtkezes.adapter = adapter

                val callback = ShoppingTouchHelperCallback(adapter)
                val touchHelper = ItemTouchHelper(callback)
                touchHelper.attachToRecyclerView(recyclerEtkezes)
            }
        }.start()
    }

    override fun onEtkezesModositasKerve(entry: MealEntry) {
        val dlg = MealEntryDialog()
        val b = Bundle()
        b.putSerializable(MealEntryDialog.KEY_MEAL_TO_EDIT, entry)
        dlg.arguments = b
        dlg.show(childFragmentManager, "TAG_MEAL_EDIT")
    }

    override fun etkezesLetrehozva(entry: MealEntry) {
        Thread {
            val id = AppDatabase.getInstance(requireContext()).mealDao().insert(entry)
            entry.entryId = id

            mainHandler.post {
                adapter.addEntry(entry)
            }
        }.start()
    }

    override fun etkezesModositva(entry: MealEntry) {
        adapter.updateEntry(entry)

        Thread {
            AppDatabase.getInstance(requireContext()).mealDao().update(entry)
        }.start()
    }
}

