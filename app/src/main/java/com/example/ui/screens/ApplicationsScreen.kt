package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.WhatsAppService
import com.example.model.AjjRole
import com.example.model.Application
import com.example.model.UserMember
import com.example.ui.components.AjjEmptyState
import com.example.ui.components.AjjSectionTitle
import com.example.ui.components.AjjStatusChip
import com.example.ui.components.ProvinceDropdownField
import com.example.ui.theme.AjjError
import com.example.ui.theme.AjjGold
import com.example.ui.theme.AjjNavy
import com.example.ui.theme.AjjSuccess
import com.example.ui.theme.AjjWhite

@Composable
fun ApplicationsScreen(
    currentUser: UserMember,
    applications: List<Application>,
    onSubmitApplication: (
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
    ) -> Unit,
    onReviewApplication: (Application, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val canReview = currentUser.ajjRole == AjjRole.PRESIDENTE ||
        currentUser.ajjRole == AjjRole.SECRETARIO_NACIONAL ||
        currentUser.ajjRole == AjjRole.COORDENADOR_PROVINCIAL

    var selectedTab by remember { mutableIntStateOf(if (canReview) 0 else 1) }

    Column(modifier = modifier.fillMaxSize()) {
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = AjjWhite,
            contentColor = AjjNavy
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text(if (canReview) "Análise (${applications.size})" else "Minhas Candidaturas") }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Nova Candidatura") }
            )
        }

        if (selectedTab == 0) {
            ApplicationsReviewTab(
                applications = applications,
                canReview = canReview,
                onReviewApplication = onReviewApplication
            )
        } else {
            NewApplicationFormTab(
                currentUser = currentUser,
                onSubmitApplication = onSubmitApplication
            )
        }
    }
}

@Composable
private fun ApplicationsReviewTab(
    applications: List<Application>,
    canReview: Boolean,
    onReviewApplication: (Application, String, String) -> Unit
) {
    val context = LocalContext.current
    var reviewingApp by remember { mutableStateOf<Application?>(null) }
    var reviewNotes by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AjjSectionTitle(
                title = if (canReview) "Gestão de Candidaturas e Adesões" else "Estado da Candidatura",
                subtitle = if (canReview) "Aprovar, rejeitar ou solicitar correções com emissão automática de Cartão Digital" else "Acompanhe a análise da sua adesão à AJJ"
            )
        }
        if (applications.isEmpty()) {
            item {
                AjjEmptyState(
                    icon = Icons.Default.CheckCircle,
                    title = "Sem candidaturas registadas",
                    description = "Utilize o separador «Nova Candidatura» para submeter uma adesão."
                )
            }
        } else {
            items(applications, key = { it.id }) { app ->
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(app.applicationNumber, style = MaterialTheme.typography.labelSmall, color = AjjGold)
                            AjjStatusChip(app.status)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(app.fullName, style = MaterialTheme.typography.titleMedium, color = AjjNavy)
                        Text("Província: ${app.provinceName} • Município: ${app.municipality}", style = MaterialTheme.typography.bodySmall)
                        Text("BI: ${app.biNumber} • WhatsApp: ${app.whatsapp}", style = MaterialTheme.typography.bodySmall)
                        Text("Formação: ${app.academicDegree} (${app.legalArea}) — ${app.institution}", style = MaterialTheme.typography.bodySmall)
                        if (app.documentsSummary.isNotBlank()) {
                            Text("Anexos: ${app.documentsSummary}", style = MaterialTheme.typography.labelSmall, color = AjjNavy)
                        }
                        if (app.reviewNotes.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Parecer Administrativo: ${app.reviewNotes}", style = MaterialTheme.typography.bodySmall, color = AjjGold, fontWeight = FontWeight.SemiBold)
                        }
                        if (canReview) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        reviewingApp = app
                                        reviewNotes = ""
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = AjjNavy),
                                    modifier = Modifier.testTag("review_app_${app.id}")
                                ) {
                                    Text("Analisar / Decidir")
                                }
                                OutlinedButton(onClick = {
                                    WhatsAppService.launchEmailIntent(
                                        context = context,
                                        toEmail = app.email,
                                        subject = "AJJ — Candidatura ${app.applicationNumber} (${app.status})",
                                        body = "Prezado(a) ${app.fullName},\n\nInformamos que a sua candidatura ${app.applicationNumber} na Associação de Jovens Juristas encontra-se no estado: ${app.status}.\n\nAceda ao SGAJJ com a sua conta Google (${app.email}) para ativar ou consultar o seu portal.\n\n«Juntos em prol do bem maior»"
                                    )
                                }) {
                                    Icon(Icons.Default.Email, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("E-mail")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    reviewingApp?.let { app ->
        AlertDialog(
            onDismissRequest = { reviewingApp = null },
            title = { Text("Decisão Administrativa — ${app.applicationNumber}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${app.fullName} • ${app.provinceName}", style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(
                        value = reviewNotes,
                        onValueChange = { reviewNotes = it },
                        label = { Text("Observações / Despacho de Análise") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = {
                            onReviewApplication(app, "APROVADA", reviewNotes.ifBlank { "Candidatura aprovada nos termos estatutários." })
                            reviewingApp = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AjjSuccess)
                    ) { Text("Aprovar") }
                    OutlinedButton(
                        onClick = {
                            onReviewApplication(app, "CORRECAO_SOLICITADA", reviewNotes.ifBlank { "Solicita-se revisão dos dados/documentos." })
                            reviewingApp = null
                        }
                    ) { Text("Corrigir") }
                    Button(
                        onClick = {
                            onReviewApplication(app, "REJEITADA", reviewNotes.ifBlank { "Não cumpre os requisitos estatutários." })
                            reviewingApp = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AjjError)
                    ) { Text("Rejeitar") }
                }
            },
            dismissButton = {
                TextButton(onClick = { reviewingApp = null }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun NewApplicationFormTab(
    currentUser: UserMember,
    onSubmitApplication: (
        String, String, String, String, String, String, String,
        String, String, String, String, String, String, String, String, Boolean
    ) -> Unit
) {
    var fullName by remember { mutableStateOf(currentUser.fullName) }
    var birthDate by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("Masculino") }
    var biNumber by remember { mutableStateOf("") }
    var email by remember { mutableStateOf(currentUser.email) }
    var phone by remember { mutableStateOf("") }
    var whatsapp by remember { mutableStateOf("+244") }
    var provinceId by remember { mutableStateOf(currentUser.provinceId) }
    var municipality by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var academicDegree by remember { mutableStateOf("Licenciatura em Direito") }
    var legalArea by remember { mutableStateOf("Direito Civil e Administrativo") }
    var institution by remember { mutableStateOf("") }
    var photoUri by remember { mutableStateOf<Uri?>(null) }
    var attachedDocs by remember { mutableStateOf<List<String>>(emptyList()) }
    var acceptedStatutes by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) photoUri = uri }

    val docPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            attachedDocs = uris.mapIndexed { idx, u -> u.lastPathSegment ?: "Documento_${idx + 1}.pdf" }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            AjjSectionTitle(
                title = "Formulário Oficial de Adesão",
                subtitle = "Preencha todos os dados para candidatura à Associação de Jovens Juristas"
            )
        }
        item {
            OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Nome completo *") }, modifier = Modifier.fillMaxWidth().testTag("app_full_name"))
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = birthDate, onValueChange = { birthDate = it }, label = { Text("Data de nascimento (DD/MM/AAAA)") }, modifier = Modifier.weight(1f))
                OutlinedTextField(value = biNumber, onValueChange = { biNumber = it }, label = { Text("N.º Bilhete de Identidade *") }, modifier = Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Sexo:", style = MaterialTheme.typography.labelMedium)
                listOf("Masculino", "Feminino").forEach { g ->
                    FilterChip(selected = gender == g, onClick = { gender = g }, label = { Text(g) })
                }
            }
        }
        item {
            OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("E-mail *") }, modifier = Modifier.fillMaxWidth())
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Telefone") }, modifier = Modifier.weight(1f))
                OutlinedTextField(value = whatsapp, onValueChange = { whatsapp = it }, label = { Text("WhatsApp (+244...) *") }, modifier = Modifier.weight(1f))
            }
        }
        item {
            ProvinceDropdownField(
                selectedProvinceId = provinceId,
                onProvinceSelected = { provinceId = it.id },
                label = "Província (Obrigatório — 21 Províncias) *"
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = municipality, onValueChange = { municipality = it }, label = { Text("Município") }, modifier = Modifier.weight(1f))
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Endereço") }, modifier = Modifier.weight(1f))
            }
        }
        item {
            OutlinedTextField(value = academicDegree, onValueChange = { academicDegree = it }, label = { Text("Formação académica") }, modifier = Modifier.fillMaxWidth())
        }
        item {
            OutlinedTextField(value = legalArea, onValueChange = { legalArea = it }, label = { Text("Área de formação jurídica") }, modifier = Modifier.fillMaxWidth())
        }
        item {
            OutlinedTextField(value = institution, onValueChange = { institution = it }, label = { Text("Instituição de ensino ou profissional") }, modifier = Modifier.fillMaxWidth())
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.PhotoCamera, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (photoUri != null) "Foto Selecionada" else "Anexar Fotografia")
                }
                OutlinedButton(
                    onClick = { docPicker.launch(arrayOf("application/pdf", "image/*")) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.AttachFile, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (attachedDocs.isEmpty()) "Anexar Docs (PDF/Img)" else "${attachedDocs.size} Doc(s)")
                }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = acceptedStatutes,
                    onCheckedChange = { acceptedStatutes = it },
                    modifier = Modifier.testTag("accept_statutes_checkbox")
                )
                Text(
                    text = "Declaro aceitar integralmente os Estatutos, Regulamentos e o Código de Ética da Associação de Jovens Juristas.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
        item {
            Button(
                onClick = {
                    onSubmitApplication(
                        fullName, birthDate, gender, biNumber, email, phone, whatsapp,
                        provinceId, municipality, address, academicDegree, legalArea,
                        institution, photoUri?.toString().orEmpty(), attachedDocs.joinToString(", "),
                        acceptedStatutes
                    )
                },
                enabled = acceptedStatutes && fullName.isNotBlank() && biNumber.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = AjjNavy),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("submit_application_button")
            ) {
                Text("Submeter Candidatura Oficial")
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
