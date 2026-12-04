package com.example.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.SgajjReadRepository
import com.example.data.SgajjWriteRepository
import com.example.model.AjjRole
import com.example.model.InstitutionalSetting
import com.example.model.UserMember
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutUser
import com.example.ui.screens.AdminAuditAndSettingsScreen
import com.example.ui.screens.ApplicationsScreen
import com.example.ui.screens.AppointmentsScreen
import com.example.ui.screens.ChatAndCommsScreen
import com.example.ui.screens.DocumentsArchiveScreen
import com.example.ui.screens.FinanceAndEthicsScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.MeetingsScreen
import com.example.ui.screens.MemberCardScreen
import com.example.ui.screens.MembersAndProvincesScreen
import com.example.ui.screens.PublicAndVoiceScreen
import com.example.ui.theme.AjjError
import com.example.ui.theme.AjjGold
import com.example.ui.theme.AjjGoldContainer
import com.example.ui.theme.AjjGoldSoft
import com.example.ui.theme.AjjNavy
import com.example.ui.theme.AjjWhite
import com.example.viewmodel.SgajjViewModel
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

data class SgajjNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val visible: Boolean = true
)

@Composable
fun AppContent() {
    var firebaseUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val auth = Firebase.auth
        val listener = FirebaseAuth.AuthStateListener { state ->
            firebaseUser = state.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val activeUser = firebaseUser
    if (activeUser == null) {
        AuthScreen(
            onAuthSuccess = {
                firebaseUser = Firebase.auth.currentUser
            }
        )
    } else {
        key(activeUser.uid) {
            AuthenticatedSgajjShell(uid = activeUser.uid)
        }
    }
}

@Composable
private fun AuthenticatedSgajjShell(uid: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val vm: SgajjViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as android.app.Application
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                SgajjViewModel(
                    readRepo = SgajjReadRepository(db),
                    writeRepo = SgajjWriteRepository(db),
                    currentUserId = uid
                )
            }
        }
    )

    val userState by vm.currentUserState.collectAsStateWithLifecycle()
    val bootstrapError by vm.bootstrapError.collectAsStateWithLifecycle()

    when (val state = userState) {
        UiState.Loading -> {
            InstitutionalLoadingScreen(message = "A carregar portal SGAJJ...")
        }
        is UiState.Error -> {
            InstitutionalErrorScreen(
                title = "Falha de Ligação Institucional",
                message = bootstrapError ?: state.message,
                onSignOut = { signOutUser(credentialManager, scope) }
            )
        }
        is UiState.Success -> {
            val member = state.data
            if (member == null) {
                if (bootstrapError != null) {
                    InstitutionalErrorScreen(
                        title = "Não foi possível inicializar o perfil",
                        message = bootstrapError!!,
                        onSignOut = { signOutUser(credentialManager, scope) }
                    )
                } else {
                    InstitutionalLoadingScreen(message = "A preparar perfil associativo e 21 províncias...")
                }
            } else {
                SgajjMainWorkspace(
                    currentUser = member,
                    vm = vm,
                    onSignOut = { signOutUser(credentialManager, scope) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SgajjMainWorkspace(
    currentUser: UserMember,
    vm: SgajjViewModel,
    onSignOut: () -> Unit
) {
    var currentRoute by remember { mutableStateOf("dashboard") }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val feedbackMessage by vm.feedbackMessage.collectAsStateWithLifecycle()
    val isActionLoading by vm.isActionLoading.collectAsStateWithLifecycle()
    val cardValidationResult by vm.cardValidationResult.collectAsStateWithLifecycle()

    val provincesState by vm.provincesState.collectAsStateWithLifecycle()
    val membersState by vm.membersState.collectAsStateWithLifecycle()
    val applicationsState by vm.applicationsState.collectAsStateWithLifecycle()
    val appointmentsState by vm.appointmentsState.collectAsStateWithLifecycle()
    val memberCardsState by vm.memberCardsState.collectAsStateWithLifecycle()
    val documentsState by vm.documentsState.collectAsStateWithLifecycle()
    val articlesState by vm.articlesState.collectAsStateWithLifecycle()
    val chatGroupsState by vm.chatGroupsState.collectAsStateWithLifecycle()
    val communicationsState by vm.communicationsState.collectAsStateWithLifecycle()
    val meetingsState by vm.meetingsState.collectAsStateWithLifecycle()
    val financialRecordsState by vm.financialRecordsState.collectAsStateWithLifecycle()
    val ethicalCasesState by vm.ethicalCasesState.collectAsStateWithLifecycle()
    val notificationsState by vm.notificationsState.collectAsStateWithLifecycle()
    val auditLogsState by vm.auditLogsState.collectAsStateWithLifecycle()
    val settingsState by vm.settingsState.collectAsStateWithLifecycle()

    val provinces = (provincesState as? UiState.Success)?.data.orEmpty()
    val members = (membersState as? UiState.Success)?.data.orEmpty()
    val applications = (applicationsState as? UiState.Success)?.data.orEmpty()
    val appointments = (appointmentsState as? UiState.Success)?.data.orEmpty()
    val memberCards = (memberCardsState as? UiState.Success)?.data.orEmpty()
    val documents = (documentsState as? UiState.Success)?.data.orEmpty()
    val articles = (articlesState as? UiState.Success)?.data.orEmpty()
    val chatGroups = (chatGroupsState as? UiState.Success)?.data.orEmpty()
    val communications = (communicationsState as? UiState.Success)?.data.orEmpty()
    val meetings = (meetingsState as? UiState.Success)?.data.orEmpty()
    val financialRecords = (financialRecordsState as? UiState.Success)?.data.orEmpty()
    val ethicalCases = (ethicalCasesState as? UiState.Success)?.data.orEmpty()
    val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()
    val auditLogs = (auditLogsState as? UiState.Success)?.data.orEmpty()
    val settings = (settingsState as? UiState.Success)?.data ?: InstitutionalSetting()

    val unreadNotificationsCount = notifications.count { !it.readStatus }

    LaunchedEffect(feedbackMessage) {
        val msg = feedbackMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            vm.clearFeedback()
        }
    }

    BackHandler(enabled = currentRoute != "dashboard") {
        currentRoute = "dashboard"
    }

    val role = currentUser.ajjRole
    val allNavItems = listOf(
        SgajjNavItem("dashboard", "Painel Geral", Icons.Default.Dashboard),
        SgajjNavItem("public_voice", "Voz Jurídica", Icons.Default.Newspaper),
        SgajjNavItem("applications", "Candidaturas", Icons.AutoMirrored.Filled.Assignment),
        SgajjNavItem("member_card", "Cartão Digital", Icons.Default.Badge),
        SgajjNavItem("members_provinces", "Associados & Províncias", Icons.Default.Groups),
        SgajjNavItem(
            "appointments",
            "Nomeações",
            Icons.Default.HowToReg,
            visible = role == AjjRole.PRESIDENTE || role == AjjRole.COORDENADOR_PROVINCIAL
        ),
        SgajjNavItem("documents", "Documentos & Arquivo", Icons.Default.Description),
        SgajjNavItem("chat_comms", "Chat & Comunicados", Icons.AutoMirrored.Filled.Chat),
        SgajjNavItem("meetings", "Reuniões", Icons.Default.Event),
        SgajjNavItem(
            "finance_ethics",
            "Finanças & Ética",
            Icons.Default.Payments,
            visible = role.isNationalLeader || role.isProvincialLeader
        ),
        SgajjNavItem(
            "admin_settings",
            "Auditoria & Definições",
            Icons.Default.AdminPanelSettings,
            visible = role.isNationalLeader
        )
    ).filter { it.visible }

    val primaryBottomItems = listOf(
        allNavItems.first { it.route == "dashboard" },
        allNavItems.first { it.route == "public_voice" },
        allNavItems.first { it.route == "applications" },
        allNavItems.first { it.route == "member_card" }
    )

    val activeTitle = allNavItems.firstOrNull { it.route == currentRoute }?.label ?: "SGAJJ"

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = AjjWhite,
                modifier = Modifier.width(300.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(AjjNavy)
                            .padding(20.dp)
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_ajj_logo),
                                    contentDescription = "Logotipo AJJ",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(CircleShape)
                                        .background(AjjWhite)
                                        .border(1.5.dp, AjjGold, CircleShape)
                                        .padding(3.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text("SGAJJ — AJJ", style = MaterialTheme.typography.titleMedium, color = AjjWhite)
                                    Text(
                                        currentUser.fullName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = AjjGoldSoft,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "${currentUser.roleTitle.ifBlank { role.title }} • ${currentUser.provinceName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = AjjWhite.copy(alpha = 0.85f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    allNavItems.forEach { item ->
                        NavigationDrawerItem(
                            label = { Text(item.label) },
                            selected = currentRoute == item.route,
                            onClick = {
                                currentRoute = item.route
                                scope.launch { drawerState.close() }
                            },
                            icon = { Icon(item.icon, contentDescription = null) },
                            colors = NavigationDrawerItemDefaults.colors(
                                selectedContainerColor = AjjGoldContainer,
                                selectedIconColor = AjjNavy,
                                selectedTextColor = AjjNavy,
                                unselectedIconColor = AjjNavy,
                                unselectedTextColor = AjjNavy
                            ),
                            modifier = Modifier
                                .padding(horizontal = 12.dp, vertical = 2.dp)
                                .testTag("drawer_nav_${item.route}")
                        )
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    NavigationDrawerItem(
                        label = { Text("Terminar Sessão", color = AjjError) },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            onSignOut()
                        },
                        icon = { Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = AjjError) },
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                            .testTag("drawer_sign_out")
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWideScreen = maxWidth >= 600.dp

            Scaffold(
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    Column {
                        TopAppBar(
                            title = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_ajj_logo),
                                        contentDescription = "Logotipo AJJ",
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(AjjWhite)
                                            .border(1.dp, AjjGold, CircleShape)
                                            .padding(2.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = activeTitle,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = AjjWhite,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "SGAJJ • ${currentUser.provinceName}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AjjGoldSoft
                                        )
                                    }
                                }
                            },
                            navigationIcon = {
                                IconButton(
                                    onClick = { scope.launch { drawerState.open() } },
                                    modifier = Modifier.testTag("open_drawer_button")
                                ) {
                                    Icon(Icons.Default.Menu, contentDescription = "Abrir menu de módulos", tint = AjjWhite)
                                }
                            },
                            actions = {
                                IconButton(
                                    onClick = { currentRoute = "dashboard" },
                                    modifier = Modifier.testTag("notifications_button")
                                ) {
                                    BadgedBox(
                                        badge = {
                                            if (unreadNotificationsCount > 0) {
                                                Badge(containerColor = AjjGold, contentColor = AjjNavy) {
                                                    Text(unreadNotificationsCount.toString())
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            Icons.Default.Notifications,
                                            contentDescription = "Notificações",
                                            tint = AjjWhite
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = onSignOut,
                                    modifier = Modifier.testTag("topbar_sign_out_button")
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ExitToApp,
                                        contentDescription = "Terminar Sessão",
                                        tint = AjjGoldSoft
                                    )
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = AjjNavy,
                                titleContentColor = AjjWhite
                            )
                        )
                        if (isActionLoading) {
                            LinearProgressIndicator(
                                color = AjjGold,
                                trackColor = AjjNavy,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (currentUser.status == "SUSPENSO" || currentUser.status == "INATIVO") {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Aviso Institucional: A sua conta encontra-se no estado ${currentUser.status}. Contacte a Coordenação Provincial ou a Direção Central.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                },
                bottomBar = {
                    if (!isWideScreen) {
                        NavigationBar(
                            containerColor = AjjWhite,
                            contentColor = AjjNavy
                        ) {
                            primaryBottomItems.forEach { item ->
                                NavigationBarItem(
                                    selected = currentRoute == item.route,
                                    onClick = { currentRoute = item.route },
                                    icon = { Icon(item.icon, contentDescription = item.label) },
                                    label = {
                                        Text(
                                            item.label,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = AjjNavy,
                                        selectedTextColor = AjjNavy,
                                        indicatorColor = AjjGoldContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag("bottom_nav_${item.route}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (isWideScreen) {
                        NavigationRail(
                            containerColor = AjjWhite,
                            contentColor = AjjNavy,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                                allNavItems.forEach { item ->
                                    NavigationRailItem(
                                        selected = currentRoute == item.route,
                                        onClick = { currentRoute = item.route },
                                        icon = { Icon(item.icon, contentDescription = item.label) },
                                        label = { Text(item.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = AjjNavy,
                                            selectedTextColor = AjjNavy,
                                            indicatorColor = AjjGoldContainer
                                        ),
                                        modifier = Modifier.testTag("rail_nav_${item.route}")
                                    )
                                }
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        when (currentRoute) {
                            "dashboard" -> HomeDashboardScreen(
                                currentUser = currentUser,
                                provinces = provinces,
                                members = members,
                                applications = applications,
                                appointments = appointments,
                                documents = documents,
                                articles = articles,
                                communications = communications,
                                meetings = meetings,
                                notifications = notifications,
                                onNavigate = { currentRoute = it },
                                onMarkNotificationRead = vm::markNotificationRead
                            )
                            "public_voice" -> PublicAndVoiceScreen(
                                currentUser = currentUser,
                                articles = articles,
                                settings = settings,
                                observeComments = vm::observeArticleComments,
                                onPublishArticle = { cat, sc, prov, title, sum, body, media ->
                                    vm.publishArticle(currentUser, cat, sc, prov, title, sum, body, media)
                                },
                                onLikeArticle = vm::likeArticle,
                                onAddComment = { artId, text -> vm.addArticleComment(currentUser, artId, text) },
                                onModerateComment = vm::moderateComment,
                                onNavigate = { currentRoute = it }
                            )
                            "applications" -> ApplicationsScreen(
                                currentUser = currentUser,
                                applications = applications,
                                onSubmitApplication = vm::submitApplication,
                                onReviewApplication = { app, status, notes ->
                                    vm.reviewApplication(currentUser, app, status, notes)
                                }
                            )
                            "member_card" -> MemberCardScreen(
                                currentUser = currentUser,
                                cards = memberCards,
                                validationResult = cardValidationResult,
                                onValidateCode = vm::validateCardByCode,
                                onUpdateCardStatus = { cardId, provId, status, exp ->
                                    vm.updateMemberCardStatus(currentUser, cardId, provId, status, exp)
                                }
                            )
                            "members_provinces" -> MembersAndProvincesScreen(
                                currentUser = currentUser,
                                members = members,
                                provinces = provinces,
                                onUpdateOwnProfile = vm::updateOwnProfile,
                                onUpdateMemberStatus = { target, status ->
                                    vm.updateMemberStatus(currentUser, target, status)
                                },
                                onDeleteMemberAccount = { target ->
                                    vm.deleteMemberAccount(currentUser, target)
                                }
                            )
                            "appointments" -> AppointmentsScreen(
                                currentUser = currentUser,
                                members = members,
                                appointments = appointments,
                                onRegisterAppointment = { cat, targetRole, provId, nominee, startDate ->
                                    vm.registerAppointment(currentUser, cat, targetRole, provId, nominee, startDate)
                                }
                            )
                            "documents" -> DocumentsArchiveScreen(
                                currentUser = currentUser,
                                documents = documents,
                                onCreateDocument = { docType, sc, provId, title, body, attName, attMime ->
                                    vm.createDocument(currentUser, docType, sc, provId, title, body, attName, attMime)
                                }
                            )
                            "chat_comms" -> ChatAndCommsScreen(
                                currentUser = currentUser,
                                chatGroups = chatGroups,
                                communications = communications,
                                members = members,
                                observeMessages = vm::observeChatMessages,
                                onCreateGroup = vm::createChatGroup,
                                onSendMessage = { groupId, text, att ->
                                    vm.sendChatMessage(currentUser, groupId, text, att)
                                },
                                onReportMessage = vm::reportChatMessage,
                                onSendCommunication = { sc, provId, type, title, body, waChan, waStatus ->
                                    vm.sendCommunication(currentUser, sc, provId, type, title, body, waChan, waStatus)
                                },
                                onMarkCommRead = vm::markCommunicationRead
                            )
                            "meetings" -> MeetingsScreen(
                                currentUser = currentUser,
                                meetings = meetings,
                                onCreateMeeting = { sc, provId, title, agenda, dt, loc ->
                                    vm.createMeeting(currentUser, sc, provId, title, agenda, dt, loc)
                                },
                                onConfirmAttendance = { meetingId ->
                                    vm.confirmMeetingAttendance(currentUser, meetingId)
                                },
                                onSaveMinutes = { meetingId, provId, minutes ->
                                    vm.saveMeetingMinutes(currentUser, meetingId, provId, minutes)
                                }
                            )
                            "finance_ethics" -> FinanceAndEthicsScreen(
                                currentUser = currentUser,
                                financialRecords = financialRecords,
                                ethicalCases = ethicalCases,
                                onRecordFinance = { sc, provId, type, cat, desc, amount, ref ->
                                    vm.recordFinancialEntry(currentUser, sc, provId, type, cat, desc, amount, ref)
                                },
                                onCreateEthicalCase = { sc, provId, title, desc, subj, conf ->
                                    vm.createEthicalCase(currentUser, sc, provId, title, desc, subj, conf)
                                },
                                onUpdateEthicalCase = { caseId, provId, status, op, dec ->
                                    vm.updateEthicalCase(currentUser, caseId, provId, status, op, dec)
                                }
                            )
                            "admin_settings" -> AdminAuditAndSettingsScreen(
                                currentUser = currentUser,
                                auditLogs = auditLogs,
                                settings = settings,
                                onSaveSettings = { motto, stat, quota, waNum, waEn, appUrl ->
                                    vm.saveSettings(currentUser, motto, stat, quota, waNum, waEn, appUrl)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InstitutionalLoadingScreen(message: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AjjWhite)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_ajj_logo),
            contentDescription = "Logotipo AJJ",
            modifier = Modifier
                .size(100.dp)
                .clip(CircleShape)
                .border(2.dp, AjjGold, CircleShape)
        )
        Spacer(modifier = Modifier.height(20.dp))
        CircularProgressIndicator(color = AjjNavy)
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.titleMedium,
            color = AjjNavy,
            textAlign = TextAlign.Center
        )
        Text(
            text = "«Juntos em prol do bem maior»",
            style = MaterialTheme.typography.bodySmall,
            color = AjjGold,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

@Composable
private fun InstitutionalErrorScreen(
    title: String,
    message: String,
    onSignOut: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AjjWhite)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_ajj_logo),
            contentDescription = "Logotipo AJJ",
            modifier = Modifier
                .size(84.dp)
                .clip(CircleShape)
                .border(2.dp, AjjGold, CircleShape)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.headlineSmall, color = AjjNavy, textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(20.dp))
        Button(
            onClick = onSignOut,
            colors = ButtonDefaults.buttonColors(containerColor = AjjNavy),
            modifier = Modifier.height(48.dp).testTag("error_sign_out_button")
        ) {
            Text("Terminar Sessão / Tentar Outra Conta", fontWeight = FontWeight.SemiBold)
        }
    }
}
