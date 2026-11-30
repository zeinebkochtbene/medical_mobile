package tn.rnu.isetr.projet_medical.ui.auth

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import tn.rnu.isetr.projet_medical.MedApplication
import tn.rnu.isetr.projet_medical.databinding.ActivityResetPasswordBinding
import tn.rnu.isetr.projet_medical.viewmodel.AppViewModelFactory
import tn.rnu.isetr.projet_medical.viewmodel.AuthViewModel

class ResetPasswordActivity : AppCompatActivity() {

    private lateinit var binding: ActivityResetPasswordBinding
    private val authViewModel: AuthViewModel by viewModels {
        AppViewModelFactory {
            AuthViewModel((application as MedApplication).authRepository)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityResetPasswordBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val email = intent.getStringExtra("email").orEmpty()

        authViewModel.resetResult.observe(this) { result ->
            binding.btnValidate.isEnabled = true
            result.onSuccess { message ->
                Toast.makeText(this, message, Toast.LENGTH_LONG).show()
                val i = Intent(this, LoginActivity::class.java)
                i.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(i)
                finish()
            }.onFailure { error ->
                showMessage(error.message ?: "Erreur")
            }
        }

        binding.btnValidate.setOnClickListener {
            val code = binding.etCode.text.toString().trim()
            val mdp = binding.etNewPassword.text.toString()
            val confirm = binding.etConfirmPassword.text.toString()

            if (code.length != 6) {
                showMessage("Saisissez le code à 6 chiffres reçu par e-mail.")
                return@setOnClickListener
            }

            binding.btnValidate.isEnabled = false
            binding.tvMessage.visibility = View.GONE
            authViewModel.resetPassword(email, code, mdp, confirm)
        }
    }

    private fun showMessage(text: String) {
        binding.tvMessage.text = text
        binding.tvMessage.visibility = View.VISIBLE
    }
}