package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AjjRole
import com.example.model.MemberCard
import com.example.model.UserMember
import com.example.ui.components.AjjEmptyState
import com.example.ui.components.AjjSectionTitle
import com.example.ui.components.AjjStatusChip
import com.example.ui.components.QrCodePreview
import com.example.ui.theme.AjjError
import com.example.ui.theme.AjjGold
import com.example.ui.theme.AjjGoldSoft
import com.example.ui.theme.AjjNavy
import com.example.ui.theme.AjjSuccess
import com.example.ui.theme.AjjWhite
import com.example.util.PdfDocumentGenerator

@Composable
fun MemberCardScreen(
    currentUser: UserMember,
    cards: List<MemberCard>,
    validationResult: Result<MemberCard?>?,
    onValidateCode: (String) -> Unit,
    onUpdateCardStatus: (String, String, String, String?) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var codeInput by remember { mutableStateOf("") }
    val context = LocalContext.current
    val canManageCards = currentUser.ajjRole.isNationalLeader || currentUser.ajjRole == AjjRole.COORDENADOR_PROVINCIAL

    Column(modifier = modifier.fillMaxSize()) {
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = AjjWhite,
            contentColor = AjjNavy
        ) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Cartões (${cards.size})") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Validar Cartão QR") })
        }

        if (selectedTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    AjjSectionTitle(
                        title = "Cartão Digital de Associado",
                        subtitle = "Documento oficial com QR Code individual, exportável em PDF e Imagem PNG"
                    )
                }
                if (cards.isEmpty()) {
                    item {
                        AjjEmptyState(
                            icon = Icons.Default.Badge,
                            title = "Nenhum cartão emitido ainda",
                            description = "O cartão digital é gerado automaticamente após a aprovação da candidatura de adesão."
                        )
                    }
                } else {
                    items(cards, key = { it.id }) { card ->
                        DigitalMemberCardView(
                            card = card,
                            canManage = canManageCards,
                            onExportPdf = {
                                val pdf = PdfDocumentGenerator.generateMemberCardPdf(context, card)
                                PdfDocumentGenerator.shareFile(context, pdf, "application/pdf", "Partilhar Cartão AJJ (PDF)")
                            },
                            onPrintPdf = {
                                val pdf = PdfDocumentGenerator.generateMemberCardPdf(context, card)
                                PdfDocumentGenerator.printPdfFile(context, pdf, "Cartao_AJJ_${card.memberNumber}")
                            },
                            onExportImage = {
                                val png = PdfDocumentGenerator.saveMemberCardImage(context, card)
                                PdfDocumentGenerator.shareFile(context, png, "image/png", "Partilhar Cartão AJJ (PNG)")
                            },
                            onSuspend = { onUpdateCardStatus(card.id, card.provinceId, "SUSPENSO", null) },
                            onRenew = { onUpdateCardStatus(card.id, card.provinceId, "ATIVO", "2029-12-31") }
                        )
                    }
                }
            }
        } else {
            // Public/Authenticated QR Card Validation (strictly non-PII)
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    AjjSectionTitle(
                        title = "Validação Oficial de Cartão",
                        subtitle = "Confirme a autenticidade e validade apresentando apenas os dados estritamente necessários"
                    )
                }
                item {
                    OutlinedTextField(
                        value = codeInput,
                        onValueChange = { codeInput = it },
                        label = { Text("Código de Validação QR (ex: VAL-ABC123)") },
                        leadingIcon = { Icon(Icons.Default.QrCodeScanner, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth().testTag("validate_card_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { if (codeInput.isNotBlank()) onValidateCode(codeInput) },
                        colors = ButtonDefaults.buttonColors(containerColor = AjjNavy),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("validate_card_button")
                    ) {
                        Text("Verificar Autenticidade")
                    }
                }

                validationResult?.let { res ->
                    item {
                        val card = res.getOrNull()
                        if (res.isFailure) {
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                                Text(
                                    text = res.exceptionOrNull()?.localizedMessage ?: "Erro na validação.",
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        } else if (card == null) {
                            AjjEmptyState(
                                icon = Icons.Default.Block,
                                title = "Cartão Não Encontrado",
                                description = "Nenhum cartão oficial corresponde ao código informado."
                            )
                        } else {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(2.dp, if (card.status == "ATIVO") AjjSuccess else AjjError)
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = if (card.status == "ATIVO") AjjSuccess else AjjError)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Resultado da Validação", style = MaterialTheme.typography.titleMedium, color = AjjNavy)
                                        }
                                        AjjStatusChip(card.status)
                                    }
                                    HorizontalDivider()
                                    Text("Associado: ${card.fullName}", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                                    Text("N.º de Associado: ${card.memberNumber}", style = MaterialTheme.typography.bodyMedium)
                                    Text("Província: ${card.provinceName}", style = MaterialTheme.typography.bodyMedium)
                                    Text("Categoria: ${card.category}", style = MaterialTheme.typography.bodyMedium)
                                    Text("Emissão: ${card.issuedDate} • Validade: ${card.expiresDate.ifBlank { "—" }}", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DigitalMemberCardView(
    card: MemberCard,
    canManage: Boolean,
    onExportPdf: () -> Unit,
    onPrintPdf: () -> Unit,
    onExportImage: () -> Unit,
    onSuspend: () -> Unit,
    onRenew: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = AjjWhite),
        border = BorderStroke(2.dp, AjjGold),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column {
            // Official Navy Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AjjNavy)
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = AjjWhite,
                    border = BorderStroke(1.5.dp, AjjGold),
                    modifier = Modifier.size(48.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_ajj_logo),
                        contentDescription = "Logotipo AJJ",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.padding(2.dp).clip(CircleShape)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("ASSOCIAÇÃO DE JOVENS JURISTAS", style = MaterialTheme.typography.titleSmall, color = AjjWhite)
                    Text("«Juntos em prol do bem maior»", style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic), color = AjjGoldSoft)
                }
                AjjStatusChip(card.status)
            }
            HorizontalDivider(thickness = 3.dp, color = AjjGold)

            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("NOME DO ASSOCIADO", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(card.fullName, style = MaterialTheme.typography.titleMedium, color = AjjNavy, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("N.º ${card.memberNumber}", style = MaterialTheme.typography.labelLarge, color = AjjGold)
                    Text("Província: ${card.provinceName}", style = MaterialTheme.typography.bodySmall)
                    Text("Categoria: ${card.category}", style = MaterialTheme.typography.bodySmall)
                    Text("Emissão: ${card.issuedDate} • Código: ${card.validationCode}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(modifier = Modifier.width(12.dp))
                QrCodePreview(
                    content = "https://ajj.ao/validar/${card.validationCode}",
                    size = 110.dp
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth().padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(onClick = onExportPdf, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("PDF")
                }
                OutlinedButton(onClick = onExportImage, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Image, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("PNG")
                }
                OutlinedButton(onClick = onPrintPdf, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Print, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Imprimir")
                }
            }
            if (canManage) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (card.status == "ATIVO") {
                        OutlinedButton(onClick = onSuspend, modifier = Modifier.weight(1f)) {
                            Text("Suspender Cartão", color = AjjError)
                        }
                    }
                    Button(
                        onClick = onRenew,
                        colors = ButtonDefaults.buttonColors(containerColor = AjjNavy),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Renovar / Ativar")
                    }
                }
            }
        }
    }
}
