package hu.android.kotlinshoppinglist

import android.os.Bundle
import android.support.v4.app.Fragment
import android.support.v4.app.FragmentManager
import android.support.v7.app.AppCompatActivity
import kotlinx.android.synthetic.main.activity_main.*

class MainActivity : AppCompatActivity() {

    companion object {
        private const val TAG_EDZES = "EDZES"
        private const val TAG_ETKEZES = "ETKEZES"
        private const val TAG_OSSZEGZES = "OSSZEGZES"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        setSupportActionBar(toolbar)

        if (savedInstanceState == null) {
            openRootFragment(EdzesFragment(), TAG_EDZES)
        }

        bottomNav.setOnNavigationItemSelectedListener { item ->
            supportFragmentManager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)

            when (item.itemId) {
                R.id.menu_edzes -> {
                    openRootFragment(EdzesFragment(), TAG_EDZES)
                    true
                }
                R.id.menu_etkezes -> {
                    openRootFragment(EtkezesFragment(), TAG_ETKEZES)
                    true
                }
                R.id.menu_osszegzes -> {
                    openRootFragment(OsszegzesFragment(), TAG_OSSZEGZES)
                    true
                }
                else -> false
            }
        }

        supportFragmentManager.addOnBackStackChangedListener {
            val canBack = supportFragmentManager.backStackEntryCount > 0
            supportActionBar?.setDisplayHomeAsUpEnabled(canBack)
        }
    }

    private fun openRootFragment(fragment: Fragment, tag: String) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentTartalom, fragment, tag)
            .commit()
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressed()
        return true
    }
}
