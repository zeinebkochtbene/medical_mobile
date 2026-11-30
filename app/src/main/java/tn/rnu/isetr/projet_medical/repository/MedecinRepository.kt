package tn.rnu.isetr.projet_medical.repository

import kotlinx.coroutines.CancellationException
import retrofit2.Response
import tn.rnu.isetr.projet_medical.data.MedecinResponseDTO
import tn.rnu.isetr.projet_medical.data.Resource
import tn.rnu.isetr.projet_medical.data.RetrofitClient
import tn.rnu.isetr.projet_medical.data.SessionManager
import tn.rnu.isetr.projet_medical.data.Specialite
import java.io.IOException

class MedecinRepository(private val session: SessionManager) {
    private val api = RetrofitClient.apiService

    private fun bearer(): String? {
        val token = session.getToken()
        return if (!token.isNullOrEmpty()) "Bearer $token" else null
    }

    // Enveloppe commune : try/catch + vérification de response.isSuccessful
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
            Resource.Error(e.message?.takeIf { it.isNotBlank() } ?: messageErreur)
        }
    }

    suspend fun getMedecins(): Resource<List<MedecinResponseDTO>> =
        appel("Erreur de chargement") {
            api.getMedecins(bearer())
        }

    suspend fun getSpecialites(): Resource<List<Specialite>> =
        appel("Erreur de chargement des spécialités") {
            api.getSpecialites(bearer())
        }

    suspend fun getLocalisations(): Resource<List<String>> =
        appel("Erreur de chargement des localisations") {
            api.getLocalisations(bearer())
        }

    suspend fun filtrer(
        specialiteId: Long?,
        localisation: String?
    ): Resource<List<MedecinResponseDTO>> =
        appel("Erreur lors du filtrage") {
            api.filtrerMedecins(specialiteId, localisation, bearer())
        }
}