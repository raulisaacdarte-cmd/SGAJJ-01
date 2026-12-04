package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AjjRole
import com.example.model.Application
import com.example.model.Appointment
import com.example.model.Article
import com.example.model.Communication
import com.example.model.InstitutionalDocument
import com.example.model.Meeting
import com.example.model.NotificationItem
import com.example.model.Province
import com.example.model.UserMember
import com.example.ui.components.AjjKpiCard
import com.example.ui.components.AjjSealHeader
import com.example.ui.components.AjjSectionTitle
import com.example.ui.components.AjjStatusChip
import com.example.ui.theme.AjjError
import com.example.ui.theme.AjjGold
import com.example.ui.theme.AjjGoldContainer
import com.example.ui.theme.AjjNavy
import com.example.ui.theme.AjjSuccess

data class QuickModuleShortcut(
    val route: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val visible: Boolean = true
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeDashboardScreen(
    currentUser: UserMember,
    provinces: List<Province>,
    members: List<UserMember>,
    applications: List<Application>,
    appointments: List<Appointment>,
    documents: List<InstitutionalDocument>,
    articles: List<Article>,
    communications: List<Communication>,
    meetings: List<Meeting>,
    notifications: List<NotificationItem>,
    onNavigate: (String) -> Unit,
    onMarkNotificationRead: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val role = currentUser.ajjRole
    val activeMembers = members.count { it.status == "ATIVO" }
    val pendingApps = applications.count { it.status == "PENDENTE" || it.status == "EM_ANALISE" }
    val approvedApps = applications.count { it.status == "APROVADA" }
    val rejectedApps = applications.count { it.status == "REJEITADA" }
    val constitutedProvinces = provinces.count { it.coordinatorUid.isNotBlank() }

    val shortcuts = listOf(
        QuickModuleShortcut("public_voice", "Portal Público & Voz Jurídica", "Notícias, artigos, opinião e eventos", Icons.Default.Newspaper),
        QuickModuleShortcut("applications", "Candidaturas & Adesão", "Submeter ou analisar adesões", Icons.AutoMirrored.Filled.Assignment),
        QuickModuleShortcut("member_card", "Cartão Digital & QR", "Visualizar, PDF, PNG e validar QR", Icons.Default.Badge),
        QuickModuleShortcut("members_provinces", "Associados & 21 Províncias", "Perfis, coordenações e equipa", Icons.Default.Groups),
        QuickModuleShortcut(
            "appointments",
            "Sistema de Nomeações",
            "Direção Central e Coordenações",
            Icons.Default.HowToReg,
            visible = role == AjjRole.PRESIDENTE || role == AjjRole.COORDENADOR_PROVINCIAL
        ),
        QuickModuleShortcut("documents", "Documentos & Arquivo", "Despachos, termos, atas e PDFs", Icons.Default.Description),
        QuickModuleShortcut("chat_comms", "Chat, Comunicados & WhatsApp", "Fóruns provinciais e avisos", Icons.AutoMirrored.Filled.Chat),
        QuickModuleShortcut("meetings", "Reuniões & Convocatórias", "Agenda, presença e atas", Icons.Default.Event),
        QuickModuleShortcut(
            "finance_ethics",
            "Finanças & Fiscalização Ética",
            "Tesouraria (AOA) e processos éticos",
            Icons.Default.Payments,
            visible = role.isNationalLeader || role.isProvincialLeader
        ),
        QuickModuleShortcut(
            "admin_settings",
            "Auditoria, Dados & Definições",
            "Logs de auditoria e configurações",
            Icons.Default.AdminPanelSettings,
            visible = role.isNationalLeader
        )
    ).filter { it.visible }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(6.dp))
            AjjSealHeader(
                title = "Bem-vindo(a), ${currentUser.fullName}",
                subtitle = "«Juntos em prol do bem maior»",
                badgeText = "${currentUser.roleTitle.ifBlank { role.title }} • ${currentUser.provinceName}"
            )
        }

        // Candidate Onboarding Banner if still pending
        if (role == AjjRole.CANDIDATO) {
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = AjjGoldContainer),
                    border = BorderStroke(1.dp, AjjGold)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Conta em Fase de Adesão",
                            style = MaterialTheme.typography.titleMedium,
                            color = AjjNavy
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Submeta a sua candidatura oficial com a sua província e documentos para receber o seu Número de Associado e Cartão Digital.",
                            style = MaterialTheme.typography.bodySmall,
                            color = AjjNavy
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        TextButton(
                            onClick = { onNavigate("applications") },
                            modifier = Modifier.testTag("candidate_go_apply")
                        ) {
                            Text("Abrir Formulário de Candidatura", color = AjjNavy, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Estatísticas Nacionais / Provinciais
        item {
            AjjSectionTitle(
                title = if (role.isNationalLeader) "Painel de Estatísticas Nacionais"
                else if (role.isProvincialLeader) "Estatísticas — Província de ${currentUser.provinceName}"
                else "Resumo Associativo",
                subtitle = "Indicadores em tempo real do SGAJJ"
            )
        }

        item {
            FlowRow(
                maxItemsInEachRow = 2,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                AjjKpiCard(
                    label = "Associados Visíveis",
                    value = members.size.toString(),
                    icon = Icons.Default.Groups,
                    accentColor = AjjNavy,
                    modifier = Modifier.weight(1f)
                )
                AjjKpiCard(
                    label = "Associados Ativos",
                    value = activeMembers.toString(),
                    icon = Icons.Default.VerifiedUser,
                    accentColor = AjjSuccess,
                    modifier = Modifier.weight(1f)
                )
                AjjKpiCard(
                    label = "Candidaturas Pendentes",
                    value = pendingApps.toString(),
                    icon = Icons.Default.PendingActions,
                    accentColor = AjjGold,
                    modifier = Modifier.weight(1f)
                )
                AjjKpiCard(
                    label = "Aprovadas / Rejeitadas",
                    value = "$approvedApps / $rejectedApps",
                    icon = Icons.AutoMirrored.Filled.Assignment,
                    accentColor = if (rejectedApps > 0) AjjError else AjjNavy,
                    modifier = Modifier.weight(1f)
                )
                AjjKpiCard(
                    label = "Províncias Constituídas",
                    value = "$constitutedProvinces / 21",
                    icon = Icons.Default.Map,
                    accentColor = AjjGold,
                    modifier = Modifier.weight(1f)
                )
                AjjKpiCard(
                    label = "Nomeações Realizadas",
                    value = appointments.size.toString(),
                    icon = Icons.Default.HowToReg,
                    accentColor = AjjNavy,
                    modifier = Modifier.weight(1f)
                )
                AjjKpiCard(
                    label = "Reuniões / Comunicados",
                    value = "${meetings.size} / ${communications.size}",
                    icon = Icons.Default.Campaign,
                    accentColor = AjjNavy,
                    modifier = Modifier.weight(1f)
                )
                AjjKpiCard(
                    label = "Documentos & Voz Jurídica",
                    value = "${documents.size} / ${articles.size}",
                    icon = Icons.Default.Description,
                    accentColor = AjjGold,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Módulos do Sistema (Acesso Direto)
        item {
            AjjSectionTitle(
                title = "Módulos do SGAJJ",
                subtitle = "Aceda a todas as áreas operacionais autorizadas para o seu cargo"
            )
        }

        items(shortcuts, key = { it.route }) { item ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigate(item.route) }
                    .testTag("shortcut_${item.route}"),
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = AjjNavy.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            item.icon,
                            contentDescription = null,
                            tint = AjjNavy,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = AjjNavy
                        )
                        Text(
                            text = item.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        Icons.Default.AccountBalance,
                        contentDescription = null,
                        tint = AjjGold,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Cobertura das 21 Províncias (Resumo)
        if (provinces.isNotEmpty()) {
            item {
                AjjSectionTitle(
                    title = "Cobertura Territorial (21 Províncias)",
                    subtitle = "Estrutura nacional da Associação de Jovens Juristas"
                )
            }
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        val progress = constitutedProvinces.toFloat() / 21f
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Coordenações com Coordenador Nomeado", style = MaterialTheme.typography.labelMedium, color = AjjNavy)
                            Text("$constitutedProvinces / 21", style = MaterialTheme.typography.labelSmall, color = AjjGold)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            color = AjjGold,
                            trackColor = AjjNavy.copy(alpha = 0.12f),
                            modifier = Modifier.fillMaxWidth().height(8.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        provinces.take(5).forEach { prov ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${prov.name} (${prov.code})", style = MaterialTheme.typography.bodySmall, color = AjjNavy)
                                Text(
                                    text = prov.coordinatorName.ifBlank { "Aguarda nomeação" },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (prov.coordinatorName.isNotBlank()) AjjSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        }
                        TextButton(onClick = { onNavigate("members_provinces") }) {
                            Text("Ver todas as 21 províncias", color = AjjNavy)
                        }
                    }
                }
            }
        }

        // Notificações Recentes
        item {
            AjjSectionTitle(
                title = "Notificações Institucionais",
                subtitle = "${notifications.count { !it.readStatus }} por ler"
            )
        }

        if (notifications.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Notifications, contentDescription = null, tint = AjjGold)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Sem notificações pendentes.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        } else {
            items(notifications.take(6), key = { it.id }) { notif ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { if (!notif.readStatus) onMarkNotificationRead(notif.id) },
                    colors = CardDefaults.cardColors(
                        containerColor = if (notif.readStatus) MaterialTheme.colorScheme.surface
                        else AjjGoldContainer.copy(alpha = 0.4f)
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(notif.title, style = MaterialTheme.typography.titleSmall, color = AjjNavy, modifier = Modifier.weight(1f))
                            AjjStatusChip(if (notif.readStatus) "LIDA" else notif.category)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(notif.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}
