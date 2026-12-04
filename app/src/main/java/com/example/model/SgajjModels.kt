package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class Province(
    @DocumentId val id: String = "",
    val code: String = "",
    val name: String = "",
    val coordinatorUid: String = "",
    val coordinatorName: String = "",
    val activeMembersCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserMember(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val whatsapp: String = "",
    val biNumber: String = "",
    val birthDate: String = "",
    val gender: String = "",
    val provinceId: String = "luanda",
    val provinceName: String = "Luanda",
    val municipality: String = "",
    val address: String = "",
    val academicDegree: String = "",
    val legalArea: String = "",
    val institution: String = "",
    val photoUrl: String = "",
    val role: String = "CANDIDATO",
    val roleTitle: String = "Candidato",
    val memberNumber: String = "",
    val category: String = "Associado Efetivo",
    val status: String = "PENDENTE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val ajjRole: AjjRole
        get() = AjjRole.fromCode(role)
}

@Keep
@IgnoreExtraProperties
data class Application(
    @DocumentId val id: String = "",
    val userId: String = "",
    val applicationNumber: String = "",
    val fullName: String = "",
    val birthDate: String = "",
    val gender: String = "",
    val biNumber: String = "",
    val email: String = "",
    val phone: String = "",
    val whatsapp: String = "",
    val provinceId: String = "luanda",
    val provinceName: String = "Luanda",
    val municipality: String = "",
    val address: String = "",
    val academicDegree: String = "",
    val legalArea: String = "",
    val institution: String = "",
    val photoUrl: String = "",
    val documentsSummary: String = "",
    val acceptedStatutes: Boolean = false,
    val status: String = "PENDENTE",
    val reviewNotes: String = "",
    val reviewedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Appointment(
    @DocumentId val id: String = "",
    val category: String = "DIRECAO_CENTRAL",
    val roleCode: String = "",
    val roleTitle: String = "",
    val provinceId: String = "luanda",
    val provinceName: String = "Luanda",
    val nomineeUid: String = "",
    val nomineeName: String = "",
    val appointedByUid: String = "",
    val appointedByName: String = "",
    val startDate: String = "",
    val decreeNumber: String = "",
    val termNumber: String = "",
    val status: String = "ATIVA",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MemberCard(
    @DocumentId val id: String = "",
    val userId: String = "",
    val memberNumber: String = "",
    val fullName: String = "",
    val provinceId: String = "",
    val provinceName: String = "",
    val category: String = "Associado Efetivo",
    val status: String = "ATIVO",
    val validationCode: String = "",
    val photoUrl: String = "",
    val issuedDate: String = "",
    val expiresDate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InstitutionalDocument(
    @DocumentId val id: String = "",
    val docType: String = "DESPACHO_PRESIDENCIAL",
    val scope: String = "NACIONAL",
    val provinceId: String = "luanda",
    val targetUid: String = "",
    val documentNumber: String = "",
    val validationCode: String = "",
    val title: String = "",
    val body: String = "",
    val issuerUid: String = "",
    val issuerName: String = "",
    val issuerRole: String = "",
    val attachmentName: String = "",
    val attachmentMimeType: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Article(
    @DocumentId val id: String = "",
    val category: String = "NOTICIA",
    val scope: String = "NACIONAL",
    val provinceId: String = "luanda",
    val provinceName: String = "Luanda",
    val title: String = "",
    val summary: String = "",
    val body: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val mediaLabel: String = "",
    val published: Boolean = true,
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ArticleComment(
    @DocumentId val id: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val provinceId: String = "luanda",
    val text: String = "",
    val moderationStatus: String = "VISIVEL",
    val reportedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatGroup(
    @DocumentId val id: String = "",
    val name: String = "",
    val scope: String = "NACIONAL",
    val provinceId: String = "luanda",
    val description: String = "",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val senderRole: String = "",
    val provinceId: String = "luanda",
    val text: String = "",
    val attachmentName: String = "",
    val moderationStatus: String = "VISIVEL",
    val reportedCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Communication(
    @DocumentId val id: String = "",
    val scope: String = "NACIONAL",
    val provinceId: String = "luanda",
    val type: String = "COMUNICADO",
    val title: String = "",
    val body: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val whatsappChannel: String = "",
    val whatsappStatus: String = "NAO_ENVIADO",
    val readCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Meeting(
    @DocumentId val id: String = "",
    val scope: String = "NACIONAL",
    val provinceId: String = "luanda",
    val title: String = "",
    val agenda: String = "",
    val dateTimeText: String = "",
    val locationOrLink: String = "",
    val organizerUid: String = "",
    val organizerName: String = "",
    val minutesText: String = "",
    val status: String = "AGENDADA",
    val confirmedCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MeetingAttendance(
    @DocumentId val id: String = "",
    val userId: String = "",
    val memberName: String = "",
    val provinceId: String = "luanda",
    val status: String = "CONFIRMADA",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FinancialRecord(
    @DocumentId val id: String = "",
    val scope: String = "NACIONAL",
    val provinceId: String = "luanda",
    val type: String = "RECEITA",
    val category: String = "Quotas",
    val description: String = "",
    val amountKz: Double = 0.0,
    val referenceDoc: String = "",
    val memberUid: String = "",
    val recordedByUid: String = "",
    val recordedByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class EthicalCase(
    @DocumentId val id: String = "",
    val scope: String = "NACIONAL",
    val provinceId: String = "luanda",
    val caseNumber: String = "",
    val title: String = "",
    val description: String = "",
    val subjectName: String = "",
    val confidentiality: String = "RESTRITO",
    val status: String = "ABERTO",
    val opinionText: String = "",
    val decisionText: String = "",
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val provinceId: String = "luanda",
    val title: String = "",
    val message: String = "",
    val category: String = "SISTEMA",
    val readStatus: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorName: String = "",
    val actorRole: String = "",
    val action: String = "",
    val targetCollection: String = "",
    val targetId: String = "",
    val provinceId: String = "luanda",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InstitutionalSetting(
    @DocumentId val id: String = "",
    val motto: String = "Juntos em prol do bem maior",
    val statutesVersion: String = "Estatutos AJJ v2026",
    val monthlyQuotaKz: Double = 5000.0,
    val whatsappBusinessNumber: String = "+244923000000",
    val whatsappApiEnabled: Boolean = false,
    val officialAppUrl: String = "https://ajj.ao/sgajj",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

internal fun nonEmptyMap(vararg pairs: Pair<String, Any?>): Map<String, Any> =
    pairs.mapNotNull { (k, v) ->
        when (v) {
            null -> null
            is String -> if (v.isBlank()) null else k to v
            else -> k to v
        }
    }.toMap()

internal fun serverTime(): Any = FieldValue.serverTimestamp()
