package tn.rnu.isetr.projet_medical.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import tn.rnu.isetr.projet_medical.data.UserRequestDTO
import tn.rnu.isetr.projet_medical.data.UserResponseDTO
import tn.rnu.isetr.projet_medical.data.errorMessage
import tn.rnu.isetr.projet_medical.repository.AuthRepository

class AuthViewModel(
    private val repository: AuthRepository
) : ViewModel() {

    private val _registerResult = MutableLiveData<Result<UserResponseDTO>>()
    val registerResult: LiveData<Result<UserResponseDTO>> get() = _registerResult

    private val _loginResult = MutableLiveData<Result<UserResponseDTO>>()
    val loginResult: LiveData<Result<UserResponseDTO>> get() = _loginResult

    private val _authenticatedUser = MutableLiveData<UserResponseDTO?>()
    val authenticatedUser: LiveData<UserResponseDTO?> get() = _authenticatedUser

    private val _forgotResult = MutableLiveData<Result<String>>()
    val forgotResult: LiveData<Result<String>> get() = _forgotResult

    private val _resetResult = MutableLiveData<Result<String>>()
    val resetResult: LiveData<Result<String>> get() = _resetResult

    init {
        // Au démarrage : on restaure la session, ou null si personne n'est connecté
        _authenticatedUser.value =
            if (repository.isLoggedIn()) repository.getSavedUser() else null
    }
    fun signup(user: UserRequestDTO) {
        viewModelScope.launch {
            try {
                val response = repository.signup(user)
                if (response.isSuccessful && response.body() != null) {
                    _registerResult.value = Result.success(response.body()!!)
                } else {
                    _registerResult.value = Result.failure(Exception(response.errorMessage()))
                }
            } catch (e: Exception) {
                _registerResult.value = Result.failure(e)
            }
        }
    }

    fun login(user: UserRequestDTO) {
        viewModelScope.launch {
            try {
                val response = repository.login(user)
                if (response.isSuccessful && response.body() != null) {
                    val loggedUser = response.body()!!
                    _loginResult.value = Result.success(loggedUser)
                    _authenticatedUser.value = loggedUser
                } else {
                    _loginResult.value = Result.failure(Exception("Email ou mot de passe incorrect"))
                }
            } catch (e: Exception) {
                _loginResult.value = Result.failure(e)
            }
        }
    }


    fun forgotPassword(email: String) {
        viewModelScope.launch {
            try {
                val r = repository.forgotPassword(email)
                if (r.isSuccessful) {
                    _forgotResult.value = Result.success(r.body()?.message ?: "")
                } else {
                    _forgotResult.value = Result.failure(Exception(r.errorMessage()))
                }
            } catch (e: Exception) {
                _forgotResult.value = Result.failure(Exception("Erreur réseau : ${e.message}"))
            }
        }
    }

    fun resetPassword(email: String, code: String, mdp: String, confirm: String) {
        viewModelScope.launch {
            try {
                val r = repository.resetPassword(email, code, mdp, confirm)
                if (r.isSuccessful) {
                    _resetResult.value = Result.success(r.body()?.message ?: "Mot de passe modifié.")
                } else {
                    _resetResult.value = Result.failure(Exception(r.errorMessage()))
                }
            } catch (e: Exception) {
                _resetResult.value = Result.failure(Exception("Erreur réseau : ${e.message}"))
            }
        }
    }
    fun isLoggedIn(): Boolean = repository.isLoggedIn()

    fun logout() {
        repository.logout()
        _authenticatedUser.value = null
    }
}