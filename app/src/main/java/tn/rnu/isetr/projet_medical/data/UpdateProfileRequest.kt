package tn.rnu.isetr.projet_medical.data

data class UpdateProfileRequest(
    val nom: String,
    val prenom: String,
    val email: String,
    val telephone: String? = null
)