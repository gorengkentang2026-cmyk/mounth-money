package com.keuangan.bulanan.ui.screens

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.keuangan.bulanan.BuildConfig
import com.keuangan.bulanan.data.model.MonthlyHistoryDto
import com.keuangan.bulanan.data.model.UserDto
import com.keuangan.bulanan.ui.theme.AppStrings
import com.keuangan.bulanan.ui.theme.parseHexColorOrNull
import com.keuangan.bulanan.viewmodel.formatRupiah
import java.io.File

@Composable
fun HistoryExportScreen(
    user: UserDto?,
    strings: AppStrings,
    currentLang: String,
    selectedMonth: String,
    themeMode: String,
    customBgHex: String,
    customAccentHex: String,
    customTextHex: String,
    lastDailyBackupDate: String,
    history: List<MonthlyHistoryDto>,
    onDownloadExcel: () -> Unit,
    onDownloadPdf: () -> Unit,
    onThemeChange: (String) -> Unit,
    onLanguageChange: (String) -> Unit,
    onSaveCustomColors: (String, String, String) -> Unit,
    onUpdateProfile: (String, Uri?) -> Unit,
    onBackupToDrive: (Uri) -> Unit,
    onRestoreFromDrive: (Uri) -> Unit,
    onLinkGoogle: () -> Unit,
    onLogout: () -> Unit
) {
    var nameInput by remember(user?.name) { mutableStateOf(user?.name ?: "") }
    var pickedPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var bgHexInput by remember(customBgHex) { mutableStateOf(customBgHex) }
    var accentHexInput by remember(customAccentHex) { mutableStateOf(customAccentHex) }
    var textHexInput by remember(customTextHex) { mutableStateOf(customTextHex) }
    var showSaveProfileConfirm by remember { mutableStateOf(false) }
    var showLogoutConfirm by remember { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            pickedPhotoUri = uri
            onUpdateProfile(nameInput.ifBlank { user?.name ?: "Pengguna" }, uri)
        }
    }

    val backupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onBackupToDrive(uri)
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onRestoreFromDrive(uri)
    }

    val avatarBitmap = remember(user?.avatarUrl) {
        val path = user?.avatarUrl.orEmpty()
        if (path.isNotBlank() && File(path).exists()) {
            runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull()
        } else null
    }

    val bgPresets = listOf("#F4F4F5", "#FFFFFF", "#09090B", "#18181B", "#0B1A3B", "#EFF6FF", "#ECFDF5", "#FEFCE8")
    val accentPresets = listOf("#18181B", "#F4F4F5", "#2563EB", "#0284C7", "#16A34A", "#D97706", "#DC2626", "#52525B")
    val textPresets = listOf("#09090B", "#334155", "#FAFAFA", "#0284C7", "#166534", "#92400E", "#991B1B")

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${strings.exportReport} ($selectedMonth)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(onClick = onDownloadExcel, modifier = Modifier.weight(1f)) {
                            Text(strings.downloadExcel)
                        }
                        OutlinedButton(onClick = onDownloadPdf, modifier = Modifier.weight(1f)) {
                            Text(strings.downloadPdf)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { backupLauncher.launch("finansialku_backup_${user?.email ?: "data"}.json") },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Backup Drive / HP")
                        }
                        OutlinedButton(
                            onClick = { restoreLauncher.launch(arrayOf("application/json")) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Pulihkan Backup")
                        }
                    }
                    Text(
                        text = "Auto-Backup Harian: Aktif (Download/Finansialku/Harian)${if (lastDailyBackupDate.isNotBlank()) " • Terakhir: $lastDailyBackupDate" else ""}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF16A34A)
                    )
                }
            }
        }

        // Pengaturan Profil (Foto + Nama Akun)
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.profileSettings, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Finansialku v${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .border(2.dp, MaterialTheme.colorScheme.outline, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (avatarBitmap != null) {
                                Image(
                                    bitmap = avatarBitmap,
                                    contentDescription = "Foto Profil",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(34.dp))
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(user?.email ?: "-", style = MaterialTheme.typography.bodySmall)
                            OutlinedButton(onClick = { imagePicker.launch("image/*") }) {
                                Text(strings.changePhoto)
                            }
                        }
                    }
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Nama Akun") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { showSaveProfileConfirm = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(strings.saveProfile)
                    }
                }
            }
        }

        // Pengaturan Tema, Warna Background & Aksen, Bahasa & Google
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings.appearanceAndAccount, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("system" to strings.systemTheme, "light" to strings.lightTheme, "dark" to strings.darkTheme).forEach { (mode, label) ->
                            FilterChip(
                                selected = themeMode == mode,
                                onClick = { onThemeChange(mode) },
                                label = { Text(label) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = currentLang == "id",
                            onClick = { onLanguageChange("id") },
                            label = { Text("Indonesia") }
                        )
                        FilterChip(
                            selected = currentLang == "en",
                            onClick = { onLanguageChange("en") },
                            label = { Text("English") }
                        )
                    }

                    Text(strings.customColors, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    Text("Tema Cepat:", style = MaterialTheme.typography.labelSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val quickThemes = listOf(
                            Triple("Monokrom", "#F4F4F5", "#18181B" to "#09090B"),
                            Triple("Ocean", "#EFF6FF", "#0284C7" to "#0F172A"),
                            Triple("Forest", "#ECFDF5", "#16A34A" to "#064E3B"),
                            Triple("Krem", "#FEFCE8", "#D97706" to "#451A03"),
                            Triple("Midnight", "#0B1A3B", "#38BDF8" to "#F8FAFC")
                        )
                        items(quickThemes) { (label, bg, accTxt) ->
                            FilterChip(
                                selected = bgHexInput.equals(bg, true) && accentHexInput.equals(accTxt.first, true),
                                onClick = {
                                    bgHexInput = bg
                                    accentHexInput = accTxt.first
                                    textHexInput = accTxt.second
                                    onSaveCustomColors(bg, accTxt.first, accTxt.second)
                                },
                                label = { Text(label) }
                            )
                        }
                    }

                    Text("Warna Background:", style = MaterialTheme.typography.labelSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(bgPresets) { hex ->
                            val c = parseHexColorOrNull(hex) ?: Color.White
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(c)
                                    .border(
                                        BorderStroke(
                                            width = if (bgHexInput.equals(hex, true)) 3.dp else 1.dp,
                                            color = if (bgHexInput.equals(hex, true)) MaterialTheme.colorScheme.primary else Color.Gray
                                        ),
                                        CircleShape
                                    )
                                    .clickable {
                                        bgHexInput = hex
                                        onSaveCustomColors(hex, accentHexInput, textHexInput)
                                    }
                            )
                        }
                    }

                    Text("Warna Tombol / Aksen:", style = MaterialTheme.typography.labelSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(accentPresets) { hex ->
                            val c = parseHexColorOrNull(hex) ?: Color.Black
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(c)
                                    .border(
                                        BorderStroke(
                                            width = if (accentHexInput.equals(hex, true)) 3.dp else 1.dp,
                                            color = if (accentHexInput.equals(hex, true)) MaterialTheme.colorScheme.onSurface else Color.Gray
                                        ),
                                        CircleShape
                                    )
                                    .clickable {
                                        accentHexInput = hex
                                        onSaveCustomColors(bgHexInput, hex, textHexInput)
                                    }
                            )
                        }
                    }

                    Text("Warna Font / Teks:", style = MaterialTheme.typography.labelSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(textPresets) { hex ->
                            val c = parseHexColorOrNull(hex) ?: Color.Black
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(c)
                                    .border(
                                        BorderStroke(
                                            width = if (textHexInput.equals(hex, true)) 3.dp else 1.dp,
                                            color = if (textHexInput.equals(hex, true)) MaterialTheme.colorScheme.primary else Color.Gray
                                        ),
                                        CircleShape
                                    )
                                    .clickable {
                                        textHexInput = hex
                                        onSaveCustomColors(bgHexInput, accentHexInput, hex)
                                    }
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = bgHexInput,
                            onValueChange = { bgHexInput = it },
                            label = { Text("HEX BG") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = accentHexInput,
                            onValueChange = { accentHexInput = it },
                            label = { Text("HEX Aksen") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = textHexInput,
                            onValueChange = { textHexInput = it },
                            label = { Text("HEX Font") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onSaveCustomColors(bgHexInput, accentHexInput, textHexInput) }) {
                            Text(strings.apply)
                        }
                        TextButton(onClick = {
                            bgHexInput = ""
                            accentHexInput = ""
                            textHexInput = ""
                            onSaveCustomColors("", "", "")
                        }) {
                            Text(strings.resetColors)
                        }
                    }

                    if (user?.googleLinked == true) {
                        Text(
                            "${strings.connectedGoogle}: ${user.email}",
                            color = Color(0xFF16A34A),
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else {
                        OutlinedButton(onClick = onLinkGoogle, modifier = Modifier.fillMaxWidth()) {
                            Text(strings.linkGoogle)
                        }
                    }
                    Button(
                        onClick = { showLogoutConfirm = true },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(strings.logoutBtn)
                    }
                }
            }
        }

        item {
            Text(strings.monthlyHistory, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }

        if (history.isEmpty()) {
            item { Text(strings.emptyHistory) }
        } else {
            items(history, key = { it.month }) { item ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(item.month, fontWeight = FontWeight.Bold)
                            Text(formatRupiah(item.endingBalance), fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${strings.income}: ${formatRupiah(item.totalIncome)}", color = Color(0xFF16A34A), style = MaterialTheme.typography.bodySmall)
                            Text("${strings.expense}: ${formatRupiah(item.totalExpense)}", color = Color(0xFFDC2626), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }

    if (showSaveProfileConfirm) {
        AlertDialog(
            onDismissRequest = { showSaveProfileConfirm = false },
            title = { Text("Simpan Perubahan Akun") },
            text = { Text("Apakah Anda yakin ingin menyimpan perubahan profil akun ini?") },
            confirmButton = {
                Button(onClick = {
                    showSaveProfileConfirm = false
                    onUpdateProfile(nameInput, pickedPhotoUri)
                }) { Text("Ya, Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveProfileConfirm = false }) { Text(strings.cancel) }
            }
        )
    }

    if (showLogoutConfirm) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirm = false },
            title = { Text("Konfirmasi Keluar") },
            text = { Text("Apakah Anda yakin ingin log out dari akun ini?") },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutConfirm = false
                        onLogout()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Ya, Keluar") }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutConfirm = false }) { Text(strings.cancel) }
            }
        )
    }
}
