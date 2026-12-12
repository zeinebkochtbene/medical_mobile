package tn.rnu.isetr.projet_medical.data

data class ChangePasswordRequest(
    val ancienMotDePasse: String,
    val nouveauMotDePasse: String,
    val confirmMotDePasse: String
)