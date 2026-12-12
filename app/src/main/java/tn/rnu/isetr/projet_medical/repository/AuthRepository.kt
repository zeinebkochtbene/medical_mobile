package tn.rnu.isetr.projet_medical.repository

import com.google.gson.Gson
import com.google.gson.JsonObject
import retrofit2.Response
import tn.rnu.isetr.projet_medical.data.ChangePasswordRequest
import tn.rnu.isetr.projet_medical.data.ForgotPasswordRequest
import tn.rnu.isetr.projet_medical.data.MessageResponse
import tn.rnu.isetr.projet_medical.data.ResetPasswordRequest
import tn.rnu.isetr.projet_medical.data.RetrofitClient
import tn.rnu.isetr.projet_medical.data.SessionManager
import tn.rnu.isetr.projet_medical.data.UpdateProfileRequest
import tn.rnu.isetr.projet_medical.data.UserRequestDTO
import tn.rnu.isetr.projet_medical.data.UserResponseDTO

class AuthRepository(private val session: SessionManager) {
    private val apiService = RetrofitClient.apiService

    suspend fun signup(user: UserRequestDTO): Response<UserResponseDTO> {
        return apiService.signup(user)
    }



    suspend fun login(user: UserRequestDTO): Response<UserResponseDTO> {
        val response = apiService.login(user)
        if (response.isSuccessful) {
            response.body()?.let { loggedUser ->
                loggedUser.token?.let { session.saveToken(it) }
                loggedUser.id?.let { session.saveUserId(it) }
                loggedUser.telephone?.let { session.saveUserPhone(it) }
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

    fun getSavedUser(): UserResponseDTO? {
        val token = session.getToken() ?: return null
        val nomComplet = session.getUserName() ?: ""

        val json = JsonObject().apply {
            addProperty("token", token)
            addProperty("email", session.getUserEmail() ?: "")
            addProperty("prenom", nomComplet.substringBefore(" "))
            addProperty("nom", nomComplet.substringAfter(" ", ""))
            addProperty("telephone", session.getUserPhone() ?: "")
        }
        return try {
            Gson().fromJson(json, UserResponseDTO::class.java)
        } catch (e: Exception) {
            null
        }
    }

    private fun bearerToken(): String? =
        session.getToken()?.takeIf { it.isNotBlank() }?.let {
            if (it.startsWith("Bearer ", ignoreCase = true)) it else "Bearer $it"
        }

    suspend fun updateProfile(
        nom: String,
        prenom: String,
        email: String,
        telephone: String?
    ): Response<UserResponseDTO> {
        val authHeader = bearerToken()
        var userId = session.getUserId()

        if (userId <= 0L) {
            val currentEmail = session.getUserEmail().orEmpty()
            val usersResponse = apiService.getAllUsers(authHeader)
            if (usersResponse.isSuccessful) {
                val found = usersResponse.body()?.find {
                    it.email.equals(currentEmail, ignoreCase = true)
                }
                if (found?.id != null) {
                    userId = found.id
                    session.saveUserId(userId)
                }
            }
        }

        val response = apiService.updatePatient(
            id = userId,
            request = UpdateProfileRequest(
                nom = nom,
                prenom = prenom,
                email = email,
                telephone = telephone
            ),
            token = authHeader
        )

        if (response.isSuccessful) {
            response.body()?.let { updated ->
                val fullName = "${updated.prenom} ${updated.nom}".trim()
                if (fullName.isNotEmpty()) session.saveUserName(fullName)
                if (updated.email.isNotEmpty()) session.saveUserEmail(updated.email)
                session.saveUserPhone(updated.telephone ?: telephone)
                updated.id?.let { session.saveUserId(it) }
            }
        }
        return response
    }

    suspend fun forgotPassword(email: String): Response<MessageResponse> =
        apiService.forgotPassword(ForgotPasswordRequest(email))

    suspend fun resetPassword(
        email: String, code: String, mdp: String, confirm: String
    ): Response<MessageResponse> =
        apiService.resetPassword(ResetPasswordRequest(email, code, mdp, confirm))

    suspend fun changePassword(
        ancienMotDePasse: String,
        nouveauMotDePasse: String,
        confirmMotDePasse: String
    ): Response<MessageResponse> =
        apiService.changePassword(
            request = ChangePasswordRequest(ancienMotDePasse, nouveauMotDePasse, confirmMotDePasse),
            token = bearerToken()
        )


    fun logout() = session.clear()

    fun isLoggedIn(): Boolean = session.isLoggedIn()
}