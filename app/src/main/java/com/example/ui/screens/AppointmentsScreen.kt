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
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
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
import com.example.data.WhatsAppService
import com.example.model.AjjRole
import com.example.model.Appointment
import com.example.model.UserMember
import com.example.ui.components.AjjEmptyState
import com.example.ui.components.AjjSectionTitle
import com.example.ui.components.AjjStatusChip
import com.example.ui.components.ProvinceDropdownField
import com.example.ui.theme.AjjGold
import com.example.ui.theme.AjjGoldContainer
import com.example.ui.theme.AjjNavy
import com.example.ui.theme.AjjWhite

@Composable
fun AppointmentsScreen(
    currentUser: UserMember,
    members: List<UserMember>,
    appointments: List<Appointment>,
    onRegisterAppointment: (
        category: String,
        targetRole: AjjRole,
        provinceId: String,
        nominee: UserMember,
        startDate: String
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val isPresidente = currentUser.ajjRole == AjjRole.PRESIDENTE
    val isCoordinator = currentUser.ajjRole == AjjRole.COORDENADOR_PROVINCIAL

    val tabs = buildList {
        if (isPresidente) {
            add("Direção Central")
            add("Coordenadores Provinciais")
        }
        if (isCoordinator || isPresidente) {
            add("Equipa Provincial")
        }
        add("Histórico (${appointments.size})")
    }

    var selectedTab by remember { mutableIntStateOf(0) }

    Column(modifier = modifier.fillMaxSize()) {
        ScrollableTabRow(
            selectedTabIndex = selectedTab.coerceIn(0, tabs.lastIndex),
            containerColor = AjjWhite,
            contentColor = AjjNavy,
            edgePadding = 12.dp
        ) {
            tabs.forEachIndexed { idx, label ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(label) }
                )
            }
        }

        val currentLabel = tabs.getOrElse(selectedTab) { "Histórico" }
        when {
            currentLabel == "Direção Central" -> {
                AppointmentBuilderSection(
                    title = "Nomeações da Direção Central",
                    subtitle = "Módulo exclusivo do Presidente: nomeação dos órgãos nacionais e emissão automática de Despacho e Termo de Posse",
                    category = "DIRECAO_CENTRAL",
                    availableRoles = AjjRole.centralDirectors,
                    members = members.filter { it.userId != currentUser.userId },
                    fixedProvinceId = null,
                    onRegister = onRegisterAppointment
                )
            }
            currentLabel == "Coordenadores Provinciais" -> {
                AppointmentBuilderSection(
                    title = "Nomeação dos Coordenadores Provinciais",
                    subtitle = "Módulo independente: o Presidente seleciona a província e nomeia o respetivo Coordenador Provincial",
                    category = "COORDENADOR_PROVINCIAL",
                    availableRoles = listOf(AjjRole.COORDENADOR_PROVINCIAL),
                    members = members.filter { it.userId != currentUser.userId },
                    fixedProvinceId = null,
                    filterMembersBySelectedProvince = true,
                    onRegister = onRegisterAppointment
                )
            }
            currentLabel == "Equipa Provincial" -> {
                AppointmentBuilderSection(
                    title = "Equipa Administrativa Provincial",
                    subtitle = "Constituição da equipa provincial (Secretários Provinciais) — separado das nomeações presidenciais",
                    category = "EQUIPA_PROVINCIAL",
                    availableRoles = AjjRole.provincialTeamRoles,
                    members = members.filter { it.userId != currentUser.userId },
                    fixedProvinceId = if (isPresidente) null else currentUser.provinceId,
                    filterMembersBySelectedProvince = true,
                    onRegister = onRegisterAppointment
                )
            }
            else -> {
                AppointmentsHistorySection(appointments = appointments)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppointmentBuilderSection(
    title: String,
    subtitle: String,
    category: String,
    availableRoles: List<AjjRole>,
    members: List<UserMember>,
    fixedProvinceId: String?,
    filterMembersBySelectedProvince: Boolean = false,
    onRegister: (String, AjjRole, String, UserMember, String) -> Unit
) {
    val context = LocalContext.current
    var selectedRole by remember(category) { mutableStateOf(availableRoles.first()) }
    var roleExpanded by remember { mutableStateOf(false) }
    var provinceId by remember(category) { mutableStateOf(fixedProvinceId ?: "luanda") }
    var searchQuery by remember { mutableStateOf("") }
    var selectedMember by remember { mutableStateOf<UserMember?>(null) }
    var startDate by remember { mutableStateOf("2026-12-10") }

    val filteredMembers = members.filter { m ->
        val matchesProv = !filterMembersBySelectedProvince || m.provinceId == provinceId
        val matchesSearch = searchQuery.isBlank() ||
            m.fullName.contains(searchQuery, ignoreCase = true) ||
            m.email.contains(searchQuery, ignoreCase = true) ||
            m.memberNumber.contains(searchQuery, ignoreCase = true)
        matchesProv && matchesSearch
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AjjSectionTitle(title = title, subtitle = subtitle)
        }

        item {
            ExposedDropdownMenuBox(
                expanded = roleExpanded,
                onExpandedChange = { roleExpanded = !roleExpanded }
            ) {
                OutlinedTextField(
                    value = selectedRole.title,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Cargo a preencher") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = roleExpanded) },
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = roleExpanded,
                    onDismissRequest = { roleExpanded = false }
                ) {
                    availableRoles.forEach { role ->
                        DropdownMenuItem(
                            text = { Text(role.title) },
                            onClick = {
                                selectedRole = role
                                roleExpanded = false
                            }
                        )
                    }
                }
            }
        }

        item {
            ProvinceDropdownField(
                selectedProvinceId = provinceId,
                onProvinceSelected = {
                    provinceId = it.id
                    selectedMember = null
                },
                label = "Província de Exercício / Enquadramento",
                enabled = fixedProvinceId == null
            )
        }

        item {
            OutlinedTextField(
                value = startDate,
                onValueChange = { startDate = it },
                label = { Text("Data de início de funções (AAAA-MM-DD)") },
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                label = { Text("Pesquisar associado a nomear") },
                modifier = Modifier.fillMaxWidth()
            )
        }

        selectedMember?.let { nominee ->
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = AjjGoldContainer),
                    border = BorderStroke(1.dp, AjjGold)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Verified, contentDescription = null, tint = AjjNavy)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Associado Selecionado para Nomeação", style = MaterialTheme.typography.titleSmall, color = AjjNavy)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("${nominee.fullName} (${nominee.memberNumber.ifBlank { "Sem n.º" }})", style = MaterialTheme.typography.bodyMedium, color = AjjNavy)
                        Text("Cargo Atual: ${nominee.roleTitle} • Província: ${nominee.provinceName}", style = MaterialTheme.typography.bodySmall)
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    onRegister(category, selectedRole, provinceId, nominee, startDate)
                                    selectedMember = null
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = AjjNavy),
                                modifier = Modifier.testTag("confirm_appointment_button")
                            ) {
                                Text("Formalizar Nomeação + Despacho + Posse")
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedButton(onClick = {
                            WhatsAppService.launchEmailIntent(
                                context = context,
                                toEmail = nominee.email,
                                subject = "AJJ — Notificação de Nomeação (${selectedRole.title})",
                                body = "Prezado(a) ${nominee.fullName},\n\nComunica-se a sua nomeação para o cargo de ${selectedRole.title} na Associação de Jovens Juristas, com início de funções em $startDate.\n\nO respetivo Despacho e Termo de Posse encontram-se disponíveis no Arquivo Digital do SGAJJ.\n\n«Juntos em prol do bem maior»"
                            )
                        }) {
                            Icon(Icons.Default.Email, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Notificar Nomeado por E-mail")
                        }
                    }
                }
            }
        }

        if (filteredMembers.isEmpty()) {
            item {
                AjjEmptyState(
                    icon = Icons.Default.HowToReg,
                    title = "Nenhum associado elegível encontrado",
                    description = "Os candidatos aprovados nesta província aparecerão aqui para nomeação."
                )
            }
        } else {
            items(filteredMembers, key = { it.userId }) { member ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(member.fullName, style = MaterialTheme.typography.titleSmall, color = AjjNavy)
                            Text("${member.roleTitle} • ${member.provinceName}", style = MaterialTheme.typography.bodySmall)
                            Text(member.email, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        OutlinedButton(onClick = { selectedMember = member }) {
                            Text("Selecionar")
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

@Composable
private fun AppointmentsHistorySection(appointments: List<Appointment>) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            AjjSectionTitle(
                title = "Histórico de Nomeações e Decisões",
                subtitle = "Registo oficial com numeração de Despacho e Termo de Posse"
            )
        }
        if (appointments.isEmpty()) {
            item {
                AjjEmptyState(
                    icon = Icons.Default.HowToReg,
                    title = "Sem nomeações registadas",
                    description = "As nomeações formalizadas serão listadas com o respetivo despacho."
                )
            }
        } else {
            items(appointments, key = { it.id }) { appt ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(appt.decreeNumber, style = MaterialTheme.typography.labelSmall, color = AjjGold)
                            AjjStatusChip(appt.status)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(appt.nomineeName, style = MaterialTheme.typography.titleMedium, color = AjjNavy)
                        Text("${appt.roleTitle} • ${appt.provinceName}", style = MaterialTheme.typography.bodySmall)
                        Text("Termo de Posse: ${appt.termNumber} • Início: ${appt.startDate}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Nomeado por: ${appt.appointedByName}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
