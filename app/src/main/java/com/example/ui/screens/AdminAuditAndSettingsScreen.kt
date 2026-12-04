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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.model.AjjRole
import com.example.model.AuditLog
import com.example.model.InstitutionalSetting
import com.example.model.UserMember
import com.example.ui.components.AjjEmptyState
import com.example.ui.components.AjjSectionTitle
import com.example.ui.components.AjjStatusChip
import com.example.ui.theme.AjjGold
import com.example.ui.theme.AjjNavy
import com.example.ui.theme.AjjWhite

@Composable
fun AdminAuditAndSettingsScreen(
    currentUser: UserMember,
    auditLogs: List<AuditLog>,
    settings: InstitutionalSetting,
    onSaveSettings: (
        motto: String,
        statutesVersion: String,
        monthlyQuotaKz: Double,
        whatsappBusinessNumber: String,
        whatsappApiEnabled: Boolean,
        officialAppUrl: String
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val isPresidente = currentUser.ajjRole == AjjRole.PRESIDENTE

    Column(modifier = modifier.fillMaxSize()) {
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = AjjWhite,
            contentColor = AjjNavy
        ) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Auditoria (${auditLogs.size})") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Configurações Gerais") })
        }

        if (selectedTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    AjjSectionTitle(
                        title = "Registo Imutável de Auditoria",
                        subtitle = "Todas as operações administrativas críticas com identificação do autor, cargo e província"
                    )
                }
                if (auditLogs.isEmpty()) {
                    item {
                        AjjEmptyState(
                            icon = Icons.Default.Security,
                            title = "Sem registos de auditoria visíveis",
                            description = "Ações de nomeação, aprovação, suspensão, finanças e ética ficam registadas aqui."
                        )
                    }
                } else {
                    items(auditLogs, key = { it.id }) { log ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(log.action, style = MaterialTheme.typography.labelSmall, color = AjjGold)
                                    AjjStatusChip(log.targetCollection)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(log.details, style = MaterialTheme.typography.bodyMedium, color = AjjNavy)
                                Text("Autor: ${log.actorName} (${log.actorRole}) • Província: ${log.provinceId}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        } else {
            var motto by remember(settings) { mutableStateOf(settings.motto) }
            var statutes by remember(settings) { mutableStateOf(settings.statutesVersion) }
            var quotaStr by remember(settings) { mutableStateOf(settings.monthlyQuotaKz.toString()) }
            var waNumber by remember(settings) { mutableStateOf(settings.whatsappBusinessNumber) }
            var waEnabled by remember(settings) { mutableStateOf(settings.whatsappApiEnabled) }
            var appUrl by remember(settings) { mutableStateOf(settings.officialAppUrl) }

            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    AjjSectionTitle(
                        title = "Configurações Gerais & Base de Dados",
                        subtitle = if (isPresidente) "Parâmetros institucionais do SGAJJ" else "Apenas o Presidente pode alterar parâmetros globais"
                    )
                }
                item { OutlinedTextField(value = motto, onValueChange = { motto = it }, enabled = isPresidente, label = { Text("Lema Oficial da AJJ") }, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(value = statutes, onValueChange = { statutes = it }, enabled = isPresidente, label = { Text("Versão dos Estatutos") }, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(value = quotaStr, onValueChange = { quotaStr = it }, enabled = isPresidente, label = { Text("Quota Mensal Padrão (AOA)") }, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(value = waNumber, onValueChange = { waNumber = it }, enabled = isPresidente, label = { Text("WhatsApp Business Oficial") }, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(value = appUrl, onValueChange = { appUrl = it }, enabled = isPresidente, label = { Text("URL Oficial da Aplicação") }, modifier = Modifier.fillMaxWidth()) }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Integração WhatsApp Business Cloud API Ativa", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = waEnabled, onCheckedChange = { if (isPresidente) waEnabled = it }, enabled = isPresidente)
                    }
                }
                if (isPresidente) {
                    item {
                        Button(
                            onClick = {
                                val q = quotaStr.toDoubleOrNull() ?: 5000.0
                                onSaveSettings(motto, statutes, q, waNumber, waEnabled, appUrl)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AjjNavy),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) { Text("Guardar Configurações") }
                    }
                }
            }
        }
    }
}
