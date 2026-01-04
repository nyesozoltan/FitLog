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
import hu.android.kotlinshoppinglist.adapter.WorkoutAdapter
import hu.android.kotlinshoppinglist.data.AppDatabase
import hu.android.kotlinshoppinglist.data.WorkoutEntry
import hu.android.kotlinshoppinglist.touch.ShoppingTouchHelperCallback
import kotlinx.android.synthetic.main.fragment_edzes.*

class EdzesFragment : Fragment(),
    WorkoutEntryDialog.Handler,
    WorkoutAdapter.Listener {

    private lateinit var adapter: WorkoutAdapter
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_edzes, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        fabUjEdzes.setOnClickListener {
            WorkoutEntryDialog().show(childFragmentManager, "TAG_WORKOUT_NEW")
        }

        initRecycler()

        etKeresesEdzes.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                if (::adapter.isInitialized) {
                    adapter.filterByGyakorlat(s?.toString() ?: "")
                }
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
    }

    private fun initRecycler() {
        Thread {
            val items = AppDatabase.getInstance(requireContext()).workoutDao().findAll()

            mainHandler.post {
                adapter = WorkoutAdapter(requireContext(), items, this)
                recyclerEdzes.adapter = adapter

                val callback = ShoppingTouchHelperCallback(adapter)
                val touchHelper = ItemTouchHelper(callback)
                touchHelper.attachToRecyclerView(recyclerEdzes)
            }
        }.start()
    }

    override fun onModositasKerve(entry: WorkoutEntry) {
        val dlg = WorkoutEntryDialog()
        val b = Bundle()
        b.putSerializable(WorkoutEntryDialog.KEY_ENTRY_TO_EDIT, entry)
        dlg.arguments = b
        dlg.show(childFragmentManager, "TAG_WORKOUT_EDIT")
    }

    override fun workoutLetrehozva(entry: WorkoutEntry) {
        Thread {
            val id = AppDatabase.getInstance(requireContext()).workoutDao().insert(entry)
            entry.entryId = id

            mainHandler.post {
                adapter.addEntry(entry)
            }
        }.start()
    }

    override fun workoutModositva(entry: WorkoutEntry) {
        adapter.updateEntry(entry)

        Thread {
            AppDatabase.getInstance(requireContext()).workoutDao().update(entry)
        }.start()
    }
}
