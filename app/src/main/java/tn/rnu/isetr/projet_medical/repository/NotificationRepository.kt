package tn.rnu.isetr.projet_medical.repository

import kotlinx.coroutines.CancellationException
import retrofit2.Response
import tn.rnu.isetr.projet_medical.data.NonLuesResponse
import tn.rnu.isetr.projet_medical.data.NotificationDto
import tn.rnu.isetr.projet_medical.data.Resource
import tn.rnu.isetr.projet_medical.data.RetrofitClient
import tn.rnu.isetr.projet_medical.data.SessionManager
import java.io.IOException

class NotificationRepository(private val session: SessionManager) {
    private val api = RetrofitClient.apiService

    private fun bearer(): String? {
        val token = session.getToken()
        return if (!token.isNullOrEmpty()) "Bearer $token" else null
    }

    private suspend fun <T> appel(
        messageErreur: String,
        requete: suspend () -> Response<T>
    ): Resource<T> {
        return try {
            val response = requete()
            val body = response.body()
            if (response.isSuccessful && body != null) Resource.Success(body)
            else Resource.Error("$messageErreur (${response.code()})")
        } catch (e: IOException) {
            Resource.Error("Problème de connexion")
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Resource.Error(e.message ?: "Erreur inconnue")
        }
    }

    suspend fun getNotifications(): Resource<List<NotificationDto>> =
        appel("Erreur de chargement des notifications") {
            api.getNotifications(bearer())
        }

    suspend fun getNonLues(): Resource<NonLuesResponse> =
        appel("Erreur de chargement") {
            api.getNonLues(bearer())
        }

    // Ces deux appels n'ont pas de corps de réponse : on regarde seulement isSuccessful
    suspend fun marquerLue(id: Long): Boolean = try {
        api.marquerNotificationLue(id, bearer()).isSuccessful
    } catch (e: Exception) {
        if (e is CancellationException) throw e
        false
    }

    suspend fun marquerToutesLues(): Boolean = try {
        api.marquerToutesLues(bearer()).isSuccessful
    } catch (e: Exception) {
        if (e is CancellationException) throw e
        false
    }
}