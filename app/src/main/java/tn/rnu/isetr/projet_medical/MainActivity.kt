package tn.rnu.isetr.projet_medical

import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import androidx.activity.viewModels
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import androidx.fragment.app.FragmentManager
import com.google.android.material.navigation.NavigationView
import tn.rnu.isetr.projet_medical.databinding.ActivityMainBinding
import tn.rnu.isetr.projet_medical.databinding.NavHeaderBinding
import tn.rnu.isetr.projet_medical.ui.auth.LoginActivity
import tn.rnu.isetr.projet_medical.ui.home.HomeFragment
import tn.rnu.isetr.projet_medical.ui.mesrdv.MesRendezVousFragment
import tn.rnu.isetr.projet_medical.ui.notifications.NotificationsFragment
import tn.rnu.isetr.projet_medical.ui.search.SearchFragment
import tn.rnu.isetr.projet_medical.viewmodel.AppViewModelFactory
import tn.rnu.isetr.projet_medical.viewmodel.AuthViewModel

class MainActivity : AppCompatActivity(), NavigationView.OnNavigationItemSelectedListener {

    private lateinit var binding: ActivityMainBinding
    private lateinit var toggle: ActionBarDrawerToggle
    private val authViewModel: AuthViewModel by viewModels {
        AppViewModelFactory {
            AuthViewModel((application as MedApplication).authRepository)
        }
    }
    private val notifMenuItem by lazy {
        binding.toolbar.menu.findItem(R.id.action_notifications)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)

        binding.navView.setNavigationItemSelectedListener(this)
        val headerView = binding.navView.getHeaderView(0)
        val headerBinding = NavHeaderBinding.bind(headerView)

        authViewModel.authenticatedUser.observe(this) { user ->
            if (user != null) {
                val fullName = "${user.prenom} ${user.nom}".trim()
                headerBinding.tvUserNom.text = if (fullName.isNotEmpty()) fullName else "Nom du Patient"
                headerBinding.tvUserEmail.text = user.email
            } else if (!authViewModel.isLoggedIn()) {
                val intent = Intent(this, LoginActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
                finish()
            }
        }

        // Bouton hamburger
        toggle = ActionBarDrawerToggle(
            this,
            binding.drawerLayout,
            binding.toolbar,
            R.string.navigation_drawer_open,
            R.string.navigation_drawer_close
        )
        binding.drawerLayout.addDrawerListener(toggle)
        toggle.syncState()

        // Flèche retour
        toggle.setToolbarNavigationClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        supportFragmentManager.addOnBackStackChangedListener {
            val aUnEcranPrecedent = supportFragmentManager.backStackEntryCount > 0
            if (aUnEcranPrecedent) {
                toggle.isDrawerIndicatorEnabled = false
                supportActionBar?.setDisplayHomeAsUpEnabled(true)
            } else {
                supportActionBar?.setDisplayHomeAsUpEnabled(false)
                toggle.isDrawerIndicatorEnabled = true
            }
        }

        // On lance HomeFragment par défaut au démarrage
        if (savedInstanceState == null) {
            if (intent.getBooleanExtra("open_search", false)) {
                binding.navView.setCheckedItem(R.id.nav_recherche)
                supportFragmentManager.beginTransaction()
                    .replace(R.id.fragmentContainer, SearchFragment())
                    .commit()
            } else {
                binding.navView.setCheckedItem(R.id.nav_home)
                supportFragmentManager.beginTransaction()
                    .replace(R.id.fragmentContainer, HomeFragment())
                    .commit()
            }
        }

        onBackPressedDispatcher.addCallback(this, object : androidx.activity.OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (binding.drawerLayout.isDrawerOpen(GravityCompat.START)) {
                    binding.drawerLayout.closeDrawer(GravityCompat.START)
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                    isEnabled = true
                }
            }
        })
    }

    override fun onNavigationItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.nav_home -> {
                supportFragmentManager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)
                supportFragmentManager.beginTransaction()
                    .replace(R.id.fragmentContainer, HomeFragment())
                    .commit()
            }
            R.id.nav_recherche -> {
                supportFragmentManager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)
                supportFragmentManager.beginTransaction()
                    .replace(R.id.fragmentContainer, SearchFragment())
                    .commit()
            }
            R.id.nav_rdv -> {
                supportFragmentManager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)
                supportFragmentManager.beginTransaction()
                    .replace(R.id.fragmentContainer, MesRendezVousFragment())
                    .commit()
            }

            R.id.nav_notifications -> {
                supportFragmentManager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)
                supportFragmentManager.beginTransaction()
                    .replace(R.id.fragmentContainer, NotificationsFragment())
                    .commit()
            }

            R.id.nav_logout -> {
                authViewModel.logout()
                val intent = Intent(this, LoginActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
                finish()
            }
        }

        binding.drawerLayout.closeDrawer(GravityCompat.START)
        return true
    }
}