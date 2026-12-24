package com.keuangan.bulanan.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Matrix
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.keuangan.bulanan.BuildConfig
import com.keuangan.bulanan.data.model.UserDto
import com.keuangan.bulanan.ui.theme.AppStrings
import com.keuangan.bulanan.ui.theme.parseHexColorOrNull
import java.io.File
import java.io.FileOutputStream

@Composable
fun SettingsScreen(
    user: UserDto?,
    strings: AppStrings,
    currentLang: String,
    themeMode: String,
    customBgHex: String,
    customAccentHex: String,
    customTextHex: String,
    fontSizeKey: String,
    fontFamilyKey: String,
    hasAppPin: Boolean,
    onThemeChange: (String) -> Unit,
    onLanguageChange: (String) -> Unit,
    onSaveCustomColors: (String, String, String) -> Unit,
    onSaveFontSettings: (String, String) -> Unit,
    onSetAppPin: (String) -> Unit,
    onDisableAppPin: () -> Unit,
    onUpdateProfile: (String, Uri?) -> Unit,
    onCheckUpdate: () -> Unit,
    onLinkGoogle: () -> Unit,
    onLogout: () -> Unit
) {
    var nameInput by remember(user?.name) { mutableStateOf(user?.name ?: "") }
    var pickedPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var bgHexInput by remember(customBgHex) { mutableStateOf(customBgHex) }
    var accentHexInput by remember(customAccentHex) { mutableStateOf(customAccentHex) }
    var textHexInput by remember(customTextHex) { mutableStateOf(customTextHex) }

    var showAccountSection by remember { mutableStateOf(true) }
    var showAppearanceSection by remember { mutableStateOf(false) }
    var showAdvancedColors by remember { mutableStateOf(false) }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showSaveProfileConfirm by remember { mutableStateOf(false) }
    var showLogoutConfirm by remember { mutableStateOf(false) }
    var showSetPinDialog by remember { mutableStateOf(false) }
    var pendingCropBitmap by remember { mutableStateOf<Bitmap?>(null) }
    val context = LocalContext.current

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            }.getOrNull()?.let { bmp ->
                pendingCropBitmap = bmp
            }
        }
    }

    val avatarBitmap = remember(user?.avatarUrl) {
        val path = user?.avatarUrl.orEmpty()
        if (path.isNotBlank() && File(path).exists()) {
            runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull()
        } else null
    }

    val bgPresets = listOf("#F4F4F5", "#FFFFFF", "#E0F2FE", "#E7F3E8", "#FCE7F3", "#F3E8FF", "#EFEBE9", "#09090B", "#18181B", "#0B1A3B", "#FEFCE8")
    val accentPresets = listOf("#18181B", "#F4F4F5", "#38BDF8", "#65A30D", "#DB2777", "#9333EA", "#795548", "#2563EB", "#0284C7", "#16A34A", "#D97706", "#DC2626")
    val textPresets = listOf("#09090B", "#334155", "#1A2E05", "#500724", "#3B0764", "#3E2723", "#FAFAFA", "#0284C7", "#166534")

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Pengaturan Akun & Foto Profil (Bisa Dibuka / Tutup)
        item {
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showAccountSection = !showAccountSection },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape),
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
                                Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(26.dp))
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${strings.accountSettings} (${user?.name ?: "User"})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = user?.email ?: "-",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            if (showAccountSection) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = null
                        )
                    }

                    if (showAccountSection) {
                        HorizontalDivider()
                        if (user?.googleLinked == true) {
                            Text(
                                "${strings.connectedGoogle}: ${user.email}",
                                color = Color(0xFF16A34A),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { showEditProfileDialog = true },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.changeName, style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = { imagePicker.launch("image/*") },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(strings.changePhoto, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            if (user?.googleLinked != true) {
                                OutlinedButton(
                                    onClick = onLinkGoogle,
                                    modifier = Modifier.weight(1f)
                                ) { Text(strings.linkGoogle, style = MaterialTheme.typography.labelMedium) }
                            }
                            Button(
                                onClick = { showLogoutConfirm = true },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier.weight(1f)
                            ) { Text(strings.logoutBtn, style = MaterialTheme.typography.labelMedium) }
                        }
                    }
                }
            }
        }

        // 2. Pengaturan Tampilan & Tema (Bisa Dibuka / Tutup)
        item {
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showAppearanceSection = !showAppearanceSection },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Palette, contentDescription = null, modifier = Modifier.size(20.dp))
                            Text(strings.appearanceSettings, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        Icon(
                            if (showAppearanceSection) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = null
                        )
                    }

                    if (showAppearanceSection) {
                        HorizontalDivider()
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("system" to strings.systemTheme, "light" to strings.lightTheme, "dark" to strings.darkTheme).forEach { (mode, label) ->
                                FilterChip(
                                    selected = themeMode == mode,
                                    onClick = { onThemeChange(mode) },
                                    label = { Text(label) }
                                )
                            }
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            val quickThemes = listOf(
                                Triple("Monokrom", "#F4F4F5", "#18181B" to "#09090B"),
                                Triple("Biru Pastel", "#E0F2FE", "#0284C7" to "#0F172A"),
                                Triple("Matcha", "#E7F3E8", "#4D7C0F" to "#1A2E05"),
                                Triple("Pink Pastel", "#FCE7F3", "#DB2777" to "#500724"),
                                Triple("Ungu Pastel", "#F3E8FF", "#9333EA" to "#3B0764"),
                                Triple("Coklat", "#EFEBE9", "#795548" to "#3E2723"),
                                Triple("Ocean", "#EFF6FF", "#2563EB" to "#0F172A"),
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

                        Text(strings.fontSizeLabel, style = MaterialTheme.typography.labelSmall)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            val sizeOpts = listOf("small" to "Kecil / S", "normal" to "Normal", "large" to "Besar / L", "xlarge" to "XL")
                            items(sizeOpts) { (key, label) ->
                                FilterChip(
                                    selected = fontSizeKey == key,
                                    onClick = { onSaveFontSettings(key, fontFamilyKey) },
                                    label = { Text(label) }
                                )
                            }
                        }

                        Text(strings.fontStyleLabel, style = MaterialTheme.typography.labelSmall)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            val familyOpts = listOf(
                                "default" to "Default",
                                "arial" to "Arial",
                                "aptos" to "Aptos",
                                "sans" to "Sans Serif",
                                "serif" to "Serif",
                                "mono" to "Monospace"
                            )
                            items(familyOpts) { (key, label) ->
                                FilterChip(
                                    selected = fontFamilyKey == key,
                                    onClick = { onSaveFontSettings(fontSizeKey, key) },
                                    label = { Text(label) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showAdvancedColors = !showAdvancedColors }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(strings.customColors, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            Icon(
                                if (showAdvancedColors) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                contentDescription = null
                            )
                        }

                        if (showAdvancedColors) {
                            Text(strings.bgColorLabel, style = MaterialTheme.typography.labelSmall)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(bgPresets) { hex ->
                                    SettingsColorDot(hex, bgHexInput.equals(hex, true)) {
                                        bgHexInput = hex
                                        onSaveCustomColors(hex, accentHexInput, textHexInput)
                                    }
                                }
                            }
                            Text(strings.accentColorLabel, style = MaterialTheme.typography.labelSmall)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(accentPresets) { hex ->
                                    SettingsColorDot(hex, accentHexInput.equals(hex, true)) {
                                        accentHexInput = hex
                                        onSaveCustomColors(bgHexInput, hex, textHexInput)
                                    }
                                }
                            }
                            Text(strings.textColorLabel, style = MaterialTheme.typography.labelSmall)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(textPresets) { hex ->
                                    SettingsColorDot(hex, textHexInput.equals(hex, true)) {
                                        textHexInput = hex
                                        onSaveCustomColors(bgHexInput, accentHexInput, hex)
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(value = bgHexInput, onValueChange = { bgHexInput = it }, label = { Text("BG") }, singleLine = true, modifier = Modifier.weight(1f))
                                OutlinedTextField(value = accentHexInput, onValueChange = { accentHexInput = it }, label = { Text("Aksen") }, singleLine = true, modifier = Modifier.weight(1f))
                                OutlinedTextField(value = textHexInput, onValueChange = { textHexInput = it }, label = { Text("Font") }, singleLine = true, modifier = Modifier.weight(1f))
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
                        }
                    }
                }
            }
        }

        // 3. Keamanan & PIN Aplikasi
        item {
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text(strings.securityPinTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = if (hasAppPin) strings.pinActiveStatus else strings.pinInactiveStatus,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (hasAppPin) Color(0xFF16A34A) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { showSetPinDialog = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(strings.setChangePinBtn, style = MaterialTheme.typography.labelMedium)
                        }
                        if (hasAppPin) {
                            OutlinedButton(
                                onClick = onDisableAppPin,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(strings.disablePinBtn, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }

        // 4. Pilihan Bahasa (Dipisah)
        item {
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Language, contentDescription = null, modifier = Modifier.size(20.dp))
                        Text(strings.languageLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
                }
            }
        }

        // 4. Cek Update Aplikasi
        item {
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Default.SystemUpdate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text(strings.checkUpdateBtn, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("Finansialku v${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Button(onClick = onCheckUpdate) {
                        Text(strings.checkBtn)
                    }
                }
            }
        }
    }

    if (showEditProfileDialog) {
        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            title = { Text(strings.changeName) },
            text = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text(strings.accountNameLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    showEditProfileDialog = false
                    showSaveProfileConfirm = true
                }) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfileDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    if (showSaveProfileConfirm) {
        AlertDialog(
            onDismissRequest = { showSaveProfileConfirm = false },
            title = { Text(strings.saveProfileTitle) },
            text = { Text(strings.saveProfileMessage) },
            confirmButton = {
                Button(onClick = {
                    showSaveProfileConfirm = false
                    onUpdateProfile(nameInput, pickedPhotoUri)
                }) { Text(strings.yesSave) }
            },
            dismissButton = {
                TextButton(onClick = { showSaveProfileConfirm = false }) { Text(strings.cancel) }
            }
        )
    }

    if (showLogoutConfirm) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirm = false },
            title = { Text(strings.logoutConfirmTitle) },
            text = { Text(strings.logoutConfirmMessage) },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutConfirm = false
                        onLogout()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text(strings.yesLogout) }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutConfirm = false }) { Text(strings.cancel) }
            }
        )
    }

    if (showSetPinDialog) {
        var newPin by remember { mutableStateOf("") }
        var confirmPin by remember { mutableStateOf("") }
        var pinError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showSetPinDialog = false },
            title = { Text(strings.setChangePinBtn) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newPin,
                        onValueChange = { input ->
                            newPin = input.filter(Char::isDigit).take(6)
                            pinError = null
                        },
                        label = { Text(strings.enterNewPinLabel) },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = confirmPin,
                        onValueChange = { input ->
                            confirmPin = input.filter(Char::isDigit).take(6)
                            pinError = null
                        },
                        label = { Text(strings.confirmPinLabel) },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (!pinError.isNullOrBlank()) {
                        Text(pinError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    when {
                        newPin.length !in 4..6 -> pinError = strings.pinLengthError
                        newPin != confirmPin -> pinError = strings.pinMismatchError
                        else -> {
                            onSetAppPin(newPin)
                            showSetPinDialog = false
                        }
                    }
                }) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { showSetPinDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    val cropBmp = pendingCropBitmap
    if (cropBmp != null) {
        var zoom by remember(cropBmp) { mutableFloatStateOf(1f) }
        var offsetX by remember(cropBmp) { mutableFloatStateOf(0f) }
        var offsetY by remember(cropBmp) { mutableFloatStateOf(0f) }
        val previewDp = 220.dp
        val previewPx = with(LocalDensity.current) { previewDp.toPx() }

        AlertDialog(
            onDismissRequest = { pendingCropBitmap = null },
            title = { Text(strings.adjustPhotoTitle) },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        strings.adjustPhotoHint,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Box(
                        modifier = Modifier
                            .size(previewDp)
                            .clip(CircleShape)
                            .background(Color.Black)
                            .border(3.dp, MaterialTheme.colorScheme.primary, CircleShape)
                            .pointerInput(cropBmp) {
                                detectTransformGestures { _, pan, gestureZoom, _ ->
                                    zoom = (zoom * gestureZoom).coerceIn(0.5f, 4.0f)
                                    val maxOffset = previewPx * 0.9f
                                    offsetX = (offsetX + pan.x).coerceIn(-maxOffset, maxOffset)
                                    offsetY = (offsetY + pan.y).coerceIn(-maxOffset, maxOffset)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = cropBmp.asImageBitmap(),
                            contentDescription = "Preview Crop",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer(
                                    scaleX = zoom,
                                    scaleY = zoom,
                                    translationX = offsetX,
                                    translationY = offsetY
                                )
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Zoom: ${"%.2f".format(zoom)}x", style = MaterialTheme.typography.labelMedium)
                        TextButton(onClick = {
                            zoom = 1f
                            offsetX = 0f
                            offsetY = 0f
                        }) { Text(strings.resetPositionBtn) }
                    }
                    Slider(
                        value = zoom,
                        onValueChange = { zoom = it },
                        valueRange = 0.5f..4.0f,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val outSize = 512
                    val resultBmp = Bitmap.createBitmap(outSize, outSize, Bitmap.Config.ARGB_8888)
                    val cvs = AndroidCanvas(resultBmp)
                    cvs.drawColor(android.graphics.Color.BLACK)
                    val fitScale = kotlin.math.min(outSize.toFloat() / cropBmp.width, outSize.toFloat() / cropBmp.height)
                    val totalScale = fitScale * zoom
                    val ratio = outSize.toFloat() / previewPx.coerceAtLeast(1f)
                    val matrix = Matrix().apply {
                        postTranslate(-cropBmp.width / 2f, -cropBmp.height / 2f)
                        postScale(totalScale, totalScale)
                        postTranslate(outSize / 2f + offsetX * ratio, outSize / 2f + offsetY * ratio)
                    }
                    cvs.drawBitmap(cropBmp, matrix, android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG))
                    val tmpFile = File(context.cacheDir, "cropped_avatar_${System.currentTimeMillis()}.jpg")
                    FileOutputStream(tmpFile).use { out ->
                        resultBmp.compress(Bitmap.CompressFormat.JPEG, 92, out)
                    }
                    val croppedUri = Uri.fromFile(tmpFile)
                    pickedPhotoUri = croppedUri
                    pendingCropBitmap = null
                    onUpdateProfile(nameInput.ifBlank { user?.name ?: strings.userFallback }, croppedUri)
                }) { Text(strings.usePhotoBtn) }
            },
            dismissButton = {
                TextButton(onClick = { pendingCropBitmap = null }) { Text(strings.cancel) }
            }
        )
    }
}

@Composable
private fun SettingsColorDot(hex: String, selected: Boolean, onClick: () -> Unit) {
    val c = parseHexColorOrNull(hex) ?: Color.White
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(c)
            .border(
                BorderStroke(
                    width = if (selected) 3.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else Color.Gray
                ),
                CircleShape
            )
            .clickable(onClick = onClick)
    )
}
