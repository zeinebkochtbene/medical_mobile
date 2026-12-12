package tn.rnu.isetr.projet_medical

import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.PopupWindow
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import androidx.fragment.app.FragmentManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.navigation.NavigationView
import tn.rnu.isetr.projet_medical.data.NotificationDto
import tn.rnu.isetr.projet_medical.data.Resource
import tn.rnu.isetr.projet_medical.databinding.ActivityMainBinding
import tn.rnu.isetr.projet_medical.databinding.NavHeaderBinding
import tn.rnu.isetr.projet_medical.ui.auth.LoginActivity
import tn.rnu.isetr.projet_medical.ui.home.HomeFragment
import tn.rnu.isetr.projet_medical.ui.mesrdv.MesRendezVousFragment
import tn.rnu.isetr.projet_medical.ui.notifications.NotificationAdapter
import tn.rnu.isetr.projet_medical.ui.notifications.NotificationsFragment
import tn.rnu.isetr.projet_medical.ui.profil.ProfilFragment
import tn.rnu.isetr.projet_medical.ui.search.SearchFragment
import tn.rnu.isetr.projet_medical.viewmodel.AppViewModelFactory
import tn.rnu.isetr.projet_medical.viewmodel.AuthViewModel
import tn.rnu.isetr.projet_medical.viewmodel.NotificationViewModel

class MainActivity : AppCompatActivity(), NavigationView.OnNavigationItemSelectedListener {

    private lateinit var binding: ActivityMainBinding
    private lateinit var toggle: ActionBarDrawerToggle

    private val authViewModel: AuthViewModel by viewModels {
        AppViewModelFactory {
            AuthViewModel((application as MedApplication).authRepository)
        }
    }

    private val notifViewModel: NotificationViewModel by viewModels {
        AppViewModelFactory {
            NotificationViewModel((application as MedApplication).notificationRepository)
        }
    }

    // Notifications : cloche, fenêtre et liste
    private lateinit var notifAdapter: NotificationAdapter
    private var badge: TextView? = null
    private var popup: PopupWindow? = null
    private var popupListe: RecyclerView? = null
    private var popupVide: TextView? = null

    // Vérifie le nombre de notifications toutes les 30 secondes
    private val handler = Handler(Looper.getMainLooper())
    private val rafraichir = object : Runnable {
        override fun run() {
            notifViewModel.chargerCompteur()
            handler.postDelayed(this, 30_000)
        }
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

        // Notifications : la liste de la fenêtre et le badge
        notifAdapter = NotificationAdapter(emptyList()) { n ->
            if (!n.lue) notifViewModel.marquerLue(n.id)
        }
        notifViewModel.notifications.observe(this) { etat ->
            if (etat is Resource.Success) {
                notifAdapter.updateData(etat.data)
                majPopup(etat.data)
            }
        }
        notifViewModel.nonLues.observe(this) { majBadge(it) }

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

    // ===== La cloche de notifications =====

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_top_bar, menu)
        val cloche = menu.findItem(R.id.action_notifications).actionView
        badge = cloche?.findViewById(R.id.tvBadge)
        cloche?.setOnClickListener { ouvrirNotifications(cloche) }
        majBadge(notifViewModel.nonLues.value ?: 0L)
        return true
    }

    override fun onResume() {
        super.onResume()
        if (authViewModel.isLoggedIn()) handler.post(rafraichir)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(rafraichir)
        popup?.dismiss()
    }

    private fun majBadge(nombre: Long) {
        badge?.let {
            it.visibility = if (nombre > 0) View.VISIBLE else View.GONE
            it.text = if (nombre > 9) "9+" else nombre.toString()
        }
    }

    private fun majPopup(liste: List<NotificationDto>) {
        popupVide?.visibility = if (liste.isEmpty()) View.VISIBLE else View.GONE
        popupListe?.let { rv ->
            val p = rv.layoutParams
            p.height = if (liste.size > 4)
                (380 * resources.displayMetrics.density).toInt()
            else ViewGroup.LayoutParams.WRAP_CONTENT
            rv.layoutParams = p
        }
    }

    private fun ouvrirNotifications(ancre: View) {
        val vue = LayoutInflater.from(this).inflate(R.layout.popup_notifications, null)
        popupListe = vue.findViewById(R.id.rvPopup)
        popupVide = vue.findViewById(R.id.tvPopupVide)
        popupListe?.layoutManager = LinearLayoutManager(this)
        popupListe?.adapter = notifAdapter
        vue.findViewById<View>(R.id.btnPopupToutLu).setOnClickListener {
            notifViewModel.marquerToutesLues()
        }

        val largeur = (340 * resources.displayMetrics.density).toInt()
        popup = PopupWindow(vue, largeur, ViewGroup.LayoutParams.WRAP_CONTENT, true).apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            isOutsideTouchable = true
            elevation = 16f
        }
        // Aligne le bord droit de la fenêtre avec la cloche
        popup?.showAsDropDown(ancre, ancre.width - largeur, 0)
        notifViewModel.charger()
    }

    // ===== Le menu latéral =====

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
            R.id.profilFragment -> {
                supportFragmentManager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)
                supportFragmentManager.beginTransaction()
                    .replace(R.id.fragmentContainer, ProfilFragment())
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