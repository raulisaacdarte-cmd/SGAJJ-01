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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.AjjRole
import com.example.model.EthicalCase
import com.example.model.FinancialRecord
import com.example.model.UserMember
import com.example.ui.components.AjjEmptyState
import com.example.ui.components.AjjKpiCard
import com.example.ui.components.AjjSectionTitle
import com.example.ui.components.AjjStatusChip
import com.example.ui.components.ProvinceDropdownField
import com.example.ui.components.formatKz
import com.example.ui.theme.AjjError
import com.example.ui.theme.AjjGold
import com.example.ui.theme.AjjNavy
import com.example.ui.theme.AjjSuccess
import com.example.ui.theme.AjjWhite

@Composable
fun FinanceAndEthicsScreen(
    currentUser: UserMember,
    financialRecords: List<FinancialRecord>,
    ethicalCases: List<EthicalCase>,
    onRecordFinance: (scope: String, provinceId: String, type: String, category: String, description: String, amountKz: Double, referenceDoc: String) -> Unit,
    onCreateEthicalCase: (scope: String, provinceId: String, title: String, description: String, subjectName: String, confidentiality: String) -> Unit,
    onUpdateEthicalCase: (caseId: String, provinceId: String, status: String, opinionText: String, decisionText: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val canFinance = currentUser.ajjRole in listOf(
        AjjRole.PRESIDENTE, AjjRole.DIRETOR_FINANCAS, AjjRole.COORDENADOR_PROVINCIAL, AjjRole.SEC_PROV_FINANCAS
    )
    val canEthics = currentUser.ajjRole in listOf(
        AjjRole.PRESIDENTE, AjjRole.DIRETOR_ETICA, AjjRole.COORDENADOR_PROVINCIAL, AjjRole.SEC_PROV_ETICA
    )

    var selectedTab by remember { mutableIntStateOf(if (canFinance) 0 else 1) }
    var showFinanceDialog by remember { mutableStateOf(false) }
    var showEthicsDialog by remember { mutableStateOf(false) }
    var editingCase by remember { mutableStateOf<EthicalCase?>(null) }

    Scaffold(
        modifier = modifier,
        floatingActionButton = {
            if ((selectedTab == 0 && canFinance) || (selectedTab == 1 && canEthics)) {
                FloatingActionButton(
                    onClick = { if (selectedTab == 0) showFinanceDialog = true else showEthicsDialog = true },
                    containerColor = AjjNavy,
                    contentColor = AjjGold,
                    modifier = Modifier.testTag("finance_ethics_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Registar")
                }
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = AjjWhite,
                contentColor = AjjNavy
            ) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Gestão Financeira (AOA)") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Fiscalização Ética") })
            }

            if (selectedTab == 0) {
                val receitas = financialRecords.filter { it.type == "RECEITA" || it.type == "QUOTA" }.sumOf { it.amountKz }
                val despesas = financialRecords.filter { it.type == "DESPESA" }.sumOf { it.amountKz }
                val saldo = receitas - despesas

                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        AjjSectionTitle(
                            title = "Tesouraria e Gestão Financeira",
                            subtitle = if (canFinance) "Receitas, despesas, quotas associativas e balanço institucional" else "Acesso restrito aos responsáveis de Finanças e Tesouro"
                        )
                    }
                    if (!canFinance) {
                        item {
                            AjjEmptyState(
                                icon = Icons.Default.AccountBalanceWallet,
                                title = "Acesso Restrito à Tesouraria",
                                description = "Apenas o Presidente, Diretor Nacional de Finanças, Coordenadores Provinciais e Secretários Provinciais de Finanças têm acesso."
                            )
                        }
                    } else {
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                AjjKpiCard("Receitas / Quotas", formatKz(receitas), Icons.Default.TrendingUp, AjjSuccess, Modifier.weight(1f))
                                AjjKpiCard("Despesas", formatKz(despesas), Icons.Default.TrendingDown, AjjError, Modifier.weight(1f))
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            AjjKpiCard("Saldo Atual", formatKz(saldo), Icons.Default.AccountBalanceWallet, AjjGold, Modifier.fillMaxWidth())
                        }
                        if (financialRecords.isEmpty()) {
                            item {
                                AjjEmptyState(
                                    icon = Icons.Default.AccountBalanceWallet,
                                    title = "Sem movimentos financeiros",
                                    description = "Registe receitas, quotas ou despesas utilizando o botão +."
                                )
                            }
                        } else {
                            items(financialRecords, key = { it.id }) { rec ->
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
                                            Text(rec.category, style = MaterialTheme.typography.titleSmall, color = AjjNavy)
                                            AjjStatusChip(rec.type)
                                        }
                                        Text(formatKz(rec.amountKz), style = MaterialTheme.typography.titleMedium, color = AjjGold)
                                        Text(rec.description, style = MaterialTheme.typography.bodySmall)
                                        Text("Âmbito: ${rec.scope} • Registado por: ${rec.recordedByName}", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        AjjSectionTitle(
                            title = "Fiscalização Ética e Administrativa",
                            subtitle = if (canEthics) "Ocorrências, processos internos, pareceres e decisões confidenciais" else "Acesso restrito aos órgãos de Fiscalização Ética"
                        )
                    }
                    if (!canEthics) {
                        item {
                            AjjEmptyState(
                                icon = Icons.Default.Gavel,
                                title = "Acesso Restrito à Fiscalização Ética",
                                description = "Os processos éticos são confidenciais e acessíveis apenas aos responsáveis de Ética e Coordenação competente."
                            )
                        }
                    } else if (ethicalCases.isEmpty()) {
                        item {
                            AjjEmptyState(
                                icon = Icons.Default.Gavel,
                                title = "Sem processos éticos registados",
                                description = "Registe ocorrências ou abra um processo interno utilizando o botão +."
                            )
                        }
                    } else {
                        items(ethicalCases, key = { it.id }) { c ->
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
                                        Text(c.caseNumber, style = MaterialTheme.typography.labelSmall, color = AjjGold)
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            AjjStatusChip(c.confidentiality)
                                            AjjStatusChip(c.status)
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(c.title, style = MaterialTheme.typography.titleMedium, color = AjjNavy)
                                    if (c.subjectName.isNotBlank()) {
                                        Text("Visado: ${c.subjectName}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    Text(c.description, style = MaterialTheme.typography.bodySmall)
                                    if (c.opinionText.isNotBlank()) {
                                        Text("Parecer: ${c.opinionText}", style = MaterialTheme.typography.bodySmall, color = AjjNavy)
                                    }
                                    if (c.decisionText.isNotBlank()) {
                                        Text("Decisão: ${c.decisionText}", style = MaterialTheme.typography.bodySmall, color = AjjGold)
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    OutlinedButton(onClick = { editingCase = c }) {
                                        Text("Emitir Parecer / Decisão")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFinanceDialog) {
        var scope by remember { mutableStateOf(if (currentUser.ajjRole.isNationalLeader) "NACIONAL" else "PROVINCIAL") }
        var provinceId by remember { mutableStateOf(currentUser.provinceId) }
        var type by remember { mutableStateOf("RECEITA") }
        var category by remember { mutableStateOf("Quotas Associativas") }
        var description by remember { mutableStateOf("") }
        var amountStr by remember { mutableStateOf("") }
        var refDoc by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showFinanceDialog = false },
            title = { Text("Novo Registo Financeiro") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("RECEITA", "QUOTA", "DESPESA").forEach { t ->
                            FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t) })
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
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Rubrica / Categoria") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = amountStr, onValueChange = { amountStr = it }, label = { Text("Valor em Kwanzas (AOA)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Descrição") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = refDoc, onValueChange = { refDoc = it }, label = { Text("Comprovativo / Referência") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amountStr.replace(",", ".").toDoubleOrNull() ?: 0.0
                        if (amt > 0 && description.isNotBlank()) {
                            onRecordFinance(scope, provinceId, type, category, description, amt, refDoc)
                            showFinanceDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AjjNavy)
                ) { Text("Registar") }
            },
            dismissButton = { TextButton(onClick = { showFinanceDialog = false }) { Text("Cancelar") } }
        )
    }

    if (showEthicsDialog) {
        var scope by remember { mutableStateOf(if (currentUser.ajjRole.isNationalLeader) "NACIONAL" else "PROVINCIAL") }
        var provinceId by remember { mutableStateOf(currentUser.provinceId) }
        var title by remember { mutableStateOf("") }
        var subject by remember { mutableStateOf("") }
        var description by remember { mutableStateOf("") }
        var confidentiality by remember { mutableStateOf("CONFIDENCIAL") }

        AlertDialog(
            onDismissRequest = { showEthicsDialog = false },
            title = { Text("Instaurar Processo Ético") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = confidentiality == "RESTRITO", onClick = { confidentiality = "RESTRITO" }, label = { Text("Restrito") })
                        FilterChip(selected = confidentiality == "CONFIDENCIAL", onClick = { confidentiality = "CONFIDENCIAL" }, label = { Text("Confidencial") })
                    }
                    if (currentUser.ajjRole.isNationalLeader) {
                        ProvinceDropdownField(selectedProvinceId = provinceId, onProvinceSelected = { provinceId = it.id })
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Assunto da ocorrência") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Visado (opcional)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Descrição factual") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank() && description.isNotBlank()) {
                            onCreateEthicalCase(scope, provinceId, title, description, subject, confidentiality)
                            showEthicsDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AjjNavy)
                ) { Text("Instaurar") }
            },
            dismissButton = { TextButton(onClick = { showEthicsDialog = false }) { Text("Cancelar") } }
        )
    }

    editingCase?.let { ec ->
        var status by remember(ec) { mutableStateOf(ec.status) }
        var opinion by remember(ec) { mutableStateOf(ec.opinionText) }
        var decision by remember(ec) { mutableStateOf(ec.decisionText) }

        AlertDialog(
            onDismissRequest = { editingCase = null },
            title = { Text("Tramitar ${ec.caseNumber}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("EM_ANALISE", "PARECER_EMITIDO", "DECISAO_FINAL", "ARQUIVADO").forEach { st ->
                            FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st.take(7)) })
                        }
                    }
                    OutlinedTextField(value = opinion, onValueChange = { opinion = it }, label = { Text("Parecer Técnico-Jurídico") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = decision, onValueChange = { decision = it }, label = { Text("Decisão Autorizada") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateEthicalCase(ec.id, ec.provinceId, status, opinion, decision)
                        editingCase = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AjjNavy)
                ) { Text("Guardar Tramitação") }
            },
            dismissButton = { TextButton(onClick = { editingCase = null }) { Text("Cancelar") } }
        )
    }
}
