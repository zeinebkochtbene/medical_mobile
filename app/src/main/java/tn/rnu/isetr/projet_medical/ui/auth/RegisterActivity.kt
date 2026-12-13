package tn.rnu.isetr.projet_medical.ui.auth

import android.app.DatePickerDialog
import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import tn.rnu.isetr.projet_medical.MedApplication
import tn.rnu.isetr.projet_medical.data.UserRequestDTO
import tn.rnu.isetr.projet_medical.databinding.ActivityRegisterBinding
import tn.rnu.isetr.projet_medical.viewmodel.AppViewModelFactory
import tn.rnu.isetr.projet_medical.viewmodel.AuthViewModel
import java.time.LocalDate
import java.time.Period
import java.time.format.DateTimeParseException
import java.util.Calendar

class RegisterActivity : AppCompatActivity() {
    private lateinit var binding: ActivityRegisterBinding
    private val authViewModel: AuthViewModel by viewModels {
        AppViewModelFactory {
            AuthViewModel((application as MedApplication).authRepository)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnGoLogin.setOnClickListener { finish() }

        // Choix de la date de naissance avec un calendrier
        binding.etDateNaissance.setOnClickListener { pickDate() }

        // Effacer l'erreur d'un champ dès que l'utilisateur modifie son texte
        binding.etNom.doAfterTextChanged { binding.tilNom.error = null }
        binding.etPrenom.doAfterTextChanged { binding.tilPrenom.error = null }
        binding.etDateNaissance.doAfterTextChanged { binding.tilDateNaissance.error = null }
        binding.etTelephone.doAfterTextChanged { binding.tilTelephone.error = null }
        binding.etEmail.doAfterTextChanged { binding.tilEmail.error = null }
        binding.etPassword.doAfterTextChanged { binding.tilPassword.error = null }
        binding.etConfirmPassword.doAfterTextChanged { binding.tilConfirmPassword.error = null }

        binding.rgSexe.setOnCheckedChangeListener { _, _ ->
            binding.tvError.visibility = View.GONE
            binding.tvError.text = ""
        }

        binding.btnRegister.setOnClickListener {
            clearErrors()

            val nom = binding.etNom.text.toString().trim()
            val prenom = binding.etPrenom.text.toString().trim()
            val dateNaissance = binding.etDateNaissance.text.toString().trim()
            val email = binding.etEmail.text.toString().trim()
            val password = binding.etPassword.text.toString().trim()
            val confirmPassword = binding.etConfirmPassword.text.toString().trim()
            val telephone = binding.etTelephone.text.toString().trim()

            val sexe = when {
                binding.rbHomme.isChecked -> "HOMME"
                binding.rbFemme.isChecked -> "FEMME"
                else -> null
            }

            var hasError = false

            if (nom.isEmpty()) {
                binding.tilNom.error = "Ce champ est obligatoire"
                if (!hasError) binding.etNom.requestFocus()
                hasError = true
            } else if (nom.length < 3) {
                binding.tilNom.error = "Au moins 3 caractères"
                if (!hasError) binding.etNom.requestFocus()
                hasError = true
            }

            if (prenom.isEmpty()) {
                binding.tilPrenom.error = "Ce champ est obligatoire"
                if (!hasError) binding.etPrenom.requestFocus()
                hasError = true
            } else if (prenom.length < 3) {
                binding.tilPrenom.error = "Au moins 3 caractères"
                if (!hasError) binding.etPrenom.requestFocus()
                hasError = true
            }

            if (dateNaissance.isEmpty()) {
                binding.tilDateNaissance.error = "Ce champ est obligatoire"
                hasError = true
            } else {
                val parsedDate = try {
                    LocalDate.parse(dateNaissance)
                } catch (_: DateTimeParseException) {
                    null
                }

                val today = LocalDate.now()
                if (parsedDate == null || parsedDate.isAfter(today)) {
                    binding.tilDateNaissance.error = "Date de naissance invalide"
                    if (!hasError) binding.etDateNaissance.requestFocus()
                    hasError = true
                } else {
                    val age = Period.between(parsedDate, today).years
                    if (age < 18 || age > 70) {
                        binding.tilDateNaissance.error = "L'âge doit être compris entre 18 et 70 ans"
                        if (!hasError) binding.etDateNaissance.requestFocus()
                        hasError = true
                    }
                }
            }

            if (sexe == null) {
                binding.tvError.text = "Veuillez choisir votre sexe (champ obligatoire)"
                binding.tvError.visibility = View.VISIBLE
                hasError = true
            }

            val digitsOnly = telephone.replace(Regex("[^0-9]"), "")
            if (telephone.isNotEmpty()) {
                if (telephone != digitsOnly) {
                    binding.tilTelephone.error = "Uniquement des chiffres"
                    if (!hasError) binding.etTelephone.requestFocus()
                    hasError = true
                } else if (digitsOnly.length != 8) {
                    binding.tilTelephone.error = "Le numéro doit contenir exactement 8 chiffres"
                    if (!hasError) binding.etTelephone.requestFocus()
                    hasError = true
                }
            }

            if (email.isEmpty()) {
                binding.tilEmail.error = "Ce champ est obligatoire"
                if (!hasError) binding.etEmail.requestFocus()
                hasError = true
            } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                binding.tilEmail.error = "Format d'e-mail invalide"
                if (!hasError) binding.etEmail.requestFocus()
                hasError = true
            }

            if (password.isEmpty()) {
                binding.tilPassword.error = "Ce champ est obligatoire"
                if (!hasError) binding.etPassword.requestFocus()
                hasError = true
            } else if (password.length < 6) {
                binding.tilPassword.error = "Au moins 6 caractères"
                if (!hasError) binding.etPassword.requestFocus()
                hasError = true
            }

            if (confirmPassword.isEmpty()) {
                binding.tilConfirmPassword.error = "Ce champ est obligatoire"
                if (!hasError) binding.etConfirmPassword.requestFocus()
                hasError = true
            } else if (password != confirmPassword) {
                binding.tilConfirmPassword.error = "Les mots de passe ne correspondent pas"
                if (!hasError) binding.etConfirmPassword.requestFocus()
                hasError = true
            }

            if (hasError) {
                return@setOnClickListener
            }

            val userRequest = UserRequestDTO(
                nom = nom,
                prenom = prenom,
                email = email,
                motDePasse = password,
                confirmMotDePasse = confirmPassword,
                role = "PATIENT",
                sexe = sexe,
                dateNaissance = dateNaissance,
                telephone = telephone,
                image = null
            )

            authViewModel.signup(userRequest)
        }

        authViewModel.registerResult.observe(this) { result ->
            if (result.isSuccess) {
                Toast.makeText(this, "Inscription réussie !", Toast.LENGTH_LONG).show()
                finish()
            } else {
                val errorMsg = result.exceptionOrNull()?.message ?: "Erreur d'inscription"
                if (errorMsg.contains("mail", ignoreCase = true) ||
                    errorMsg.contains("existe", ignoreCase = true) ||
                    errorMsg.contains("utilis", ignoreCase = true)
                ) {
                    binding.tilEmail.error = errorMsg
                    binding.etEmail.requestFocus()
                } else {
                    binding.tvError.text = errorMsg
                    binding.tvError.visibility = View.VISIBLE
                }
                Toast.makeText(this, errorMsg, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun clearErrors() {
        binding.tilNom.error = null
        binding.tilPrenom.error = null
        binding.tilDateNaissance.error = null
        binding.tilTelephone.error = null
        binding.tilEmail.error = null
        binding.tilPassword.error = null
        binding.tilConfirmPassword.error = null
        binding.tvError.visibility = View.GONE
        binding.tvError.text = ""
    }

    private fun pickDate() {
        val maxCal = Calendar.getInstance().apply {
            add(Calendar.YEAR, -18)
            set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
        }

        val minCal = Calendar.getInstance().apply {
            add(Calendar.YEAR, -70)
        }

        val dialog = DatePickerDialog(
            this,
            { _, y, m, d ->
                binding.etDateNaissance.setText(String.format("%04d-%02d-%02d", y, m + 1, d))
                binding.tilDateNaissance.error = null
            },
            maxCal.get(Calendar.YEAR),
            maxCal.get(Calendar.MONTH),
            maxCal.get(Calendar.DAY_OF_MONTH)
        )
        dialog.datePicker.maxDate = maxCal.timeInMillis
        dialog.datePicker.minDate = minCal.timeInMillis
        dialog.show()
    }
}