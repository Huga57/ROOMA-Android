package com.smk.rooma

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.smk.rooma.data.Repo
import com.smk.rooma.databinding.ActivityMainBinding
import com.smk.rooma.ui.academic.AcademicFragment
import com.smk.rooma.ui.bookings.BookingsFragment
import com.smk.rooma.ui.dashboard.DashboardFragment
import com.smk.rooma.ui.profile.ProfileFragment
import com.smk.rooma.ui.rooms.RoomsFragment
import com.smk.rooma.ui.users.UsersFragment
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val userId = Session.userId(this)
        if (userId == 0L) {
            finish()
            return
        }

        lifecycleScope.launch {
            val user = Repo.user(this@MainActivity, userId)
            if (user == null) {
                Session.clear(this@MainActivity)
                finish()
                return@launch
            }

            // Menu disesuaikan dengan peran pengguna.
            val menu = binding.bottomNav.menu
            menu.findItem(R.id.nav_bookings).isVisible = user.role != "student"

            binding.bottomNav.setOnItemSelectedListener { item ->
                val fragment: Fragment = when (item.itemId) {
                    R.id.nav_home -> DashboardFragment()
                    R.id.nav_rooms -> RoomsFragment()
                    R.id.nav_bookings -> BookingsFragment()
                    R.id.nav_academic -> AcademicFragment()
                    else -> ProfileFragment()
                }
                show(fragment)
                true
            }

            if (savedInstanceState == null) {
                binding.bottomNav.selectedItemId = R.id.nav_home
            }
        }
    }

    /** Dipakai dashboard admin untuk membuka layar Pengguna (di luar bottom nav). */
    fun openUsers() {
        show(UsersFragment())
    }

    private fun show(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }
}
