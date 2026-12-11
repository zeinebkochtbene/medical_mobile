package tn.rnu.isetr.projet_medical.data

data class NotificationDto(
    val id: Long,
    val rendezVousId: Long?,
    val type: String?,
    val titre: String?,
    val message: String?,
    val lue: Boolean,
    val dateCreation: String?
)

data class NonLuesResponse(val count: Long)