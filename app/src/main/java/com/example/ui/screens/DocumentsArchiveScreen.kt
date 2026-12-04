package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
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
import com.example.model.InstitutionalDocument
import com.example.model.UserMember
import com.example.ui.components.AjjEmptyState
import com.example.ui.components.AjjSectionTitle
import com.example.ui.components.AjjStatusChip
import com.example.ui.components.ProvinceDropdownField
import com.example.ui.theme.AjjGold
import com.example.ui.theme.AjjNavy
import com.example.util.PdfDocumentGenerator

@Composable
fun DocumentsArchiveScreen(
    currentUser: UserMember,
    documents: List<InstitutionalDocument>,
    onCreateDocument: (
        docType: String,
        scope: String,
        provinceId: String,
        title: String,
        body: String,
        attachmentName: String,
        attachmentMimeType: String
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showCreateDialog by remember { mutableStateOf(false) }
    var filterType by remember { mutableStateOf("TODOS") }

    val types = listOf(
        "TODOS",
        "DESPACHO_PRESIDENCIAL",
        "DESPACHO_PROVINCIAL",
        "DESPACHO_NOMEACAO",
        "TERMO_POSSE",
        "DECLARACAO",
        "CERTIFICADO",
        "CONVOCATORIA",
        "ATA",
        "RELATORIO",
        "CREDENCIAL",
        "ARQUIVO_ANEXO"
    )
    val filtered = if (filterType == "TODOS") documents else documents.filter { it.docType == filterType }

    Scaffold(
        modifier = modifier,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = AjjNavy,
                contentColor = AjjGold,
                modifier = Modifier.testTag("create_document_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Emitir ou Arquivar Documento")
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
                    title = "Documentos Institucionais & Arquivo Digital",
                    subtitle = "Repositório oficial de despachos, termos de posse, declarações, atas e ficheiros arquivados com exportação PDF"
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(types) { t ->
                        FilterChip(
                            selected = filterType == t,
                            onClick = { filterType = t },
                            label = { Text(t.replace("_", " ")) }
                        )
                    }
                }
            }
            if (filtered.isEmpty()) {
                item {
                    AjjEmptyState(
                        icon = Icons.Default.Description,
                        title = "Arquivo sem documentos nesta categoria",
                        description = "Emita um documento oficial ou carregue um anexo para o arquivo digital da AJJ."
                    )
                }
            } else {
                items(filtered, key = { it.id }) { doc ->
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
                                Text(doc.documentNumber, style = MaterialTheme.typography.labelSmall, color = AjjGold)
                                AjjStatusChip(doc.docType)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(doc.title, style = MaterialTheme.typography.titleMedium, color = AjjNavy)
                            Text("Âmbito: ${doc.scope} • Emissor: ${doc.issuerName}", style = MaterialTheme.typography.bodySmall)
                            Text("Validação: ${doc.validationCode}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(doc.body, style = MaterialTheme.typography.bodySmall, maxLines = 4)
                            if (doc.attachmentName.isNotBlank()) {
                                Text("Ficheiro anexado: ${doc.attachmentName}", style = MaterialTheme.typography.labelSmall, color = AjjNavy)
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        val file = PdfDocumentGenerator.generateInstitutionalDocumentPdf(context, doc)
                                        PdfDocumentGenerator.shareFile(context, file, "application/pdf", "Exportar Documento AJJ")
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Exportar PDF")
                                }
                                Button(
                                    onClick = {
                                        val file = PdfDocumentGenerator.generateInstitutionalDocumentPdf(context, doc)
                                        PdfDocumentGenerator.printPdfFile(context, file, doc.documentNumber)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = AjjNavy),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Print, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Imprimir")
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
        CreateDocumentDialog(
            currentUser = currentUser,
            onDismiss = { showCreateDialog = false },
            onCreate = { type, scope, provId, title, body, attachName, attachMime ->
                onCreateDocument(type, scope, provId, title, body, attachName, attachMime)
                showCreateDialog = false
            }
        )
    }
}

@Composable
private fun CreateDocumentDialog(
    currentUser: UserMember,
    onDismiss: () -> Unit,
    onCreate: (String, String, String, String, String, String, String) -> Unit
) {
    val isNational = currentUser.ajjRole.isNationalLeader
    val isProvincial = currentUser.ajjRole.isProvincialLeader
    val availableTypes = if (isNational || isProvincial) {
        listOf("DESPACHO_PRESIDENCIAL", "DESPACHO_PROVINCIAL", "DECLARACAO", "CERTIFICADO", "CONVOCATORIA", "COMUNICADO", "ATA", "RELATORIO", "CREDENCIAL", "ARQUIVO_ANEXO")
    } else {
        listOf("ARQUIVO_ANEXO", "DECLARACAO")
    }

    var docType by remember { mutableStateOf(availableTypes.first()) }
    var scope by remember {
        mutableStateOf(
            when {
                isNational -> "NACIONAL"
                isProvincial -> "PROVINCIAL"
                else -> "PESSOAL"
            }
        )
    }
    var provinceId by remember { mutableStateOf(currentUser.provinceId) }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var attachmentName by remember { mutableStateOf("") }
    var attachmentMime by remember { mutableStateOf("") }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            attachmentName = uri.lastPathSegment ?: "ficheiro_anexo"
            attachmentMime = "application/pdf"
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Emitir / Arquivar Documento") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(availableTypes) { t ->
                        FilterChip(selected = docType == t, onClick = { docType = t }, label = { Text(t.replace("_", " ")) })
                    }
                }
                if (isNational) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = scope == "NACIONAL", onClick = { scope = "NACIONAL" }, label = { Text("Nacional") })
                        FilterChip(selected = scope == "PROVINCIAL", onClick = { scope = "PROVINCIAL" }, label = { Text("Provincial") })
                    }
                    if (scope == "PROVINCIAL") {
                        ProvinceDropdownField(selectedProvinceId = provinceId, onProvinceSelected = { provinceId = it.id })
                    }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Título oficial") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Corpo do documento / Notas de arquivo") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                OutlinedButton(
                    onClick = { filePicker.launch(arrayOf("application/pdf", "image/*")) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.AttachFile, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (attachmentName.isBlank()) "Anexar PDF/Imagem ao Arquivo" else attachmentName)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank() && body.isNotBlank()) {
                        onCreate(docType, scope, provinceId, title, body, attachmentName, attachmentMime)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = AjjNavy)
            ) { Text("Emitir e Arquivar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
