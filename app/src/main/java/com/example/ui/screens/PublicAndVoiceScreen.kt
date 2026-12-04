package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.filled.Comment
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AjjRole
import com.example.model.Article
import com.example.model.ArticleComment
import com.example.model.InstitutionalSetting
import com.example.model.UserMember
import com.example.ui.components.AjjEmptyState
import com.example.ui.components.AjjSealHeader
import com.example.ui.components.AjjSectionTitle
import com.example.ui.components.AjjStatusChip
import com.example.ui.components.ProvinceDropdownField
import com.example.ui.theme.AjjGold
import com.example.ui.theme.AjjNavy
import com.example.ui.theme.AjjWhite
import kotlinx.coroutines.flow.Flow

@Composable
fun PublicAndVoiceScreen(
    currentUser: UserMember,
    articles: List<Article>,
    settings: InstitutionalSetting,
    observeComments: (String) -> Flow<List<ArticleComment>>,
    onPublishArticle: (category: String, scope: String, provinceId: String, title: String, summary: String, body: String, mediaLabel: String) -> Unit,
    onLikeArticle: (String) -> Unit,
    onAddComment: (String, String) -> Unit,
    onModerateComment: (String, String, String) -> Unit,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showPublishDialog by remember { mutableStateOf(false) }
    var selectedArticleForComments by remember { mutableStateOf<Article?>(null) }
    var filterCategory by remember { mutableStateOf("TODOS") }
    val context = LocalContext.current

    val canPublish = currentUser.ajjRole.isNationalLeader || currentUser.ajjRole.isProvincialLeader

    Scaffold(
        modifier = modifier,
        floatingActionButton = {
            if (selectedTab == 0 && canPublish) {
                FloatingActionButton(
                    onClick = { showPublishDialog = true },
                    containerColor = AjjNavy,
                    contentColor = AjjGold,
                    modifier = Modifier.testTag("publish_article_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Publicar em A Voz Jurídica")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = AjjWhite,
                contentColor = AjjNavy
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("A Voz Jurídica") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Portal Institucional") }
                )
            }

            if (selectedTab == 0) {
                val categories = listOf("TODOS", "NOTICIA", "ARTIGO_JURIDICO", "COMUNICADO", "EVENTO", "OPINIAO", "ENTREVISTA")
                val filtered = if (filterCategory == "TODOS") articles else articles.filter { it.category == filterCategory }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Spacer(modifier = Modifier.height(6.dp))
                        AjjSectionTitle(
                            title = "A Voz Jurídica",
                            subtitle = "Notícias, doutrina, comunicados oficiais e eventos da AJJ"
                        )
                    }
                    item {
                        androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(categories) { cat ->
                                FilterChip(
                                    selected = filterCategory == cat,
                                    onClick = { filterCategory = cat },
                                    label = { Text(cat.replace("_", " ")) }
                                )
                            }
                        }
                    }

                    if (filtered.isEmpty()) {
                        item {
                            AjjEmptyState(
                                icon = Icons.Default.Newspaper,
                                title = "Sem publicações nesta categoria",
                                description = "As publicações nacionais e provinciais aparecerão aqui."
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { article ->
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
                                        AjjStatusChip(article.category)
                                        Text(
                                            text = "${article.scope} • ${article.provinceName}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AjjGold
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(article.title, style = MaterialTheme.typography.titleMedium, color = AjjNavy)
                                    if (article.summary.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(article.summary, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(article.body, style = MaterialTheme.typography.bodyMedium)
                                    if (article.mediaLabel.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text("Anexo/Multimédia: ${article.mediaLabel}", style = MaterialTheme.typography.labelSmall, color = AjjNavy)
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    HorizontalDivider()
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Por ${article.authorName}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            TextButton(onClick = { onLikeArticle(article.id) }) {
                                                Icon(Icons.Default.ThumbUp, contentDescription = "Reagir", tint = AjjNavy)
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("${article.likesCount}")
                                            }
                                            TextButton(onClick = { selectedArticleForComments = article }) {
                                                Icon(Icons.Default.Comment, contentDescription = "Comentários", tint = AjjGold)
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("${article.commentsCount}")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(80.dp)) }
                }
            } else {
                // Portal Público Institucional
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        AjjSealHeader(
                            title = "Associação de Jovens Juristas",
                            subtitle = settings.motto,
                            badgeText = settings.statutesVersion
                        )
                    }
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("História, Missão e Princípios", style = MaterialTheme.typography.titleMedium, color = AjjNavy)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    "A Associação de Jovens Juristas (AJJ) é uma instituição nacional angolana dedicada ao fortalecimento do Estado Democrático de Direito, capacitação técnica dos jovens juristas, defesa da ética profissional e promoção da justiça social em todas as 21 províncias de Angola.",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("Estrutura Organizacional", style = MaterialTheme.typography.titleMedium, color = AjjNavy)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text("• Direção Central: Presidente, Secretário Nacional e 4 Diretores Nacionais (Comunicação e Imagem, Fiscalização Ética, Planeamento e Logística, Finanças e Tesouro).")
                                Text("• Coordenações Provinciais (21 Províncias): Coordenador Provincial e 5 Secretários Provinciais.")
                                Text("• Assembleia de Associados e Conselhos de Ética.")
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { onNavigate("applications") }) {
                                        Text("Aderir à AJJ")
                                    }
                                    OutlinedButton(onClick = { onNavigate("member_card") }) {
                                        Text("Validar Cartão QR")
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, AjjGold.copy(alpha = 0.5f))
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("Descarregar Aplicação & Contactos", style = MaterialTheme.typography.titleMedium, color = AjjNavy)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text("E-mail Institucional: associacaodejovensjuristas@gmail.com", style = MaterialTheme.typography.bodySmall)
                                Text("WhatsApp Oficial: ${settings.whatsappBusinessNumber.ifBlank { "+244 923 000 000" }}", style = MaterialTheme.typography.bodySmall)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    "Encontra-se atualmente a utilizar a aplicação oficial Android nativa SGAJJ.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AjjGold,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (settings.officialAppUrl.startsWith("https://")) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Button(
                                        onClick = {
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(settings.officialAppUrl)))
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = AjjNavy)
                                    ) {
                                        Icon(Icons.Default.Download, contentDescription = null)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Portal Web Oficial")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPublishDialog) {
        PublishArticleDialog(
            currentUser = currentUser,
            onDismiss = { showPublishDialog = false },
            onPublish = { cat, scope, provId, title, summary, body, media ->
                onPublishArticle(cat, scope, provId, title, summary, body, media)
                showPublishDialog = false
            }
        )
    }

    selectedArticleForComments?.let { article ->
        val comments by observeComments(article.id).collectAsStateWithLifecycle(initialValue = emptyList())
        var commentText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { selectedArticleForComments = null },
            title = { Text("Comentários — ${article.title}", maxLines = 2) },
            text = {
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    comments.forEach { c ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(c.authorName, style = MaterialTheme.typography.labelMedium, color = AjjNavy)
                                    IconButton(
                                        onClick = { onModerateComment(article.id, c.id, "DENUNCIADO") },
                                        modifier = Modifier.height(28.dp)
                                    ) {
                                        Icon(Icons.Default.Flag, contentDescription = "Denunciar comentário", tint = AjjGold)
                                    }
                                }
                                Text(
                                    text = if (c.moderationStatus == "OCULTO") "[Conteúdo ocultado pela moderação]" else c.text,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = commentText,
                        onValueChange = { commentText = it },
                        label = { Text("Adicionar comentário jurídico") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (commentText.isNotBlank()) {
                            onAddComment(article.id, commentText)
                            commentText = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AjjNavy)
                ) { Text("Publicar") }
            },
            dismissButton = {
                TextButton(onClick = { selectedArticleForComments = null }) { Text("Fechar") }
            }
        )
    }
}

@Composable
private fun PublishArticleDialog(
    currentUser: UserMember,
    onDismiss: () -> Unit,
    onPublish: (String, String, String, String, String, String, String) -> Unit
) {
    var category by remember { mutableStateOf("NOTICIA") }
    var scope by remember { mutableStateOf(if (currentUser.ajjRole.isNationalLeader) "NACIONAL" else "PROVINCIAL") }
    var provinceId by remember { mutableStateOf(currentUser.provinceId) }
    var title by remember { mutableStateOf("") }
    var summary by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var mediaLabel by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nova Publicação — A Voz Jurídica") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("NOTICIA", "ARTIGO_JURIDICO", "COMUNICADO", "EVENTO").forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.take(6)) })
                    }
                }
                if (currentUser.ajjRole.isNationalLeader) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = scope == "NACIONAL", onClick = { scope = "NACIONAL" }, label = { Text("Nacional") })
                        FilterChip(selected = scope == "PROVINCIAL", onClick = { scope = "PROVINCIAL" }, label = { Text("Provincial") })
                    }
                }
                if (scope == "PROVINCIAL") {
                    ProvinceDropdownField(
                        selectedProvinceId = provinceId,
                        onProvinceSelected = { provinceId = it.id },
                        enabled = currentUser.ajjRole.isNationalLeader
                    )
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Título") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = summary, onValueChange = { summary = it }, label = { Text("Resumo") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Texto completo") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = mediaLabel, onValueChange = { mediaLabel = it }, label = { Text("Legenda / Referência Multimédia (opcional)") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank() && body.isNotBlank()) {
                        onPublish(category, scope, provinceId, title, summary, body, mediaLabel)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = AjjNavy)
            ) { Text("Publicar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
