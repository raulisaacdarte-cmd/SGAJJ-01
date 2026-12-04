package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.WhatsAppService
import com.example.model.Meeting
import com.example.model.UserMember
import com.example.ui.components.AjjEmptyState
import com.example.ui.components.AjjSectionTitle
import com.example.ui.components.AjjStatusChip
import com.example.ui.components.ProvinceDropdownField
import com.example.ui.theme.AjjGold
import com.example.ui.theme.AjjNavy
import com.example.ui.theme.AjjSuccess

@Composable
fun MeetingsScreen(
    currentUser: UserMember,
    meetings: List<Meeting>,
    onCreateMeeting: (scope: String, provinceId: String, title: String, agenda: String, dateTime: String, location: String) -> Unit,
    onConfirmAttendance: (String) -> Unit,
    onSaveMinutes: (String, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showCreateDialog by remember { mutableStateOf(false) }
    var minutesTarget by remember { mutableStateOf<Meeting?>(null) }
    var minutesInput by remember { mutableStateOf("") }

    val canOrganize = currentUser.ajjRole.isNationalLeader || currentUser.ajjRole.isProvincialLeader

    Scaffold(
        modifier = modifier,
        floatingActionButton = {
            if (canOrganize) {
                FloatingActionButton(
                    onClick = { showCreateDialog = true },
                    containerColor = AjjNavy,
                    contentColor = AjjGold,
                    modifier = Modifier.testTag("create_meeting_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Convocar Reunião")
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(6.dp))
                AjjSectionTitle(
                    title = "Gestão de Reuniões & Convocatórias",
                    subtitle = "Convocatórias nacionais e provinciais, confirmação de presença e registo de atas"
                )
            }
            if (meetings.isEmpty()) {
                item {
                    AjjEmptyState(
                        icon = Icons.Default.Event,
                        title = "Nenhuma reunião convocada",
                        description = "As reuniões e convocatórias oficiais aparecerão aqui."
                    )
                }
            } else {
                items(meetings, key = { it.id }) { m ->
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
                                Text("${m.scope} • ${m.dateTimeText}", style = MaterialTheme.typography.labelSmall, color = AjjGold)
                                AjjStatusChip(m.status)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(m.title, style = MaterialTheme.typography.titleMedium, color = AjjNavy)
                            Text("Local / Ligação: ${m.locationOrLink}", style = MaterialTheme.typography.bodySmall)
                            Text("Entidade Responsável: ${m.organizerName}", style = MaterialTheme.typography.bodySmall)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Ordem de Trabalhos: ${m.agenda}", style = MaterialTheme.typography.bodyMedium)
                            if (m.minutesText.isNotBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Ata Arquivada: ${m.minutesText}", style = MaterialTheme.typography.bodySmall, color = AjjNavy)
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onConfirmAttendance(m.id) },
                                    colors = ButtonDefaults.buttonColors(containerColor = AjjSuccess),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Confirmar (${m.confirmedCount})")
                                }
                                OutlinedButton(
                                    onClick = {
                                        WhatsAppService.launchOfficialWhatsAppIntent(
                                            context = context,
                                            phoneWithCountryCode = "",
                                            message = "*CONVOCATÓRIA AJJ*\nAssunto: ${m.title}\nData/Hora: ${m.dateTimeText}\nLocal: ${m.locationOrLink}\nEntidade: ${m.organizerName}\nOrdem de Trabalhos: ${m.agenda}"
                                        )
                                    }
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = "Partilhar no WhatsApp")
                                }
                            }
                            if (canOrganize) {
                                Spacer(modifier = Modifier.height(6.dp))
                                OutlinedButton(
                                    onClick = {
                                        minutesTarget = m
                                        minutesInput = m.minutesText
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.Description, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Registar / Atualizar Ata")
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(80.dp)) }
        }
    }

    if (showCreateDialog) {
        var scope by remember { mutableStateOf(if (currentUser.ajjRole.isNationalLeader) "NACIONAL" else "PROVINCIAL") }
        var provinceId by remember { mutableStateOf(currentUser.provinceId) }
        var title by remember { mutableStateOf("") }
        var agenda by remember { mutableStateOf("") }
        var dateTime by remember { mutableStateOf("2026-12-15 10:00") }
        var location by remember { mutableStateOf("Sede Nacional AJJ — Luanda") }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Convocar Reunião") },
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
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Assunto / Título") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = dateTime, onValueChange = { dateTime = it }, label = { Text("Data e Hora") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Local ou Plataforma Virtual") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = agenda, onValueChange = { agenda = it }, label = { Text("Ordem de Trabalhos") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank() && agenda.isNotBlank()) {
                            onCreateMeeting(scope, provinceId, title, agenda, dateTime, location)
                            showCreateDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AjjNavy)
                ) { Text("Convocar") }
            },
            dismissButton = { TextButton(onClick = { showCreateDialog = false }) { Text("Cancelar") } }
        )
    }

    minutesTarget?.let { meeting ->
        AlertDialog(
            onDismissRequest = { minutesTarget = null },
            title = { Text("Ata — ${meeting.title}") },
            text = {
                OutlinedTextField(
                    value = minutesInput,
                    onValueChange = { minutesInput = it },
                    label = { Text("Texto oficial da Ata da Reunião") },
                    minLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (minutesInput.isNotBlank()) {
                            onSaveMinutes(meeting.id, meeting.provinceId, minutesInput)
                            minutesTarget = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AjjNavy)
                ) { Text("Arquivar Ata") }
            },
            dismissButton = { TextButton(onClick = { minutesTarget = null }) { Text("Fechar") } }
        )
    }
}
