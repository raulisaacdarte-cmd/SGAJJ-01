package com.example.data

import android.content.Context
import com.example.R
import com.example.model.AjjRole
import com.example.model.AngolaProvinces
import com.example.model.Application
import com.example.model.Appointment
import com.example.model.Article
import com.example.model.ArticleComment
import com.example.model.AuditLog
import com.example.model.ChatGroup
import com.example.model.ChatMessage
import com.example.model.Communication
import com.example.model.EthicalCase
import com.example.model.FinancialRecord
import com.example.model.InstitutionalDocument
import com.example.model.InstitutionalSetting
import com.example.model.Meeting
import com.example.model.MeetingAttendance
import com.example.model.MemberCard
import com.example.model.NotificationItem
import com.example.model.Province
import com.example.model.UserMember
import com.example.model.nonEmptyMap
import com.example.model.serverTime
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.coroutines.cancellation.CancellationException

class SgajjReadRepository(
    internal val db: FirebaseFirestore
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Sessão Google obrigatória para aceder ao SGAJJ.")

    private fun <T> Flow<T>.logFirestoreErrors(path: String, op: OperationType = OperationType.LIST): Flow<T> =
        catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            val toLog = fsErr ?: (error as? Exception)
            if (toLog != null && auth.currentUser != null) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    suspend fun ensureBootstrapAndUserProfile(firebaseUser: FirebaseUser): Result<UserMember> {
        val uid = firebaseUser.uid
        val userPath = "users/$uid"
        return try {
            // 1. Seed 21 provinces if missing
            val existingProvinces = db.collection("provinces").get().await()
            if (existingProvinces.size() < AngolaProvinces.ALL.size) {
                val existingIds = existingProvinces.documents.map { it.id }.toSet()
                val batch = db.batch()
                var count = 0
                for (prov in AngolaProvinces.ALL) {
                    if (prov.id !in existingIds) {
                        val ref = db.collection("provinces").document(prov.id)
                        batch.set(
                            ref,
                            nonEmptyMap(
                                "code" to prov.code,
                                "name" to prov.name,
                                "activeMembersCount" to 0L,
                                "createdAt" to serverTime(),
                                "updatedAt" to serverTime()
                            )
                        )
                        count++
                    }
                }
                if (count > 0) batch.commit().await()
            }

            // 2. Ensure current user profile exists
            val userDocRef = db.collection("users").document(uid)
            val snap = userDocRef.get().await()
            val email = firebaseUser.email.orEmpty()
            val isOfficialPresidente = email.equals("associacaodejovensjuristas@gmail.com", ignoreCase = true) &&
                firebaseUser.isEmailVerified

            if (!snap.exists()) {
                val role = if (isOfficialPresidente) AjjRole.PRESIDENTE else AjjRole.CANDIDATO
                val status = if (isOfficialPresidente) "ATIVO" else "PENDENTE"
                val memberNumber = if (isOfficialPresidente) "AJJ-NAC-0001" else null
                val category = if (isOfficialPresidente) "Direção Central" else "Candidato"
                val displayName = firebaseUser.displayName?.takeIf { it.isNotBlank() }
                    ?: if (isOfficialPresidente) "Presidente da AJJ" else email.substringBefore("@").ifBlank { "Jurista AJJ" }

                val payload = nonEmptyMap(
                    "userId" to uid,
                    "fullName" to displayName,
                    "email" to email.ifBlank { "$uid@ajj.ao" },
                    "provinceId" to "luanda",
                    "provinceName" to "Luanda",
                    "photoUrl" to firebaseUser.photoUrl?.toString(),
                    "role" to role.code,
                    "roleTitle" to role.title,
                    "memberNumber" to memberNumber,
                    "category" to category,
                    "status" to status,
                    "createdAt" to serverTime(),
                    "updatedAt" to serverTime()
                )
                userDocRef.set(payload).await()

                if (isOfficialPresidente) {
                    seedInitialInstitutionalContent(uid, displayName)
                }
            }

            val updated = userDocRef.get().await()
                .toObject(UserMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: UserMember(userId = uid, fullName = firebaseUser.displayName ?: "Membro AJJ")
            Result.success(updated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userPath)
            Result.failure(e)
        }
    }

    private suspend fun seedInitialInstitutionalContent(presUid: String, presName: String) {
        try {
            val settingsRef = db.collection("settings").document("institutional_config")
            if (!settingsRef.get().await().exists()) {
                settingsRef.set(
                    nonEmptyMap(
                        "motto" to "Juntos em prol do bem maior",
                        "statutesVersion" to "Estatutos AJJ — Edição 2026",
                        "monthlyQuotaKz" to 5000.0,
                        "whatsappBusinessNumber" to "+244923000000",
                        "whatsappApiEnabled" to false,
                        "officialAppUrl" to "https://ajj.ao/sgajj",
                        "updatedAt" to serverTime()
                    )
                ).await()
            }

            val nationalChatRef = db.collection("chat_groups").document("grupo_nacional_geral")
            if (!nationalChatRef.get().await().exists()) {
                nationalChatRef.set(
                    nonEmptyMap(
                        "name" to "Fórum Nacional de Associados",
                        "scope" to "NACIONAL",
                        "provinceId" to "luanda",
                        "description" to "Canal oficial de interação jurídica nacional da AJJ.",
                        "memberUids" to listOf(presUid),
                        "createdAt" to serverTime(),
                        "updatedAt" to serverTime()
                    )
                ).await()
            }

            val welcomeArticleRef = db.collection("articles").document("voz_juridica_inaugural")
            if (!welcomeArticleRef.get().await().exists()) {
                welcomeArticleRef.set(
                    nonEmptyMap(
                        "category" to "COMUNICADO",
                        "scope" to "NACIONAL",
                        "provinceId" to "luanda",
                        "provinceName" to "Luanda",
                        "title" to "Institucionalização Digital do SGAJJ — 21 Províncias de Angola",
                        "summary" to "A Associação de Jovens Juristas moderniza a sua gestão associativa nacional e provincial.",
                        "body" to "A Direção Central da Associação de Jovens Juristas (AJJ) apresenta o Sistema de Gestão SGAJJ, integrando todas as 21 províncias da República de Angola sob o lema «Juntos em prol do bem maior».",
                        "authorUid" to presUid,
                        "authorName" to presName,
                        "published" to true,
                        "likesCount" to 1L,
                        "commentsCount" to 0L,
                        "createdAt" to serverTime(),
                        "updatedAt" to serverTime()
                    )
                ).await()
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.WRITE, "bootstrap_seed")
        }
    }

    fun observeCurrentUser(uid: String): Flow<UserMember?> =
        db.collection("users").document(uid)
            .snapshots()
            .map { it.toObject(UserMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors("users/$uid", OperationType.GET)

    fun observeProvinces(): Flow<List<Province>> =
        db.collection("provinces")
            .snapshots()
            .map { snap ->
                snap.toObjects(Province::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.name }
            }
            .logFirestoreErrors("provinces")

    fun observeUsers(role: AjjRole, provinceId: String, uid: String): Flow<List<UserMember>> {
        val query = when {
            role.isNationalLeader -> db.collection("users")
            role.isProvincialLeader -> db.collection("users").whereEqualTo("provinceId", provinceId)
            else -> db.collection("users").whereEqualTo("userId", uid)
        }
        return query.snapshots()
            .map { snap ->
                snap.toObjects(UserMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.fullName }
            }
            .logFirestoreErrors("users")
    }

    fun observeApplications(role: AjjRole, provinceId: String, uid: String): Flow<List<Application>> {
        val query = when {
            role.isNationalLeader -> db.collection("applications")
            role.isProvincialLeader -> db.collection("applications").whereEqualTo("provinceId", provinceId)
            else -> db.collection("applications").whereEqualTo("userId", uid)
        }
        return query.snapshots()
            .map { snap ->
                snap.toObjects(Application::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logFirestoreErrors("applications")
    }

    fun observeAppointments(role: AjjRole, provinceId: String, uid: String): Flow<List<Appointment>> {
        val query = when {
            role.isNationalLeader -> db.collection("appointments")
            role.isProvincialLeader -> db.collection("appointments").whereEqualTo("provinceId", provinceId)
            else -> db.collection("appointments").whereEqualTo("nomineeUid", uid)
        }
        return query.snapshots()
            .map { snap ->
                snap.toObjects(Appointment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logFirestoreErrors("appointments")
    }

    fun observeMemberCards(role: AjjRole, provinceId: String, uid: String): Flow<List<MemberCard>> {
        val query = when {
            role.isNationalLeader -> db.collection("member_cards")
            role.isProvincialLeader -> db.collection("member_cards").whereEqualTo("provinceId", provinceId)
            else -> db.collection("member_cards").whereEqualTo("userId", uid)
        }
        return query.snapshots()
            .map { snap ->
                snap.toObjects(MemberCard::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logFirestoreErrors("member_cards")
    }

    suspend fun validateCardByCode(code: String): Result<MemberCard?> {
        return try {
            requireUserId()
            val cleaned = code.trim().uppercase()
            val snap = db.collection("member_cards")
                .whereEqualTo("validationCode", cleaned)
                .limit(1)
                .get()
                .await()
            val card = snap.toObjects(MemberCard::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .firstOrNull()
            Result.success(card)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "member_cards")
            Result.failure(e)
        }
    }

    fun observeDocuments(role: AjjRole, provinceId: String, uid: String): Flow<List<InstitutionalDocument>> {
        if (role.isNationalLeader) {
            return db.collection("documents").snapshots()
                .map { snap ->
                    snap.toObjects(InstitutionalDocument::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors("documents")
        }
        val personalFlow = db.collection("documents")
            .whereEqualTo("targetUid", uid)
            .snapshots()
            .map { it.toObjects(InstitutionalDocument::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors("documents_personal")

        if (!role.isApprovedMember) {
            return personalFlow.map { it.sortedByDescending { d -> d.createdAt?.seconds ?: 0L } }
        }

        val nationalFlow = db.collection("documents")
            .whereEqualTo("scope", "NACIONAL")
            .snapshots()
            .map { it.toObjects(InstitutionalDocument::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors("documents_national")

        val provincialFlow = db.collection("documents")
            .whereEqualTo("scope", "PROVINCIAL")
            .whereEqualTo("provinceId", provinceId)
            .snapshots()
            .map { it.toObjects(InstitutionalDocument::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors("documents_provincial")

        return combine(nationalFlow, provincialFlow, personalFlow) { nat, prov, pers ->
            (nat + prov + pers).distinctBy { it.id }
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
    }

    fun observeArticles(role: AjjRole): Flow<List<Article>> {
        val query = if (role.isNationalLeader) {
            db.collection("articles")
        } else {
            db.collection("articles").whereEqualTo("published", true)
        }
        return query.snapshots()
            .map { snap ->
                snap.toObjects(Article::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logFirestoreErrors("articles")
    }

    fun observeArticleComments(articleId: String): Flow<List<ArticleComment>> =
        db.collection("articles").document(articleId).collection("comments")
            .snapshots()
            .map { snap ->
                snap.toObjects(ArticleComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt?.seconds ?: 0L }
            }
            .logFirestoreErrors("articles/$articleId/comments")

    fun observeChatGroups(role: AjjRole, provinceId: String, uid: String): Flow<List<ChatGroup>> {
        if (role.isNationalLeader) {
            return db.collection("chat_groups").snapshots()
                .map { it.toObjects(ChatGroup::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors("chat_groups")
        }
        if (!role.isApprovedMember) return flowOf(emptyList())

        val nationalFlow = db.collection("chat_groups")
            .whereEqualTo("scope", "NACIONAL")
            .snapshots()
            .map { it.toObjects(ChatGroup::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors("chat_groups_national")

        val provFlow = db.collection("chat_groups")
            .whereEqualTo("scope", "PROVINCIAL")
            .whereEqualTo("provinceId", provinceId)
            .snapshots()
            .map { it.toObjects(ChatGroup::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors("chat_groups_prov")

        return combine(nationalFlow, provFlow) { nat, prov ->
            (nat + prov).distinctBy { it.id }.sortedBy { it.name }
        }
    }

    fun observeChatMessages(groupId: String): Flow<List<ChatMessage>> =
        db.collection("chat_groups").document(groupId).collection("messages")
            .snapshots()
            .map { snap ->
                snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt?.seconds ?: 0L }
            }
            .logFirestoreErrors("chat_groups/$groupId/messages")

    fun observeCommunications(role: AjjRole, provinceId: String): Flow<List<Communication>> {
        if (role.isNationalLeader) {
            return db.collection("communications").snapshots()
                .map { snap ->
                    snap.toObjects(Communication::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors("communications")
        }
        if (!role.isApprovedMember) return flowOf(emptyList())

        val nationalFlow = db.collection("communications")
            .whereEqualTo("scope", "NACIONAL")
            .snapshots()
            .map { it.toObjects(Communication::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors("communications_national")

        val provFlow = db.collection("communications")
            .whereEqualTo("scope", "PROVINCIAL")
            .whereEqualTo("provinceId", provinceId)
            .snapshots()
            .map { it.toObjects(Communication::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors("communications_prov")

        return combine(nationalFlow, provFlow) { nat, prov ->
            (nat + prov).distinctBy { it.id }.sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
    }

    fun observeMeetings(role: AjjRole, provinceId: String): Flow<List<Meeting>> {
        if (role.isNationalLeader) {
            return db.collection("meetings").snapshots()
                .map { snap ->
                    snap.toObjects(Meeting::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors("meetings")
        }
        if (!role.isApprovedMember) return flowOf(emptyList())

        val nationalFlow = db.collection("meetings")
            .whereEqualTo("scope", "NACIONAL")
            .snapshots()
            .map { it.toObjects(Meeting::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors("meetings_national")

        val provFlow = db.collection("meetings")
            .whereEqualTo("scope", "PROVINCIAL")
            .whereEqualTo("provinceId", provinceId)
            .snapshots()
            .map { it.toObjects(Meeting::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors("meetings_prov")

        return combine(nationalFlow, provFlow) { nat, prov ->
            (nat + prov).distinctBy { it.id }.sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
    }

    fun observeMeetingAttendance(meetingId: String, role: AjjRole, provinceId: String, uid: String): Flow<List<MeetingAttendance>> {
        val base = db.collection("meetings").document(meetingId).collection("attendance")
        val query = when {
            role.isNationalLeader -> base
            role.isProvincialLeader -> base.whereEqualTo("provinceId", provinceId)
            else -> base.whereEqualTo("userId", uid)
        }
        return query.snapshots()
            .map { it.toObjects(MeetingAttendance::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors("meetings/$meetingId/attendance")
    }

    fun observeFinancialRecords(role: AjjRole, provinceId: String): Flow<List<FinancialRecord>> {
        val query = when {
            role == AjjRole.PRESIDENTE || role == AjjRole.DIRETOR_FINANCAS -> db.collection("financial_records")
            role == AjjRole.COORDENADOR_PROVINCIAL || role == AjjRole.SEC_PROV_FINANCAS ->
                db.collection("financial_records")
                    .whereEqualTo("scope", "PROVINCIAL")
                    .whereEqualTo("provinceId", provinceId)
            else -> return flowOf(emptyList())
        }
        return query.snapshots()
            .map { snap ->
                snap.toObjects(FinancialRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logFirestoreErrors("financial_records")
    }

    fun observeEthicalCases(role: AjjRole, provinceId: String): Flow<List<EthicalCase>> {
        val query = when {
            role == AjjRole.PRESIDENTE || role == AjjRole.DIRETOR_ETICA -> db.collection("ethical_cases")
            role == AjjRole.COORDENADOR_PROVINCIAL || role == AjjRole.SEC_PROV_ETICA ->
                db.collection("ethical_cases")
                    .whereEqualTo("scope", "PROVINCIAL")
                    .whereEqualTo("provinceId", provinceId)
            else -> return flowOf(emptyList())
        }
        return query.snapshots()
            .map { snap ->
                snap.toObjects(EthicalCase::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logFirestoreErrors("ethical_cases")
    }

    fun observeNotifications(uid: String): Flow<List<NotificationItem>> =
        db.collection("notifications")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(NotificationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logFirestoreErrors("notifications")

    fun observeAuditLogs(role: AjjRole): Flow<List<AuditLog>> {
        if (role !in listOf(AjjRole.PRESIDENTE, AjjRole.DIRETOR_ETICA, AjjRole.SECRETARIO_NACIONAL)) {
            return flowOf(emptyList())
        }
        return db.collection("audit_logs")
            .snapshots()
            .map { snap ->
                snap.toObjects(AuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logFirestoreErrors("audit_logs")
    }

    fun observeSettings(): Flow<InstitutionalSetting> = flow {
        requireUserId()
        emitAll(
            db.collection("settings").document("institutional_config")
                .snapshots()
                .map { snap ->
                    snap.toObject(InstitutionalSetting::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: InstitutionalSetting()
                }
                .logFirestoreErrors("settings/institutional_config", OperationType.GET)
        )
    }
}
