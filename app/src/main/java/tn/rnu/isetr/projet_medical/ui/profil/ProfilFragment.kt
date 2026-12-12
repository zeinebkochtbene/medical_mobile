package tn.rnu.isetr.projet_medical.ui.profil

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.launch
import tn.rnu.isetr.projet_medical.MedApplication
import tn.rnu.isetr.projet_medical.R
import tn.rnu.isetr.projet_medical.data.SessionManager
import tn.rnu.isetr.projet_medical.databinding.FragmentProfilBinding
import tn.rnu.isetr.projet_medical.repository.AuthRepository
import tn.rnu.isetr.projet_medical.ui.auth.LoginActivity

class ProfilFragment : Fragment() {

    private var _binding: FragmentProfilBinding? = null
    private val binding get() = _binding!!

    private lateinit var sessionManager: SessionManager
    private lateinit var authRepository: AuthRepository

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfilBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        sessionManager = SessionManager(requireContext())
        authRepository = (requireActivity().application as MedApplication).authRepository

        setupInfoRows()
        loadUserProfile()
        setupListeners()
    }

    private fun setupInfoRows() {
        binding.rowNom.tvLabel.text = "Nom complet"
        binding.rowNom.ivIcon.setImageResource(R.drawable.ic_profil_person)

        binding.rowEmail.tvLabel.text = "Email"
        binding.rowEmail.ivIcon.setImageResource(R.drawable.ic_profil_mail)

        binding.rowTel.tvLabel.text = "Téléphone"
        binding.rowTel.ivIcon.setImageResource(R.drawable.ic_profil_phone)
    }

    private fun loadUserProfile() {
        val savedUser = authRepository.getSavedUser()

        val fullName = savedUser?.let { "${it.prenom} ${it.nom}".trim() }
            ?: sessionManager.getUserName().orEmpty().trim()
        val email = savedUser?.email?.takeIf { it.isNotBlank() }
            ?: sessionManager.getUserEmail().orEmpty()
        val phone = savedUser?.telephone?.takeIf { it.isNotBlank() }
            ?: sessionManager.getUserPhone().orEmpty().trim()

        val displayName = fullName.ifEmpty { "Utilisateur" }
        val displayEmail = email.ifEmpty { "Non renseigné" }
        val displayPhone = phone.ifEmpty { "Non renseigné" }

        binding.tvNom.text = displayName
        binding.tvEmail.text = displayEmail
        binding.tvRole.text = "Patient"

        binding.rowNom.tvValue.text = displayName
        binding.rowEmail.tvValue.text = displayEmail
        binding.rowTel.tvValue.text = displayPhone
    }

    private fun setupListeners() {
        binding.btnModifier.setOnClickListener {
            showEditProfileDialog()
        }

        binding.rowMotDePasse.setOnClickListener {
            showChangePasswordDialog()
        }

        binding.btnDeconnexion.setOnClickListener {
            authRepository.logout()
            val intent = Intent(requireContext(), LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(intent)
            requireActivity().finish()
        }
    }

    private fun showEditProfileDialog() {
        val dialogView = LayoutInflater.from(requireContext())
            .inflate(R.layout.dialog_edit_profil, null)

        val etPrenom = dialogView.findViewById<TextInputEditText>(R.id.etPrenom)
        val etNom = dialogView.findViewById<TextInputEditText>(R.id.etNom)
        val etEmail = dialogView.findViewById<TextInputEditText>(R.id.etEmail)
        val etTelephone = dialogView.findViewById<TextInputEditText>(R.id.etTelephone)

        val currentUser = authRepository.getSavedUser()
        etPrenom.setText(currentUser?.prenom.orEmpty())
        etNom.setText(currentUser?.nom.orEmpty())
        etEmail.setText(currentUser?.email ?: sessionManager.getUserEmail().orEmpty())
        etTelephone.setText(sessionManager.getUserPhone().orEmpty())

        val dialog = AlertDialog.Builder(requireContext())
            .setTitle("Modifier le profil")
            .setView(dialogView)
            .setNegativeButton("Annuler", null)
            .setPositiveButton("Enregistrer", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                etPrenom.error = null
                etNom.error = null
                etEmail.error = null
                etTelephone.error = null

                val prenom = etPrenom.text?.toString()?.trim().orEmpty()
                val nom = etNom.text?.toString()?.trim().orEmpty()
                val email = etEmail.text?.toString()?.trim().orEmpty()
                val telephone = etTelephone.text?.toString()?.trim().orEmpty()

                var hasError = false

                if (prenom.isEmpty()) {
                    etPrenom.error = "Ce champ est obligatoire"
                    if (!hasError) etPrenom.requestFocus()
                    hasError = true
                } else if (prenom.length < 3) {
                    etPrenom.error = "Au moins 3 caractères"
                    if (!hasError) etPrenom.requestFocus()
                    hasError = true
                }

                if (nom.isEmpty()) {
                    etNom.error = "Ce champ est obligatoire"
                    if (!hasError) etNom.requestFocus()
                    hasError = true
                } else if (nom.length < 3) {
                    etNom.error = "Au moins 3 caractères"
                    if (!hasError) etNom.requestFocus()
                    hasError = true
                }

                val digitsOnly = telephone.replace(Regex("[^0-9]"), "")
                if (telephone.isNotEmpty()) {
                    if (telephone != digitsOnly) {
                        etTelephone.error = "Uniquement des chiffres"
                        if (!hasError) etTelephone.requestFocus()
                        hasError = true
                    } else if (digitsOnly.length != 8) {
                        etTelephone.error = "Le numéro doit contenir exactement 8 chiffres"
                        if (!hasError) etTelephone.requestFocus()
                        hasError = true
                    }
                }

                if (email.isEmpty()) {
                    etEmail.error = "Ce champ est obligatoire"
                    if (!hasError) etEmail.requestFocus()
                    hasError = true
                } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                    etEmail.error = "Format d'e-mail invalide"
                    if (!hasError) etEmail.requestFocus()
                    hasError = true
                }

                if (hasError) {
                    return@setOnClickListener
                }

                val oldEmail = sessionManager.getUserEmail().orEmpty()

                viewLifecycleOwner.lifecycleScope.launch {
                    try {
                        val response = authRepository.updateProfile(
                            nom = nom,
                            prenom = prenom,
                            email = email,
                            telephone = telephone.ifEmpty { null }
                        )
                        if (response.isSuccessful) {
                            loadUserProfile()
                            dialog.dismiss()
                            if (!email.equals(oldEmail, ignoreCase = true)) {
                                Toast.makeText(
                                    requireContext(),
                                    "Profil mis à jour. Reconnectez-vous avec votre nouvel email.",
                                    Toast.LENGTH_LONG
                                ).show()
                                authRepository.logout()
                                val intent = Intent(requireContext(), LoginActivity::class.java).apply {
                                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                                }
                                startActivity(intent)
                                requireActivity().finish()
                            } else {
                                Toast.makeText(requireContext(), "Profil mis à jour", Toast.LENGTH_SHORT).show()
                            }
                        } else {
                            Toast.makeText(
                                requireContext(),
                                "Erreur mise à jour (${response.code()})",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    } catch (e: Exception) {
                        Toast.makeText(requireContext(), "Erreur réseau : ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }

        dialog.show()
    }

    private fun showChangePasswordDialog() {
        val dialogView = LayoutInflater.from(requireContext())
            .inflate(R.layout.dialog_change_password, null)

        val etAncienMdp = dialogView.findViewById<TextInputEditText>(R.id.etAncienMdp)
        val etNouveauMdp = dialogView.findViewById<TextInputEditText>(R.id.etNouveauMdp)
        val etConfirmMdp = dialogView.findViewById<TextInputEditText>(R.id.etConfirmMdp)

        val dialog = AlertDialog.Builder(requireContext())
            .setTitle("Changer le mot de passe")
            .setView(dialogView)
            .setNegativeButton("Annuler", null)
            .setPositiveButton("Valider", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                etAncienMdp.error = null
                etNouveauMdp.error = null
                etConfirmMdp.error = null

                val ancienMdp = etAncienMdp.text?.toString()?.trim().orEmpty()
                val nouveauMdp = etNouveauMdp.text?.toString()?.trim().orEmpty()
                val confirmMdp = etConfirmMdp.text?.toString()?.trim().orEmpty()

                var hasError = false

                if (ancienMdp.isEmpty()) {
                    etAncienMdp.error = "Ce champ est obligatoire"
                    if (!hasError) etAncienMdp.requestFocus()
                    hasError = true
                }

                if (nouveauMdp.isEmpty()) {
                    etNouveauMdp.error = "Ce champ est obligatoire"
                    if (!hasError) etNouveauMdp.requestFocus()
                    hasError = true
                } else if (nouveauMdp.length < 6) {
                    etNouveauMdp.error = "Au moins 6 caractères"
                    if (!hasError) etNouveauMdp.requestFocus()
                    hasError = true
                }

                if (confirmMdp.isEmpty()) {
                    etConfirmMdp.error = "Ce champ est obligatoire"
                    if (!hasError) etConfirmMdp.requestFocus()
                    hasError = true
                } else if (nouveauMdp != confirmMdp) {
                    etConfirmMdp.error = "Les mots de passe ne correspondent pas"
                    if (!hasError) etConfirmMdp.requestFocus()
                    hasError = true
                }

                if (hasError) {
                    return@setOnClickListener
                }

                viewLifecycleOwner.lifecycleScope.launch {
                    try {
                        val response = authRepository.changePassword(
                            ancienMotDePasse = ancienMdp,
                            nouveauMotDePasse = nouveauMdp,
                            confirmMotDePasse = confirmMdp
                        )
                        if (response.isSuccessful) {
                            dialog.dismiss()
                            Toast.makeText(
                                requireContext(),
                                "Mot de passe modifié. Veuillez vous reconnecter.",
                                Toast.LENGTH_LONG
                            ).show()
                            authRepository.logout()
                            val intent = Intent(requireContext(), LoginActivity::class.java).apply {
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                            }
                            startActivity(intent)
                            requireActivity().finish()
                        } else if (response.code() == 400) {
                            etAncienMdp.error = "Ancien mot de passe incorrect"
                            etAncienMdp.requestFocus()
                        } else {
                            Toast.makeText(
                                requireContext(),
                                "Erreur (${response.code()})",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    } catch (e: Exception) {
                        Toast.makeText(requireContext(), "Erreur réseau : ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }

        dialog.show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}