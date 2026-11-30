package tn.rnu.isetr.projet_medical.repository

import retrofit2.Response
import tn.rnu.isetr.projet_medical.data.RetrofitClient
import tn.rnu.isetr.projet_medical.data.SessionManager
import tn.rnu.isetr.projet_medical.data.UserRequestDTO
import tn.rnu.isetr.projet_medical.data.UserResponseDTO
import com.google.gson.Gson
import com.google.gson.JsonObject
import tn.rnu.isetr.projet_medical.data.ForgotPasswordRequest
import tn.rnu.isetr.projet_medical.data.MessageResponse
import tn.rnu.isetr.projet_medical.data.ResetPasswordRequest

class AuthRepository (private val session: SessionManager) {
    private val apiService = RetrofitClient.apiService

    suspend fun signup(user: UserRequestDTO): Response<UserResponseDTO> {
        return apiService.signup(user)
    }

    suspend fun login(user: UserRequestDTO): Response<UserResponseDTO> {
        val response = apiService.login(user)
        if (response.isSuccessful) {
            response.body()?.let { loggedUser ->
                loggedUser.token?.let { session.saveToken(it) }
                val fullName = "${loggedUser.prenom} ${loggedUser.nom}".trim()
                if (fullName.isNotEmpty()) {
                    session.saveUserName(fullName)
                }
                if (loggedUser.email.isNotEmpty()) {
                    session.saveUserEmail(loggedUser.email)
                }
            }
        }
        return response
    }
    // Reconstruit l'utilisateur connecté à partir de la session (null si personne)
    fun getSavedUser(): UserResponseDTO? {
        val token = session.getToken() ?: return null
        val nomComplet = session.getUserName() ?: ""

        val json = JsonObject().apply {
            addProperty("token", token)
            addProperty("email", session.getUserEmail() ?: "")
            addProperty("prenom", nomComplet.substringBefore(" "))
            addProperty("nom", nomComplet.substringAfter(" ", ""))
        }
        return try {
            Gson().fromJson(json, UserResponseDTO::class.java)
        } catch (e: Exception) {
            null
        }
    }
    suspend fun forgotPassword(email: String): Response<MessageResponse> =
        apiService.forgotPassword(ForgotPasswordRequest(email))

    suspend fun resetPassword(
        email: String, code: String, mdp: String, confirm: String
    ): Response<MessageResponse> =
        apiService.resetPassword(ResetPasswordRequest(email, code, mdp, confirm))
    fun logout() = session.clear()

    //si l'utilisateur est deja connecter
    fun isLoggedIn(): Boolean = session.isLoggedIn()
}