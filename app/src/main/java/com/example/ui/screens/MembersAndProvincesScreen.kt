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
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.AjjRole
import com.example.model.Province
import com.example.model.UserMember
import com.example.ui.components.AjjEmptyState
import com.example.ui.components.AjjSectionTitle
import com.example.ui.components.AjjStatusChip
import com.example.ui.theme.AjjError
import com.example.ui.theme.AjjGold
import com.example.ui.theme.AjjNavy
import com.example.ui.theme.AjjSuccess
import com.example.ui.theme.AjjWhite

@Composable
fun MembersAndProvincesScreen(
    currentUser: UserMember,
    members: List<UserMember>,
    provinces: List<Province>,
    onUpdateOwnProfile: (
        fullName: String,
        phone: String,
        whatsapp: String,
        municipality: String,
        address: String,
        academicDegree: String,
        legalArea: String,
        institution: String,
        photoUrl: String
    ) -> Unit,
    onUpdateMemberStatus: (UserMember, String) -> Unit,
    onDeleteMemberAccount: (UserMember) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(modifier = modifier.fillMaxSize()) {
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = AjjWhite,
            contentColor = AjjNavy
        ) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Meu Perfil") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Associados (${members.size})") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("21 Províncias") })
        }

        when (selectedTab) {
            0 -> OwnProfileTab(currentUser = currentUser, onSave = onUpdateOwnProfile)
            1 -> MembersDirectoryTab(
                currentUser = currentUser,
                members = members,
                onUpdateStatus = onUpdateMemberStatus,
                onDeleteAccount = onDeleteMemberAccount
            )
            else -> ProvincesListTab(provinces = provinces, members = members)
        }
    }
}

@Composable
private fun OwnProfileTab(
    currentUser: UserMember,
    onSave: (String, String, String, String, String, String, String, String, String) -> Unit
) {
    var fullName by remember(currentUser) { mutableStateOf(currentUser.fullName) }
    var phone by remember(currentUser) { mutableStateOf(currentUser.phone) }
    var whatsapp by remember(currentUser) { mutableStateOf(currentUser.whatsapp) }
    var municipality by remember(currentUser) { mutableStateOf(currentUser.municipality) }
    var address by remember(currentUser) { mutableStateOf(currentUser.address) }
    var academicDegree by remember(currentUser) { mutableStateOf(currentUser.academicDegree) }
    var legalArea by remember(currentUser) { mutableStateOf(currentUser.legalArea) }
    var institution by remember(currentUser) { mutableStateOf(currentUser.institution) }
    var photoUri by remember(currentUser) { mutableStateOf(currentUser.photoUrl) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? -> if (uri != null) photoUri = uri.toString() }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            AjjSectionTitle(
                title = "Portal do Associado — Perfil Pessoal",
                subtitle = "Pode atualizar os seus contactos e dados académicos. Cargo, província oficial e número de associado são geridos pela administração."
            )
        }
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, AjjGold.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("N.º Associado: ${currentUser.memberNumber.ifBlank { "Em atribuição" }}", style = MaterialTheme.typography.labelSmall, color = AjjGold)
                        AjjStatusChip(currentUser.status)
                    }
                    Text("Cargo: ${currentUser.roleTitle.ifBlank { currentUser.ajjRole.title }}", style = MaterialTheme.typography.titleSmall, color = AjjNavy)
                    Text("Província: ${currentUser.provinceName} • E-mail: ${currentUser.email}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        item { OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Nome completo") }, modifier = Modifier.fillMaxWidth()) }
        item { OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Contacto telefónico") }, modifier = Modifier.fillMaxWidth()) }
        item { OutlinedTextField(value = whatsapp, onValueChange = { whatsapp = it }, label = { Text("WhatsApp (+244...)") }, modifier = Modifier.fillMaxWidth()) }
        item { OutlinedTextField(value = municipality, onValueChange = { municipality = it }, label = { Text("Município") }, modifier = Modifier.fillMaxWidth()) }
        item { OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Endereço") }, modifier = Modifier.fillMaxWidth()) }
        item { OutlinedTextField(value = academicDegree, onValueChange = { academicDegree = it }, label = { Text("Formação académica") }, modifier = Modifier.fillMaxWidth()) }
        item { OutlinedTextField(value = legalArea, onValueChange = { legalArea = it }, label = { Text("Área jurídica") }, modifier = Modifier.fillMaxWidth()) }
        item { OutlinedTextField(value = institution, onValueChange = { institution = it }, label = { Text("Instituição") }, modifier = Modifier.fillMaxWidth()) }
        item {
            OutlinedButton(
                onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.PhotoCamera, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (photoUri.isNotBlank()) "Atualizar Fotografia (Selecionada)" else "Selecionar Fotografia")
            }
        }
        item {
            Button(
                onClick = {
                    onSave(fullName, phone, whatsapp, municipality, address, academicDegree, legalArea, institution, photoUri)
                },
                colors = ButtonDefaults.buttonColors(containerColor = AjjNavy),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_profile_button")
            ) {
                Text("Guardar Alterações do Perfil")
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun MembersDirectoryTab(
    currentUser: UserMember,
    members: List<UserMember>,
    onUpdateStatus: (UserMember, String) -> Unit,
    onDeleteAccount: (UserMember) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var deleteCandidate by remember { mutableStateOf<UserMember?>(null) }
    val isPresidente = currentUser.ajjRole == AjjRole.PRESIDENTE
    val canManageStatus = isPresidente || currentUser.ajjRole == AjjRole.COORDENADOR_PROVINCIAL

    val filtered = members.filter {
        search.isBlank() ||
            it.fullName.contains(search, ignoreCase = true) ||
            it.provinceName.contains(search, ignoreCase = true) ||
            it.memberNumber.contains(search, ignoreCase = true)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                label = { Text("Pesquisar por nome, província ou n.º") },
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (filtered.isEmpty()) {
            item {
                AjjEmptyState(
                    icon = Icons.Default.Groups,
                    title = "Sem associados para apresentar",
                    description = "Os associados da sua área administrativa aparecerão aqui."
                )
            }
        } else {
            items(filtered, key = { it.userId }) { m ->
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
                            Text(m.memberNumber.ifBlank { "Sem N.º" }, style = MaterialTheme.typography.labelSmall, color = AjjGold)
                            AjjStatusChip(m.status)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(m.fullName, style = MaterialTheme.typography.titleMedium, color = AjjNavy)
                        Text("${m.roleTitle.ifBlank { m.ajjRole.title }} • ${m.provinceName}", style = MaterialTheme.typography.bodySmall)
                        Text("E-mail: ${m.email} • WhatsApp: ${m.whatsapp.ifBlank { "—" }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                        if (canManageStatus && m.userId != currentUser.userId) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (m.status != "SUSPENSO") {
                                    OutlinedButton(onClick = { onUpdateStatus(m, "SUSPENSO") }) {
                                        Icon(Icons.Default.Block, contentDescription = null, tint = AjjError)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Suspender")
                                    }
                                } else {
                                    Button(
                                        onClick = { onUpdateStatus(m, "ATIVO") },
                                        colors = ButtonDefaults.buttonColors(containerColor = AjjSuccess)
                                    ) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Reativar")
                                    }
                                }
                                if (isPresidente) {
                                    OutlinedButton(onClick = { deleteCandidate = m }) {
                                        Icon(Icons.Default.Delete, contentDescription = null, tint = AjjError)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Eliminar")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    deleteCandidate?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Eliminar Conta com Registo de Auditoria") },
            text = { Text("Confirma a eliminação da conta de ${target.fullName}? Esta operação ficará permanentemente registada nos logs de auditoria.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteAccount(target)
                        deleteCandidate = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AjjError)
                ) { Text("Confirmar Eliminação") }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun ProvincesListTab(
    provinces: List<Province>,
    members: List<UserMember>
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            AjjSectionTitle(
                title = "Coordenações Provinciais (21 Províncias)",
                subtitle = "Divisão territorial oficial da República de Angola na AJJ"
            )
        }
        if (provinces.isEmpty()) {
            item {
                AjjEmptyState(
                    icon = Icons.Default.Map,
                    title = "A carregar províncias",
                    description = "As 21 províncias de Angola estão a ser sincronizadas."
                )
            }
        } else {
            items(provinces, key = { it.id }) { prov ->
                val localTeamCount = members.count { it.provinceId == prov.id && it.ajjRole.isProvincialLeader }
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
                            Text("${prov.name} (${prov.code})", style = MaterialTheme.typography.titleMedium, color = AjjNavy)
                            AjjStatusChip(if (prov.coordinatorUid.isNotBlank()) "CONSTITUIDA" else "PENDENTE")
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Coordenador(a): ${prov.coordinatorName.ifBlank { "A aguardar nomeação presidencial" }}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "Membros ativos registados: ${prov.activeMembersCount} • Dirigentes provinciais visíveis: $localTeamCount",
                            style = MaterialTheme.typography.labelSmall,
                            color = AjjGold
                        )
                    }
                }
            }
        }
    }
}
