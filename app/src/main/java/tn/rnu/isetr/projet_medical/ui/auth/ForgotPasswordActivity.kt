package tn.rnu.isetr.projet_medical.ui.auth

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import tn.rnu.isetr.projet_medical.MedApplication
import tn.rnu.isetr.projet_medical.databinding.ActivityForgotPasswordBinding
import tn.rnu.isetr.projet_medical.viewmodel.AppViewModelFactory
import tn.rnu.isetr.projet_medical.viewmodel.AuthViewModel

class ForgotPasswordActivity : AppCompatActivity() {

    private lateinit var binding: ActivityForgotPasswordBinding
    private val authViewModel: AuthViewModel by viewModels {
        AppViewModelFactory {
            AuthViewModel((application as MedApplication).authRepository)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityForgotPasswordBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        authViewModel.forgotResult.observe(this) { result ->
            binding.btnSend.isEnabled = true
            result.onSuccess {
                Toast.makeText(
                    this,
                    "Si un compte existe, un code a été envoyé par e-mail.",
                    Toast.LENGTH_LONG
                ).show()
                val i = Intent(this, ResetPasswordActivity::class.java)
                i.putExtra("email", binding.etEmail.text.toString().trim())
                startActivity(i)
                finish()
            }.onFailure { error ->
                binding.tvInfo.text = error.message ?: "Erreur"
                binding.tvInfo.visibility = View.VISIBLE
            }
        }

        binding.btnSend.setOnClickListener {
            val email = binding.etEmail.text.toString().trim()
            if (email.isEmpty()) {
                binding.etEmail.error = "Saisissez votre e-mail"
                return@setOnClickListener
            }
            binding.btnSend.isEnabled = false
            binding.tvInfo.visibility = View.GONE
            authViewModel.forgotPassword(email)
        }
    }
}