package com.example.data

import com.example.model.AjjRole
import com.example.model.AngolaProvinces
import com.example.model.Application
import com.example.model.UserMember
import com.example.model.nonEmptyMap
import com.example.model.serverTime
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.cancellation.CancellationException

class SgajjWriteRepository(
    private val db: FirebaseFirestore
) {
    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Autenticação Google necessária para realizar esta operação.")

    private fun shortCode(prefix: String): String {
        val random = UUID.randomUUID().toString().replace("-", "").take(6).uppercase()
        return "$prefix-$random"
    }

    private fun todayIso(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private suspend fun recordAudit(
        actor: UserMember,
        action: String,
        targetCollection: String,
        targetId: String,
        provinceId: String,
        details: String
    ) {
        val ref = db.collection("audit_logs").document()
        ref.set(
            nonEmptyMap(
                "actorUid" to actor.userId,
                "actorName" to actor.fullName,
                "actorRole" to actor.role,
                "action" to action,
                "targetCollection" to targetCollection,
                "targetId" to targetId,
                "provinceId" to provinceId,
                "details" to details.take(900),
                "createdAt" to serverTime()
            )
        ).await()
    }

    private suspend fun sendNotification(
        targetUserId: String,
        provinceId: String,
        title: String,
        message: String,
        category: String
    ) {
        val ref = db.collection("notifications").document()
        ref.set(
            nonEmptyMap(
                "userId" to targetUserId,
                "provinceId" to provinceId,
                "title" to title.take(150),
                "message" to message.take(950),
                "category" to category,
                "readStatus" to false,
                "createdAt" to serverTime(),
                "updatedAt" to serverTime()
            )
        ).await()
    }

    // 1. Perfil Pessoal (Campos autorizados ao próprio associado)
    suspend fun updateOwnProfile(
        uid: String,
        fullName: String,
        phone: String,
        whatsapp: String,
        municipality: String,
        address: String,
        academicDegree: String,
        legalArea: String,
        institution: String,
        photoUrl: String
    ): Result<Unit> {
        val path = "users/$uid"
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid) { "Utilizador inválido." }
            require(fullName.trim().length >= 2) { "O nome completo deve ter pelo menos 2 caracteres." }
            val updates = mutableMapOf<String, Any>(
                "fullName" to fullName.trim().take(120),
                "updatedAt" to serverTime()
            )
            if (phone.isNotBlank()) updates["phone"] = phone.trim().take(40)
            if (whatsapp.isNotBlank()) updates["whatsapp"] = whatsapp.trim().take(40)
            if (municipality.isNotBlank()) updates["municipality"] = municipality.trim().take(80)
            if (address.isNotBlank()) updates["address"] = address.trim().take(240)
            if (academicDegree.isNotBlank()) updates["academicDegree"] = academicDegree.trim().take(120)
            if (legalArea.isNotBlank()) updates["legalArea"] = legalArea.trim().take(120)
            if (institution.isNotBlank()) updates["institution"] = institution.trim().take(160)
            if (photoUrl.isNotBlank()) updates["photoUrl"] = photoUrl.trim().take(500)
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // 2. Candidatura de Adesão
    suspend fun submitApplication(
        fullName: String,
        birthDate: String,
        gender: String,
        biNumber: String,
        email: String,
        phone: String,
        whatsapp: String,
        provinceId: String,
        municipality: String,
        address: String,
        academicDegree: String,
        legalArea: String,
        institution: String,
        photoUrl: String,
        documentsSummary: String,
        acceptedStatutes: Boolean
    ): Result<String> {
        val path = "applications"
        return try {
            val uid = requireUserId()
            require(fullName.trim().length >= 2) { "Indique o nome completo." }
            require(biNumber.trim().length >= 4) { "Indique o número do Bilhete de Identidade." }
            require(whatsapp.trim().startsWith("+")) { "Indique o WhatsApp com indicativo internacional (ex: +244...)." }
            require(acceptedStatutes) { "É obrigatório aceitar os Estatutos e Regulamentos da AJJ." }

            val prov = AngolaProvinces.findById(provinceId)
                ?: throw IllegalArgumentException("Selecione uma das 21 províncias oficiais de Angola.")

            val appNum = "CAND-${prov.code}-${System.currentTimeMillis().toString().takeLast(5)}"
            val docRef = db.collection("applications").document()
            docRef.set(
                nonEmptyMap(
                    "userId" to uid,
                    "applicationNumber" to appNum,
                    "fullName" to fullName.trim().take(120),
                    "birthDate" to birthDate.trim().take(30),
                    "gender" to gender.trim().take(30),
                    "biNumber" to biNumber.trim().take(40),
                    "email" to email.trim().take(160),
                    "phone" to phone.trim().take(40),
                    "whatsapp" to whatsapp.trim().take(40),
                    "provinceId" to prov.id,
                    "provinceName" to prov.name,
                    "municipality" to municipality.trim().take(80),
                    "address" to address.trim().take(240),
                    "academicDegree" to academicDegree.trim().take(120),
                    "legalArea" to legalArea.trim().take(120),
                    "institution" to institution.trim().take(160),
                    "photoUrl" to photoUrl.trim().take(500),
                    "documentsSummary" to documentsSummary.trim().take(500),
                    "acceptedStatutes" to true,
                    "status" to "PENDENTE",
                    "createdAt" to serverTime(),
                    "updatedAt" to serverTime()
                )
            ).await()

            sendNotification(
                targetUserId = uid,
                provinceId = prov.id,
                title = "Candidatura Recebida ($appNum)",
                message = "A sua candidatura para a Província de ${prov.name} foi registada e encaminhada para análise administrativa.",
                category = "CANDIDATURA"
            )
            Result.success(appNum)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // 3. Análise e Aprovação de Candidatura (+ geração automática de Associado e Cartão Digital)
    suspend fun reviewApplication(
        actor: UserMember,
        application: Application,
        newStatus: String,
        reviewNotes: String
    ): Result<Unit> {
        val path = "applications/${application.id}"
        return try {
            val uid = requireUserId()
            require(application.id.isNotBlank()) { "ID da candidatura inválido." }

            db.collection("applications").document(application.id).update(
                nonEmptyMap(
                    "status" to newStatus,
                    "reviewNotes" to reviewNotes.trim().take(500),
                    "reviewedByUid" to uid,
                    "updatedAt" to serverTime()
                )
            ).await()

            if (newStatus == "APROVADA") {
                val prov = AngolaProvinces.findById(application.provinceId)
                val provCode = prov?.code ?: "ANG"
                val memberNumber = "AJJ-$provCode-${System.currentTimeMillis().toString().takeLast(4)}"
                val validationCode = shortCode("VAL")

                val userRef = db.collection("users").document(application.userId)
                if (userRef.get().await().exists()) {
                    userRef.update(
                        nonEmptyMap(
                            "fullName" to application.fullName,
                            "phone" to application.phone,
                            "whatsapp" to application.whatsapp,
                            "biNumber" to application.biNumber,
                            "birthDate" to application.birthDate,
                            "gender" to application.gender,
                            "provinceId" to application.provinceId,
                            "provinceName" to application.provinceName,
                            "municipality" to application.municipality,
                            "address" to application.address,
                            "academicDegree" to application.academicDegree,
                            "legalArea" to application.legalArea,
                            "institution" to application.institution,
                            "photoUrl" to application.photoUrl,
                            "role" to AjjRole.ASSOCIADO.code,
                            "roleTitle" to AjjRole.ASSOCIADO.title,
                            "memberNumber" to memberNumber,
                            "category" to "Associado Efetivo",
                            "status" to "ATIVO",
                            "updatedAt" to serverTime()
                        )
                    ).await()
                }

                // Gerar Cartão Digital automaticamente
                val cardRef = db.collection("member_cards").document(application.userId)
                cardRef.set(
                    nonEmptyMap(
                        "userId" to application.userId,
                        "memberNumber" to memberNumber,
                        "fullName" to application.fullName,
                        "provinceId" to application.provinceId,
                        "provinceName" to application.provinceName,
                        "category" to "Associado Efetivo",
                        "status" to "ATIVO",
                        "validationCode" to validationCode,
                        "photoUrl" to application.photoUrl,
                        "issuedDate" to todayIso(),
                        "expiresDate" to "2028-12-31",
                        "createdAt" to serverTime(),
                        "updatedAt" to serverTime()
                    )
                ).await()

                // Atualizar contador da província
                db.collection("provinces").document(application.provinceId).update(
                    mapOf(
                        "activeMembersCount" to FieldValue.increment(1L),
                        "updatedAt" to serverTime()
                    )
                ).await()

                sendNotification(
                    targetUserId = application.userId,
                    provinceId = application.provinceId,
                    title = "Adesão Aprovada — N.º $memberNumber",
                    message = "Parabéns! A sua candidatura foi aprovada e o seu Cartão Digital de Associado já está disponível.",
                    category = "ADMISSAO"
                )
            } else {
                sendNotification(
                    targetUserId = application.userId,
                    provinceId = application.provinceId,
                    title = "Atualização da Candidatura ${application.applicationNumber}",
                    message = "Estado atualizado para: $newStatus. ${reviewNotes.trim()}",
                    category = "CANDIDATURA"
                )
            }

            recordAudit(
                actor = actor,
                action = "CANDIDATURA_$newStatus",
                targetCollection = "applications",
                targetId = application.id,
                provinceId = application.provinceId,
                details = "Candidatura ${application.applicationNumber} (${application.fullName}) -> $newStatus"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // 4. Nomeações (3 Módulos Estritamente Separados + Despacho e Termo de Posse Automáticos)
    suspend fun registerAppointment(
        actor: UserMember,
        category: String, // "DIRECAO_CENTRAL" | "COORDENADOR_PROVINCIAL" | "EQUIPA_PROVINCIAL"
        targetRole: AjjRole,
        provinceId: String,
        nominee: UserMember,
        startDate: String
    ): Result<String> {
        return try {
            val uid = requireUserId()
            val prov = AngolaProvinces.findById(provinceId)
                ?: throw IllegalArgumentException("Província inválida.")

            val prefix = when (category) {
                "DIRECAO_CENTRAL" -> "PRES-DC"
                "COORDENADOR_PROVINCIAL" -> "PRES-CP"
                else -> "PROV-${prov.code}"
            }
            val seq = System.currentTimeMillis().toString().takeLast(4)
            val decreeNumber = "DESP-$prefix-$seq/2026"
            val termNumber = "TP-$prefix-$seq/2026"
            val roleFullTitle = if (category == "COORDENADOR_PROVINCIAL") {
                "Coordenador(a) Provincial de ${prov.name}"
            } else {
                targetRole.title
            }

            val apptRef = db.collection("appointments").document()
            apptRef.set(
                nonEmptyMap(
                    "category" to category,
                    "roleCode" to targetRole.code,
                    "roleTitle" to roleFullTitle,
                    "provinceId" to prov.id,
                    "provinceName" to prov.name,
                    "nomineeUid" to nominee.userId,
                    "nomineeName" to nominee.fullName,
                    "appointedByUid" to uid,
                    "appointedByName" to actor.fullName,
                    "startDate" to startDate.ifBlank { todayIso() },
                    "decreeNumber" to decreeNumber,
                    "termNumber" to termNumber,
                    "status" to "ATIVA",
                    "createdAt" to serverTime(),
                    "updatedAt" to serverTime()
                )
            ).await()

            // Atualizar cargo do associado
            val memberNum = nominee.memberNumber.ifBlank { "AJJ-${prov.code}-$seq" }
            db.collection("users").document(nominee.userId).update(
                nonEmptyMap(
                    "role" to targetRole.code,
                    "roleTitle" to roleFullTitle,
                    "provinceId" to prov.id,
                    "provinceName" to prov.name,
                    "category" to if (category == "DIRECAO_CENTRAL") "Direção Central" else "Coordenação Provincial",
                    "memberNumber" to memberNum,
                    "status" to "ATIVO",
                    "updatedAt" to serverTime()
                )
            ).await()

            // Se for Coordenador Provincial, atualizar a província
            if (category == "COORDENADOR_PROVINCIAL") {
                db.collection("provinces").document(prov.id).update(
                    nonEmptyMap(
                        "coordinatorUid" to nominee.userId,
                        "coordinatorName" to nominee.fullName,
                        "updatedAt" to serverTime()
                    )
                ).await()
            }

            val docScope = if (category == "EQUIPA_PROVINCIAL") "PROVINCIAL" else "NACIONAL"
            val decreeDocType = if (category == "EQUIPA_PROVINCIAL") "DESPACHO_PROVINCIAL" else "DESPACHO_NOMEACAO"

            // Gerar Despacho no Arquivo Institucional
            db.collection("documents").document().set(
                nonEmptyMap(
                    "docType" to decreeDocType,
                    "scope" to docScope,
                    "provinceId" to prov.id,
                    "targetUid" to nominee.userId,
                    "documentNumber" to decreeNumber,
                    "validationCode" to shortCode("DOC"),
                    "title" to "Despacho de Nomeação — $roleFullTitle",
                    "body" to "Nos termos dos Estatutos da Associação de Jovens Juristas (AJJ), é nomeado(a) ${nominee.fullName} para o cargo de $roleFullTitle (${prov.name}), com efeitos a partir de ${startDate.ifBlank { todayIso() }}.\n\n«Juntos em prol do bem maior».",
                    "issuerUid" to uid,
                    "issuerName" to actor.fullName,
                    "issuerRole" to actor.roleTitle,
                    "createdAt" to serverTime(),
                    "updatedAt" to serverTime()
                )
            ).await()

            // Gerar Termo de Posse no Arquivo Institucional
            db.collection("documents").document().set(
                nonEmptyMap(
                    "docType" to "TERMO_POSSE",
                    "scope" to docScope,
                    "provinceId" to prov.id,
                    "targetUid" to nominee.userId,
                    "documentNumber" to termNumber,
                    "validationCode" to shortCode("TP"),
                    "title" to "Termo de Posse — $roleFullTitle",
                    "body" to "Aos ${todayIso()}, perante ${actor.fullName} (${actor.roleTitle}), tomou posse solene ${nominee.fullName} no cargo de $roleFullTitle da Associação de Jovens Juristas, jurando cumprir e fazer cumprir os Estatutos e a ética jurídica angolana.",
                    "issuerUid" to uid,
                    "issuerName" to actor.fullName,
                    "issuerRole" to actor.roleTitle,
                    "createdAt" to serverTime(),
                    "updatedAt" to serverTime()
                )
            ).await()

            sendNotification(
                targetUserId = nominee.userId,
                provinceId = prov.id,
                title = "Nomeação Oficial: $roleFullTitle",
                message = "Foi nomeado(a) para $roleFullTitle. Despacho $decreeNumber e Termo de Posse $termNumber arquivados.",
                category = "NOMEACAO"
            )

            recordAudit(
                actor = actor,
                action = "NOMEACAO_$category",
                targetCollection = "appointments",
                targetId = apptRef.id,
                provinceId = prov.id,
                details = "${nominee.fullName} nomeado(a) para $roleFullTitle ($decreeNumber)"
            )
            Result.success(decreeNumber)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "appointments")
            Result.failure(e)
        }
    }

    // 5. Gestão de Conta (Suspender / Reativar / Eliminar com Auditoria)
    suspend fun updateMemberStatus(actor: UserMember, target: UserMember, newStatus: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("users").document(target.userId).update(
                mapOf("status" to newStatus, "updatedAt" to serverTime())
            ).await()
            val cardRef = db.collection("member_cards").document(target.userId)
            if (cardRef.get().await().exists()) {
                val cardStatus = if (newStatus == "ATIVO") "ATIVO" else "SUSPENSO"
                cardRef.update(mapOf("status" to cardStatus, "updatedAt" to serverTime())).await()
            }
            recordAudit(
                actor = actor,
                action = "CONTA_$newStatus",
                targetCollection = "users",
                targetId = target.userId,
                provinceId = target.provinceId,
                details = "Estado da conta de ${target.fullName} alterado para $newStatus"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/${target.userId}")
            Result.failure(e)
        }
    }

    suspend fun deleteMemberAccount(actor: UserMember, target: UserMember): Result<Unit> {
        return try {
            requireUserId()
            db.collection("users").document(target.userId).delete().await()
            recordAudit(
                actor = actor,
                action = "CONTA_ELIMINADA",
                targetCollection = "users",
                targetId = target.userId,
                provinceId = target.provinceId,
                details = "Eliminação de conta: ${target.fullName} (${target.email})"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/${target.userId}")
            Result.failure(e)
        }
    }

    // 6. Gestão de Cartões (Suspender / Renovar)
    suspend fun updateMemberCardStatus(actor: UserMember, cardId: String, provinceId: String, newStatus: String, newExpires: String? = null): Result<Unit> {
        return try {
            requireUserId()
            val map = mutableMapOf<String, Any>("status" to newStatus, "updatedAt" to serverTime())
            if (!newExpires.isNullOrBlank()) map["expiresDate"] = newExpires
            db.collection("member_cards").document(cardId).update(map).await()
            recordAudit(
                actor = actor,
                action = "CARTAO_$newStatus",
                targetCollection = "member_cards",
                targetId = cardId,
                provinceId = provinceId,
                details = "Cartão $cardId atualizado para $newStatus"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "member_cards/$cardId")
            Result.failure(e)
        }
    }

    // 7. Emissão e Arquivo de Documentos Institucionais
    suspend fun createDocument(
        actor: UserMember,
        docType: String,
        scope: String,
        provinceId: String,
        title: String,
        body: String,
        attachmentName: String = "",
        attachmentMimeType: String = ""
    ): Result<String> {
        return try {
            val uid = requireUserId()
            require(title.trim().length >= 2) { "Título obrigatório." }
            require(body.trim().length >= 2) { "Conteúdo do documento obrigatório." }
            val prov = AngolaProvinces.findById(provinceId)
            val docNum = "${docType.take(4)}-${prov?.code ?: "NAC"}-${System.currentTimeMillis().toString().takeLast(4)}/2026"
            val docRef = db.collection("documents").document()
            docRef.set(
                nonEmptyMap(
                    "docType" to docType,
                    "scope" to scope,
                    "provinceId" to provinceId,
                    "targetUid" to if (scope == "PESSOAL") uid else null,
                    "documentNumber" to docNum,
                    "validationCode" to shortCode("DOC"),
                    "title" to title.trim().take(200),
                    "body" to body.trim().take(8000),
                    "issuerUid" to uid,
                    "issuerName" to actor.fullName,
                    "issuerRole" to actor.roleTitle,
                    "attachmentName" to attachmentName.take(200),
                    "attachmentMimeType" to attachmentMimeType.take(100),
                    "createdAt" to serverTime(),
                    "updatedAt" to serverTime()
                )
            ).await()
            recordAudit(
                actor = actor,
                action = "DOCUMENTO_EMITIDO",
                targetCollection = "documents",
                targetId = docRef.id,
                provinceId = provinceId,
                details = "Documento $docNum ($title)"
            )
            Result.success(docNum)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "documents")
            Result.failure(e)
        }
    }

    // 8. A Voz Jurídica (Publicação, Reação e Comentários/Moderação)
    suspend fun publishArticle(
        actor: UserMember,
        category: String,
        scope: String,
        provinceId: String,
        title: String,
        summary: String,
        body: String,
        mediaLabel: String
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            val prov = AngolaProvinces.findById(provinceId)
            val ref = db.collection("articles").document()
            ref.set(
                nonEmptyMap(
                    "category" to category,
                    "scope" to scope,
                    "provinceId" to provinceId,
                    "provinceName" to (prov?.name ?: "Nacional"),
                    "title" to title.trim().take(200),
                    "summary" to summary.trim().take(400),
                    "body" to body.trim().take(10000),
                    "authorUid" to uid,
                    "authorName" to actor.fullName,
                    "mediaLabel" to mediaLabel.trim().take(200),
                    "published" to true,
                    "likesCount" to 0L,
                    "commentsCount" to 0L,
                    "createdAt" to serverTime(),
                    "updatedAt" to serverTime()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "articles")
            Result.failure(e)
        }
    }

    suspend fun likeArticle(articleId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("articles").document(articleId).update(
                mapOf("likesCount" to FieldValue.increment(1L), "updatedAt" to serverTime())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "articles/$articleId")
            Result.failure(e)
        }
    }

    suspend fun addArticleComment(actor: UserMember, articleId: String, text: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            require(text.trim().isNotEmpty()) { "Escreva um comentário." }
            val commentRef = db.collection("articles").document(articleId).collection("comments").document()
            commentRef.set(
                nonEmptyMap(
                    "authorUid" to uid,
                    "authorName" to actor.fullName,
                    "provinceId" to actor.provinceId,
                    "text" to text.trim().take(1500),
                    "moderationStatus" to "VISIVEL",
                    "createdAt" to serverTime(),
                    "updatedAt" to serverTime()
                )
            ).await()
            db.collection("articles").document(articleId).update(
                mapOf("commentsCount" to FieldValue.increment(1L), "updatedAt" to serverTime())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "articles/$articleId/comments")
            Result.failure(e)
        }
    }

    suspend fun reportOrModerateComment(articleId: String, commentId: String, newStatus: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            db.collection("articles").document(articleId).collection("comments").document(commentId).update(
                mapOf(
                    "moderationStatus" to newStatus,
                    "reportedBy" to uid,
                    "updatedAt" to serverTime()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "articles/$articleId/comments/$commentId")
            Result.failure(e)
        }
    }

    // 9. Chat dos Associados
    suspend fun createChatGroup(name: String, scope: String, provinceId: String, description: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            val ref = db.collection("chat_groups").document()
            ref.set(
                nonEmptyMap(
                    "name" to name.trim().take(120),
                    "scope" to scope,
                    "provinceId" to provinceId,
                    "description" to description.trim().take(300),
                    "memberUids" to listOf(uid),
                    "createdAt" to serverTime(),
                    "updatedAt" to serverTime()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "chat_groups")
            Result.failure(e)
        }
    }

    suspend fun sendChatMessage(actor: UserMember, groupId: String, text: String, attachmentName: String = ""): Result<Unit> {
        return try {
            val uid = requireUserId()
            require(text.trim().isNotEmpty()) { "Mensagem vazia." }
            val ref = db.collection("chat_groups").document(groupId).collection("messages").document()
            ref.set(
                nonEmptyMap(
                    "senderUid" to uid,
                    "senderName" to actor.fullName,
                    "senderRole" to actor.roleTitle,
                    "provinceId" to actor.provinceId,
                    "text" to text.trim().take(2000),
                    "attachmentName" to attachmentName.trim().take(200),
                    "moderationStatus" to "VISIVEL",
                    "reportedCount" to 0L,
                    "createdAt" to serverTime(),
                    "updatedAt" to serverTime()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "chat_groups/$groupId/messages")
            Result.failure(e)
        }
    }

    suspend fun reportChatMessage(groupId: String, messageId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("chat_groups").document(groupId).collection("messages").document(messageId).update(
                mapOf(
                    "moderationStatus" to "DENUNCIADO",
                    "reportedCount" to FieldValue.increment(1L),
                    "updatedAt" to serverTime()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "chat_groups/$groupId/messages/$messageId")
            Result.failure(e)
        }
    }

    // 10. Mensagens, Comunicados & WhatsApp
    suspend fun sendCommunication(
        actor: UserMember,
        scope: String,
        provinceId: String,
        type: String,
        title: String,
        body: String,
        whatsappChannel: String,
        whatsappStatus: String
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            val ref = db.collection("communications").document()
            ref.set(
                nonEmptyMap(
                    "scope" to scope,
                    "provinceId" to provinceId,
                    "type" to type,
                    "title" to title.trim().take(200),
                    "body" to body.trim().take(5000),
                    "senderUid" to uid,
                    "senderName" to actor.fullName,
                    "whatsappChannel" to whatsappChannel.take(60),
                    "whatsappStatus" to whatsappStatus,
                    "readCount" to 0L,
                    "createdAt" to serverTime(),
                    "updatedAt" to serverTime()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "communications")
            Result.failure(e)
        }
    }

    suspend fun markCommunicationRead(commId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("communications").document(commId).update(
                mapOf("readCount" to FieldValue.increment(1L), "updatedAt" to serverTime())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "communications/$commId")
            Result.failure(e)
        }
    }

    // 11. Reuniões e Convocatórias
    suspend fun createMeeting(
        actor: UserMember,
        scope: String,
        provinceId: String,
        title: String,
        agenda: String,
        dateTimeText: String,
        locationOrLink: String
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            val ref = db.collection("meetings").document()
            ref.set(
                nonEmptyMap(
                    "scope" to scope,
                    "provinceId" to provinceId,
                    "title" to title.trim().take(200),
                    "agenda" to agenda.trim().take(3000),
                    "dateTimeText" to dateTimeText.trim().take(80),
                    "locationOrLink" to locationOrLink.trim().take(300),
                    "organizerUid" to uid,
                    "organizerName" to actor.fullName,
                    "status" to "AGENDADA",
                    "confirmedCount" to 0L,
                    "createdAt" to serverTime(),
                    "updatedAt" to serverTime()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "meetings")
            Result.failure(e)
        }
    }

    suspend fun confirmMeetingAttendance(actor: UserMember, meetingId: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            val attRef = db.collection("meetings").document(meetingId).collection("attendance").document(uid)
            val existed = attRef.get().await().exists()
            attRef.set(
                nonEmptyMap(
                    "userId" to uid,
                    "memberName" to actor.fullName,
                    "provinceId" to actor.provinceId,
                    "status" to "CONFIRMADA",
                    "createdAt" to serverTime(),
                    "updatedAt" to serverTime()
                )
            ).await()
            if (!existed) {
                db.collection("meetings").document(meetingId).update(
                    mapOf("confirmedCount" to FieldValue.increment(1L), "updatedAt" to serverTime())
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "meetings/$meetingId/attendance/${actor.userId}")
            Result.failure(e)
        }
    }

    suspend fun saveMeetingMinutes(actor: UserMember, meetingId: String, provinceId: String, minutesText: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("meetings").document(meetingId).update(
                mapOf(
                    "minutesText" to minutesText.trim().take(6000),
                    "status" to "REALIZADA",
                    "updatedAt" to serverTime()
                )
            ).await()
            recordAudit(
                actor = actor,
                action = "ATA_REGISTADA",
                targetCollection = "meetings",
                targetId = meetingId,
                provinceId = provinceId,
                details = "Ata registada para reunião $meetingId"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "meetings/$meetingId")
            Result.failure(e)
        }
    }

    // 12. Gestão Financeira
    suspend fun recordFinancialEntry(
        actor: UserMember,
        scope: String,
        provinceId: String,
        type: String,
        category: String,
        description: String,
        amountKz: Double,
        referenceDoc: String
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            require(amountKz > 0.0) { "O valor em Kwanzas deve ser superior a zero." }
            val ref = db.collection("financial_records").document()
            ref.set(
                nonEmptyMap(
                    "scope" to scope,
                    "provinceId" to provinceId,
                    "type" to type,
                    "category" to category.trim().take(80),
                    "description" to description.trim().take(500),
                    "amountKz" to amountKz,
                    "referenceDoc" to referenceDoc.trim().take(120),
                    "recordedByUid" to uid,
                    "recordedByName" to actor.fullName,
                    "createdAt" to serverTime(),
                    "updatedAt" to serverTime()
                )
            ).await()
            recordAudit(
                actor = actor,
                action = "FINANCEIRO_$type",
                targetCollection = "financial_records",
                targetId = ref.id,
                provinceId = provinceId,
                details = "$type: $amountKz AOA — $description"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "financial_records")
            Result.failure(e)
        }
    }

    // 13. Fiscalização Ética
    suspend fun createEthicalCase(
        actor: UserMember,
        scope: String,
        provinceId: String,
        title: String,
        description: String,
        subjectName: String,
        confidentiality: String
    ): Result<String> {
        return try {
            val uid = requireUserId()
            val caseNum = shortCode("ETICA")
            val ref = db.collection("ethical_cases").document()
            ref.set(
                nonEmptyMap(
                    "scope" to scope,
                    "provinceId" to provinceId,
                    "caseNumber" to caseNum,
                    "title" to title.trim().take(200),
                    "description" to description.trim().take(4000),
                    "subjectName" to subjectName.trim().take(120),
                    "confidentiality" to confidentiality,
                    "status" to "ABERTO",
                    "createdByUid" to uid,
                    "createdAt" to serverTime(),
                    "updatedAt" to serverTime()
                )
            ).await()
            recordAudit(
                actor = actor,
                action = "PROCESSO_ETICO_ABERTO",
                targetCollection = "ethical_cases",
                targetId = ref.id,
                provinceId = provinceId,
                details = "Processo $caseNum aberto ($confidentiality)"
            )
            Result.success(caseNum)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "ethical_cases")
            Result.failure(e)
        }
    }

    suspend fun updateEthicalCase(
        actor: UserMember,
        caseId: String,
        provinceId: String,
        status: String,
        opinionText: String,
        decisionText: String
    ): Result<Unit> {
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>(
                "status" to status,
                "updatedAt" to serverTime()
            )
            if (opinionText.isNotBlank()) updates["opinionText"] = opinionText.trim().take(4000)
            if (decisionText.isNotBlank()) updates["decisionText"] = decisionText.trim().take(4000)
            db.collection("ethical_cases").document(caseId).update(updates).await()
            recordAudit(
                actor = actor,
                action = "PROCESSO_ETICO_$status",
                targetCollection = "ethical_cases",
                targetId = caseId,
                provinceId = provinceId,
                details = "Processo ético $caseId atualizado para $status"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "ethical_cases/$caseId")
            Result.failure(e)
        }
    }

    // 14. Notificações & Configurações Gerais
    suspend fun markNotificationRead(notifId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("notifications").document(notifId).update(
                mapOf("readStatus" to true, "updatedAt" to serverTime())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "notifications/$notifId")
            Result.failure(e)
        }
    }

    suspend fun saveInstitutionalSettings(
        actor: UserMember,
        motto: String,
        statutesVersion: String,
        monthlyQuotaKz: Double,
        whatsappBusinessNumber: String,
        whatsappApiEnabled: Boolean,
        officialAppUrl: String
    ): Result<Unit> {
        return try {
            requireUserId()
            db.collection("settings").document("institutional_config").set(
                nonEmptyMap(
                    "motto" to motto.trim().take(200),
                    "statutesVersion" to statutesVersion.trim().take(40),
                    "monthlyQuotaKz" to monthlyQuotaKz,
                    "whatsappBusinessNumber" to whatsappBusinessNumber.trim().take(40),
                    "whatsappApiEnabled" to whatsappApiEnabled,
                    "officialAppUrl" to officialAppUrl.trim().take(300),
                    "updatedAt" to serverTime()
                )
            ).await()
            recordAudit(
                actor = actor,
                action = "CONFIGURACOES_ATUALIZADAS",
                targetCollection = "settings",
                targetId = "institutional_config",
                provinceId = actor.provinceId,
                details = "Configurações institucionais atualizadas."
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "settings/institutional_config")
            Result.failure(e)
        }
    }
}
