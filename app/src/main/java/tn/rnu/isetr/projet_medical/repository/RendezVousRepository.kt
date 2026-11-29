package tn.rnu.isetr.projet_medical.repository

import kotlinx.coroutines.CancellationException
import tn.rnu.isetr.projet_medical.data.Resource
import tn.rnu.isetr.projet_medical.data.RetrofitClient
import tn.rnu.isetr.projet_medical.data.SessionManager
import tn.rnu.isetr.projet_medical.data.model.RendezVousResponse
import java.io.IOException

class RendezVousRepository(private val session: SessionManager) {
    private val api = RetrofitClient.apiService

    private fun authHeader(): String? {
        val token = session.getToken()
        return if (!token.isNullOrEmpty()) "Bearer $token" else null
    }

    suspend fun getMesRendezVous(): Resource<List<RendezVousResponse>> {
        return try {
            val response = api.getMesRendezVous(authHeader())
            val body = response.body()
            if (response.isSuccessful && body != null) Resource.Success(body)
            else Resource.Error("Erreur lors du chargement (${response.code()})")
        } catch (e: IOException) {
            Resource.Error("Problème de connexion")
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Resource.Error(e.message ?: "Erreur inconnue")
        }
    }

    suspend fun annuler(id: Long): Resource<Boolean> {
        return try {
            val response = api.supprimerRendezVous(id, authHeader())
            if (response.isSuccessful) Resource.Success(true)
            else Resource.Error("Impossible d'annuler le rendez-vous (${response.code()})")
        } catch (e: IOException) {
            Resource.Error("Problème de connexion")
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Resource.Error(e.message ?: "Erreur inconnue")
        }
    }
}