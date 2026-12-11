package tn.rnu.isetr.projet_medical

import android.app.Application
import tn.rnu.isetr.projet_medical.data.SessionManager
import tn.rnu.isetr.projet_medical.repository.CreneauRepository
import tn.rnu.isetr.projet_medical.repository.HomeRepository
import tn.rnu.isetr.projet_medical.repository.MedecinRepository
import tn.rnu.isetr.projet_medical.repository.RendezVousRepository
import tn.rnu.isetr.projet_medical.repository.AuthRepository
import tn.rnu.isetr.projet_medical.repository.NotificationRepository
class MedApplication : Application() {
    val sessionManager by lazy { SessionManager(this) }

    val authRepository by lazy { AuthRepository(sessionManager) }

    val medecinRepository by lazy { MedecinRepository(sessionManager) }
    val creneauRepository by lazy { CreneauRepository(sessionManager) }
    val homeRepository by lazy { HomeRepository(sessionManager) }
    val rendezVousRepository by lazy { RendezVousRepository(sessionManager) }

    val notificationRepository by lazy { NotificationRepository(sessionManager) }
}