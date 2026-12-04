package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.SgajjReadRepository
import com.example.data.SgajjWriteRepository
import com.example.model.AjjRole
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
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@OptIn(ExperimentalCoroutinesApi::class)
class SgajjViewModel(
    private val readRepo: SgajjReadRepository,
    private val writeRepo: SgajjWriteRepository,
    val currentUserId: String
) : ViewModel() {

    private val _bootstrapError = MutableStateFlow<String?>(null)
    val bootstrapError: StateFlow<String?> = _bootstrapError.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _isActionLoading = MutableStateFlow(false)
    val isActionLoading: StateFlow<Boolean> = _isActionLoading.asStateFlow()

    private val _cardValidationResult = MutableStateFlow<Result<MemberCard?>?>(null)
    val cardValidationResult: StateFlow<Result<MemberCard?>?> = _cardValidationResult.asStateFlow()

    init {
        val user = Firebase.auth.currentUser
        if (user != null && user.uid == currentUserId) {
            viewModelScope.launch {
                val res = readRepo.ensureBootstrapAndUserProfile(user)
                if (res.isFailure) {
                    _bootstrapError.value = res.exceptionOrNull()?.localizedMessage
                        ?: "Erro ao inicializar perfil institucional."
                }
            }
        }
    }

    private fun <T> Flow<T>.asUiStateFlow(label: String, initial: UiState<T> = UiState.Loading): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Erro ao observar $label", root)
                emit(UiState.Error(root.localizedMessage ?: "Erro ao carregar $label."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = initial
            )

    val currentUserState: StateFlow<UiState<UserMember?>> =
        readRepo.observeCurrentUser(currentUserId)
            .asUiStateFlow("perfil")

    private val activeMemberFlow: Flow<UserMember?> =
        readRepo.observeCurrentUser(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(null)
            }

    val provincesState: StateFlow<UiState<List<Province>>> =
        readRepo.observeProvinces().asUiStateFlow("províncias")

    val membersState: StateFlow<UiState<List<UserMember>>> =
        activeMemberFlow.flatMapLatest { member ->
            if (member == null) flowOf(emptyList())
            else readRepo.observeUsers(member.ajjRole, member.provinceId, currentUserId)
        }.asUiStateFlow("associados")

    val applicationsState: StateFlow<UiState<List<Application>>> =
        activeMemberFlow.flatMapLatest { member ->
            if (member == null) flowOf(emptyList())
            else readRepo.observeApplications(member.ajjRole, member.provinceId, currentUserId)
        }.asUiStateFlow("candidaturas")

    val appointmentsState: StateFlow<UiState<List<Appointment>>> =
        activeMemberFlow.flatMapLatest { member ->
            if (member == null) flowOf(emptyList())
            else readRepo.observeAppointments(member.ajjRole, member.provinceId, currentUserId)
        }.asUiStateFlow("nomeações")

    val memberCardsState: StateFlow<UiState<List<MemberCard>>> =
        activeMemberFlow.flatMapLatest { member ->
            if (member == null) flowOf(emptyList())
            else readRepo.observeMemberCards(member.ajjRole, member.provinceId, currentUserId)
        }.asUiStateFlow("cartões")

    val documentsState: StateFlow<UiState<List<InstitutionalDocument>>> =
        activeMemberFlow.flatMapLatest { member ->
            if (member == null) flowOf(emptyList())
            else readRepo.observeDocuments(member.ajjRole, member.provinceId, currentUserId)
        }.asUiStateFlow("documentos")

    val articlesState: StateFlow<UiState<List<Article>>> =
        activeMemberFlow.flatMapLatest { member ->
            if (member == null) flowOf(emptyList())
            else readRepo.observeArticles(member.ajjRole)
        }.asUiStateFlow("A Voz Jurídica")

    val chatGroupsState: StateFlow<UiState<List<ChatGroup>>> =
        activeMemberFlow.flatMapLatest { member ->
            if (member == null) flowOf(emptyList())
            else readRepo.observeChatGroups(member.ajjRole, member.provinceId, currentUserId)
        }.asUiStateFlow("grupos de chat")

    val communicationsState: StateFlow<UiState<List<Communication>>> =
        activeMemberFlow.flatMapLatest { member ->
            if (member == null) flowOf(emptyList())
            else readRepo.observeCommunications(member.ajjRole, member.provinceId)
        }.asUiStateFlow("comunicados")

    val meetingsState: StateFlow<UiState<List<Meeting>>> =
        activeMemberFlow.flatMapLatest { member ->
            if (member == null) flowOf(emptyList())
            else readRepo.observeMeetings(member.ajjRole, member.provinceId)
        }.asUiStateFlow("reuniões")

    val financialRecordsState: StateFlow<UiState<List<FinancialRecord>>> =
        activeMemberFlow.flatMapLatest { member ->
            if (member == null) flowOf(emptyList())
            else readRepo.observeFinancialRecords(member.ajjRole, member.provinceId)
        }.asUiStateFlow("finanças")

    val ethicalCasesState: StateFlow<UiState<List<EthicalCase>>> =
        activeMemberFlow.flatMapLatest { member ->
            if (member == null) flowOf(emptyList())
            else readRepo.observeEthicalCases(member.ajjRole, member.provinceId)
        }.asUiStateFlow("fiscalização ética")

    val notificationsState: StateFlow<UiState<List<NotificationItem>>> =
        readRepo.observeNotifications(currentUserId).asUiStateFlow("notificações")

    val auditLogsState: StateFlow<UiState<List<AuditLog>>> =
        activeMemberFlow.flatMapLatest { member ->
            if (member == null) flowOf(emptyList())
            else readRepo.observeAuditLogs(member.ajjRole)
        }.asUiStateFlow("auditoria")

    val settingsState: StateFlow<UiState<InstitutionalSetting>> =
        readRepo.observeSettings().asUiStateFlow("configurações")

    fun observeArticleComments(articleId: String): Flow<List<ArticleComment>> =
        readRepo.observeArticleComments(articleId).catch { emit(emptyList()) }

    fun observeChatMessages(groupId: String): Flow<List<ChatMessage>> =
        readRepo.observeChatMessages(groupId).catch { emit(emptyList()) }

    fun observeMeetingAttendance(meetingId: String, member: UserMember): Flow<List<MeetingAttendance>> =
        readRepo.observeMeetingAttendance(meetingId, member.ajjRole, member.provinceId, currentUserId)
            .catch { emit(emptyList()) }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun clearCardValidation() {
        _cardValidationResult.value = null
    }

    private fun launchAction(successMsg: (Any?) -> String, block: suspend () -> Result<Any?>) {
        viewModelScope.launch {
            _isActionLoading.value = true
            val res = block()
            _isActionLoading.value = false
            _feedbackMessage.value = if (res.isSuccess) {
                successMsg(res.getOrNull())
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Operação não autorizada ou falha de rede."
            }
        }
    }

    fun updateOwnProfile(
        fullName: String,
        phone: String,
        whatsapp: String,
        municipality: String,
        address: String,
        academicDegree: String,
        legalArea: String,
        institution: String,
        photoUrl: String
    ) = launchAction({ "Perfil atualizado com sucesso." }) {
        writeRepo.updateOwnProfile(
            currentUserId, fullName, phone, whatsapp, municipality, address,
            academicDegree, legalArea, institution, photoUrl
        )
    }

    fun submitApplication(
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
    ) = launchAction({ num -> "Candidatura $num submetida com sucesso!" }) {
        writeRepo.submitApplication(
            fullName, birthDate, gender, biNumber, email, phone, whatsapp,
            provinceId, municipality, address, academicDegree, legalArea,
            institution, photoUrl, documentsSummary, acceptedStatutes
        )
    }

    fun reviewApplication(actor: UserMember, app: Application, status: String, notes: String) =
        launchAction({ "Candidatura ${app.applicationNumber} atualizada para $status." }) {
            writeRepo.reviewApplication(actor, app, status, notes)
        }

    fun registerAppointment(
        actor: UserMember,
        category: String,
        targetRole: AjjRole,
        provinceId: String,
        nominee: UserMember,
        startDate: String
    ) = launchAction({ dec -> "Nomeação formalizada! Despacho $dec e Termo de Posse arquivados." }) {
        writeRepo.registerAppointment(actor, category, targetRole, provinceId, nominee, startDate)
    }

    fun updateMemberStatus(actor: UserMember, target: UserMember, newStatus: String) =
        launchAction({ "Estado de ${target.fullName} atualizado para $newStatus." }) {
            writeRepo.updateMemberStatus(actor, target, newStatus)
        }

    fun deleteMemberAccount(actor: UserMember, target: UserMember) =
        launchAction({ "Conta de ${target.fullName} removida com registo de auditoria." }) {
            writeRepo.deleteMemberAccount(actor, target)
        }

    fun updateMemberCardStatus(actor: UserMember, cardId: String, provinceId: String, newStatus: String, newExpires: String? = null) =
        launchAction({ "Cartão atualizado para $newStatus." }) {
            writeRepo.updateMemberCardStatus(actor, cardId, provinceId, newStatus, newExpires)
        }

    fun validateCardByCode(code: String) {
        viewModelScope.launch {
            _isActionLoading.value = true
            _cardValidationResult.value = readRepo.validateCardByCode(code)
            _isActionLoading.value = false
        }
    }

    fun createDocument(
        actor: UserMember,
        docType: String,
        scope: String,
        provinceId: String,
        title: String,
        body: String,
        attachmentName: String = "",
        attachmentMimeType: String = ""
    ) = launchAction({ num -> "Documento $num emitido e arquivado." }) {
        writeRepo.createDocument(actor, docType, scope, provinceId, title, body, attachmentName, attachmentMimeType)
    }

    fun publishArticle(
        actor: UserMember,
        category: String,
        scope: String,
        provinceId: String,
        title: String,
        summary: String,
        body: String,
        mediaLabel: String
    ) = launchAction({ "Publicação divulgada em A Voz Jurídica." }) {
        writeRepo.publishArticle(actor, category, scope, provinceId, title, summary, body, mediaLabel)
    }

    fun likeArticle(articleId: String) {
        viewModelScope.launch { writeRepo.likeArticle(articleId) }
    }

    fun addArticleComment(actor: UserMember, articleId: String, text: String) =
        launchAction({ "Comentário publicado." }) {
            writeRepo.addArticleComment(actor, articleId, text)
        }

    fun moderateComment(articleId: String, commentId: String, newStatus: String) =
        launchAction({ "Estado do comentário atualizado." }) {
            writeRepo.reportOrModerateComment(articleId, commentId, newStatus)
        }

    fun createChatGroup(name: String, scope: String, provinceId: String, description: String) =
        launchAction({ "Grupo de chat criado." }) {
            writeRepo.createChatGroup(name, scope, provinceId, description)
        }

    fun sendChatMessage(actor: UserMember, groupId: String, text: String, attachmentName: String = "") {
        viewModelScope.launch {
            val res = writeRepo.sendChatMessage(actor, groupId, text, attachmentName)
            if (res.isFailure) {
                _feedbackMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Erro ao enviar mensagem."
            }
        }
    }

    fun reportChatMessage(groupId: String, messageId: String) =
        launchAction({ "Mensagem denunciada para moderação." }) {
            writeRepo.reportChatMessage(groupId, messageId)
        }

    fun sendCommunication(
        actor: UserMember,
        scope: String,
        provinceId: String,
        type: String,
        title: String,
        body: String,
        whatsappChannel: String,
        whatsappStatus: String
    ) = launchAction({ "Comunicado oficial registado." }) {
        writeRepo.sendCommunication(actor, scope, provinceId, type, title, body, whatsappChannel, whatsappStatus)
    }

    fun markCommunicationRead(commId: String) {
        viewModelScope.launch { writeRepo.markCommunicationRead(commId) }
    }

    fun createMeeting(
        actor: UserMember,
        scope: String,
        provinceId: String,
        title: String,
        agenda: String,
        dateTimeText: String,
        locationOrLink: String
    ) = launchAction({ "Reunião convocada e publicada." }) {
        writeRepo.createMeeting(actor, scope, provinceId, title, agenda, dateTimeText, locationOrLink)
    }

    fun confirmMeetingAttendance(actor: UserMember, meetingId: String) =
        launchAction({ "Presença confirmada!" }) {
            writeRepo.confirmMeetingAttendance(actor, meetingId)
        }

    fun saveMeetingMinutes(actor: UserMember, meetingId: String, provinceId: String, minutesText: String) =
        launchAction({ "Ata da reunião arquivada." }) {
            writeRepo.saveMeetingMinutes(actor, meetingId, provinceId, minutesText)
        }

    fun recordFinancialEntry(
        actor: UserMember,
        scope: String,
        provinceId: String,
        type: String,
        category: String,
        description: String,
        amountKz: Double,
        referenceDoc: String
    ) = launchAction({ "Movimento financeiro registado." }) {
        writeRepo.recordFinancialEntry(actor, scope, provinceId, type, category, description, amountKz, referenceDoc)
    }

    fun createEthicalCase(
        actor: UserMember,
        scope: String,
        provinceId: String,
        title: String,
        description: String,
        subjectName: String,
        confidentiality: String
    ) = launchAction({ num -> "Processo Ético $num instaurado." }) {
        writeRepo.createEthicalCase(actor, scope, provinceId, title, description, subjectName, confidentiality)
    }

    fun updateEthicalCase(
        actor: UserMember,
        caseId: String,
        provinceId: String,
        status: String,
        opinionText: String,
        decisionText: String
    ) = launchAction({ "Processo ético atualizado." }) {
        writeRepo.updateEthicalCase(actor, caseId, provinceId, status, opinionText, decisionText)
    }

    fun markNotificationRead(notifId: String) {
        viewModelScope.launch { writeRepo.markNotificationRead(notifId) }
    }

    fun saveSettings(
        actor: UserMember,
        motto: String,
        statutesVersion: String,
        monthlyQuotaKz: Double,
        whatsappBusinessNumber: String,
        whatsappApiEnabled: Boolean,
        officialAppUrl: String
    ) = launchAction({ "Configurações institucionais guardadas." }) {
        writeRepo.saveInstitutionalSettings(
            actor, motto, statutesVersion, monthlyQuotaKz,
            whatsappBusinessNumber, whatsappApiEnabled, officialAppUrl
        )
    }

    private companion object {
        const val TAG = "SgajjViewModel"
    }
}
