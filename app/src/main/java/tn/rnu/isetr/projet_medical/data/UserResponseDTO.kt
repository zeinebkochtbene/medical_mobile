package tn.rnu.isetr.projet_medical.data

data class UserResponseDTO (
    val nom: String,
    val prenom: String,
    val email: String,
    val token: String?,
    val id: Long? = null,
    val telephone: String? = null
)