package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.WhatsAppService
import com.example.model.ChatGroup
import com.example.model.ChatMessage
import com.example.model.Communication
import com.example.model.UserMember
import com.example.ui.components.AjjEmptyState
import com.example.ui.components.AjjSectionTitle
import com.example.ui.components.AjjStatusChip
import com.example.ui.components.ProvinceDropdownField
import com.example.ui.theme.AjjGold
import com.example.ui.theme.AjjNavy
import com.example.ui.theme.AjjWhite
import kotlinx.coroutines.flow.Flow

@Composable
fun ChatAndCommsScreen(
    currentUser: UserMember,
    chatGroups: List<ChatGroup>,
    communications: List<Communication>,
    members: List<UserMember>,
    observeMessages: (String) -> Flow<List<ChatMessage>>,
    onCreateGroup: (name: String, scope: String, provinceId: String, description: String) -> Unit,
    onSendMessage: (groupId: String, text: String, attachmentName: String) -> Unit,
    onReportMessage: (groupId: String, messageId: String) -> Unit,
    onSendCommunication: (
        scope: String,
        provinceId: String,
        type: String,
        title: String,
        body: String,
        whatsappChannel: String,
        whatsappStatus: String
    ) -> Unit,
    onMarkCommRead: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var activeGroup by remember { mutableStateOf<ChatGroup?>(null) }
    var showCreateGroupDialog by remember { mutableStateOf(false) }
    var showCreateCommDialog by remember { mutableStateOf(false) }

    val canCreate = currentUser.ajjRole.isNationalLeader || currentUser.ajjRole.isProvincialLeader

    Scaffold(
        modifier = modifier,
        floatingActionButton = {
            if (canCreate && activeGroup == null) {
                FloatingActionButton(
                    onClick = {
                        if (selectedTab == 0) showCreateGroupDialog = true
                        else showCreateCommDialog = true
                    },
                    containerColor = AjjNavy,
                    contentColor = AjjGold,
                    modifier = Modifier.testTag("chat_comms_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Criar")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (activeGroup == null) {
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = AjjWhite,
                    contentColor = AjjNavy
                ) {
                    Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Chat dos Associados") })
                    Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Comunicados & WhatsApp") })
                }
            }

            if (selectedTab == 0) {
                if (activeGroup != null) {
                    ChatRoomView(
                        group = activeGroup!!,
                        observeMessages = observeMessages,
                        onBack = { activeGroup = null },
                        onSendMessage = { txt, attach -> onSendMessage(activeGroup!!.id, txt, attach) },
                        onReportMessage = { msgId -> onReportMessage(activeGroup!!.id, msgId) }
                    )
                } else {
                    ChatGroupsListView(
                        currentUser = currentUser,
                        groups = chatGroups,
                        onOpenGroup = { activeGroup = it }
                    )
                }
            } else {
                CommunicationsListView(
                    communications = communications,
                    members = members,
                    onMarkRead = onMarkCommRead
                )
            }
        }
    }

    if (showCreateGroupDialog) {
        CreateChatGroupDialog(
            currentUser = currentUser,
            onDismiss = { showCreateGroupDialog = false },
            onCreate = { name, scope, provId, desc ->
                onCreateGroup(name, scope, provId, desc)
                showCreateGroupDialog = false
            }
        )
    }

    if (showCreateCommDialog) {
        CreateCommunicationDialog(
            currentUser = currentUser,
            members = members,
            onDismiss = { showCreateCommDialog = false },
            onCreate = { scope, provId, type, title, body, waChan, waStatus ->
                onSendCommunication(scope, provId, type, title, body, waChan, waStatus)
                showCreateCommDialog = false
            }
        )
    }
}

@Composable
private fun ChatGroupsListView(
    currentUser: UserMember,
    groups: List<ChatGroup>,
    onOpenGroup: (ChatGroup) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            AjjSectionTitle(
                title = "Chat dos Associados",
                subtitle = if (currentUser.ajjRole.isApprovedMember) "Grupos nacionais, provinciais e administrativos" else "O chat fica disponível após aprovação da adesão"
            )
        }
        if (groups.isEmpty()) {
            item {
                AjjEmptyState(
                    icon = Icons.AutoMirrored.Filled.Chat,
                    title = "Nenhum grupo de conversa disponível",
                    description = "Os grupos autorizados para o seu perfil e província aparecerão aqui."
                )
            }
        } else {
            items(groups, key = { it.id }) { group ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenGroup(group) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(group.name, style = MaterialTheme.typography.titleMedium, color = AjjNavy)
                            Text(group.description.ifBlank { "Grupo institucional AJJ" }, style = MaterialTheme.typography.bodySmall)
                        }
                        AjjStatusChip(group.scope)
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatRoomView(
    group: ChatGroup,
    observeMessages: (String) -> Flow<List<ChatMessage>>,
    onBack: () -> Unit,
    onSendMessage: (String, String) -> Unit,
    onReportMessage: (String) -> Unit
) {
    val messages by observeMessages(group.id).collectAsStateWithLifecycle(initialValue = emptyList())
    var text by remember { mutableStateOf("") }
    var attachmentName by remember { mutableStateOf("") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) attachmentName = uri.lastPathSegment ?: "anexo"
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar aos grupos")
            }
            Column {
                Text(group.name, style = MaterialTheme.typography.titleMedium, color = AjjNavy)
                Text(group.scope, style = MaterialTheme.typography.labelSmall, color = AjjGold)
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${msg.senderName} (${msg.senderRole})", style = MaterialTheme.typography.labelMedium, color = AjjNavy, modifier = Modifier.weight(1f))
                            IconButton(onClick = { onReportMessage(msg.id) }) {
                                Icon(Icons.Default.Flag, contentDescription = "Denunciar mensagem", tint = AjjGold)
                            }
                        }
                        Text(
                            text = if (msg.moderationStatus == "OCULTO") "[Mensagem ocultada]" else msg.text,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (msg.attachmentName.isNotBlank()) {
                            Text("Anexo: ${msg.attachmentName}", style = MaterialTheme.typography.labelSmall, color = AjjGold)
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { picker.launch(arrayOf("application/pdf", "image/*")) }) {
                Icon(Icons.Default.AttachFile, contentDescription = "Anexar ficheiro", tint = AjjNavy)
            }
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text(if (attachmentName.isBlank()) "Escreva uma mensagem..." else "Anexo: $attachmentName") },
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(6.dp))
            IconButton(
                onClick = {
                    if (text.isNotBlank()) {
                        onSendMessage(text, attachmentName)
                        text = ""
                        attachmentName = ""
                    }
                }
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Enviar mensagem", tint = AjjNavy)
            }
        }
    }
}

@Composable
private fun CommunicationsListView(
    communications: List<Communication>,
    members: List<UserMember>,
    onMarkRead: (String) -> Unit
) {
    val context = LocalContext.current
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AjjSectionTitle(
                title = "Mensagens, Comunicados & WhatsApp",
                subtitle = "Envio institucional nacional/provincial e encaminhamento oficial para WhatsApp"
            )
        }
        if (communications.isEmpty()) {
            item {
                AjjEmptyState(
                    icon = Icons.Default.Campaign,
                    title = "Sem comunicados emitidos",
                    description = "Os comunicados oficiais e avisos urgentes aparecerão aqui."
                )
            }
        } else {
            items(communications, key = { it.id }) { comm ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AjjStatusChip(comm.type)
                            AjjStatusChip(comm.whatsappStatus)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(comm.title, style = MaterialTheme.typography.titleMedium, color = AjjNavy)
                        Text("Âmbito: ${comm.scope} • Emissor: ${comm.senderName}", style = MaterialTheme.typography.bodySmall)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(comm.body, style = MaterialTheme.typography.bodyMedium)
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onMarkRead(comm.id) }) {
                                Icon(Icons.Default.MarkEmailRead, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Confirmar Leitura (${comm.readCount})")
                            }
                            Button(
                                onClick = {
                                    val firstPhone = members.firstOrNull {
                                        (comm.scope == "NACIONAL" || it.provinceId == comm.provinceId) && it.whatsapp.isNotBlank()
                                    }?.whatsapp.orEmpty()
                                    WhatsAppService.launchOfficialWhatsAppIntent(
                                        context = context,
                                        phoneWithCountryCode = firstPhone,
                                        message = "*AJJ — ${comm.type}*\nAssunto: ${comm.title}\nEntidade: ${comm.senderName}\n\n${comm.body}\n\n«Juntos em prol do bem maior»"
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = AjjNavy)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("WhatsApp")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateChatGroupDialog(
    currentUser: UserMember,
    onDismiss: () -> Unit,
    onCreate: (String, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var scope by remember { mutableStateOf(if (currentUser.ajjRole.isNationalLeader) "NACIONAL" else "PROVINCIAL") }
    var provinceId by remember { mutableStateOf(currentUser.provinceId) }
    var description by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Novo Grupo — Chat dos Associados") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (currentUser.ajjRole.isNationalLeader) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = scope == "NACIONAL", onClick = { scope = "NACIONAL" }, label = { Text("Nacional") })
                        FilterChip(selected = scope == "PROVINCIAL", onClick = { scope = "PROVINCIAL" }, label = { Text("Provincial") })
                    }
                    if (scope == "PROVINCIAL") {
                        ProvinceDropdownField(selectedProvinceId = provinceId, onProvinceSelected = { provinceId = it.id })
                    }
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nome do grupo") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Descrição") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onCreate(name, scope, provinceId, description) },
                colors = ButtonDefaults.buttonColors(containerColor = AjjNavy)
            ) { Text("Criar Grupo") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
private fun CreateCommunicationDialog(
    currentUser: UserMember,
    members: List<UserMember>,
    onDismiss: () -> Unit,
    onCreate: (String, String, String, String, String, String, String) -> Unit
) {
    val context = LocalContext.current
    var scope by remember { mutableStateOf(if (currentUser.ajjRole.isNationalLeader) "NACIONAL" else "PROVINCIAL") }
    var provinceId by remember { mutableStateOf(currentUser.provinceId) }
    var type by remember { mutableStateOf("COMUNICADO") }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var openWhatsAppAfter by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Emitir Comunicado / Mensagem") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("COMUNICADO", "URGENTE", "CONVOCATORIA", "AVISO").forEach { t ->
                        FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.take(7)) })
                    }
                }
                if (currentUser.ajjRole.isNationalLeader) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = scope == "NACIONAL", onClick = { scope = "NACIONAL" }, label = { Text("Nacional") })
                        FilterChip(selected = scope == "PROVINCIAL", onClick = { scope = "PROVINCIAL" }, label = { Text("Provincial") })
                    }
                    if (scope == "PROVINCIAL") {
                        ProvinceDropdownField(selectedProvinceId = provinceId, onProvinceSelected = { provinceId = it.id })
                    }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Assunto") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Mensagem oficial") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.Checkbox(checked = openWhatsAppAfter, onCheckedChange = { openWhatsAppAfter = it })
                    Text("Encaminhar também para WhatsApp oficial", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank() && body.isNotBlank()) {
                        var waStatus = "NAO_ENVIADO"
                        if (openWhatsAppAfter) {
                            val firstPhone = members.firstOrNull {
                                (scope == "NACIONAL" || it.provinceId == provinceId) && it.whatsapp.isNotBlank()
                            }?.whatsapp.orEmpty()
                            val res = WhatsAppService.launchOfficialWhatsAppIntent(
                                context = context,
                                phoneWithCountryCode = firstPhone,
                                message = "*AJJ — $type*\nAssunto: $title\nEntidade: ${currentUser.fullName}\n\n$body"
                            )
                            waStatus = res.status
                        }
                        onCreate(scope, provinceId, type, title, body, "WhatsApp Oficial", waStatus)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = AjjNavy)
            ) { Text("Publicar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}
