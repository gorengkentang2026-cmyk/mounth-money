package com.keuangan.bulanan.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.keuangan.bulanan.R
import com.keuangan.bulanan.ui.theme.AppStrings

@Composable
fun PinLockScreen(
    strings: AppStrings,
    expectedPinHash: String?,
    hashPin: (String) -> String,
    onUnlocked: () -> Unit
) {
    var pinInput by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val textDark = Color(0xFF0F172A)
    val textMuted = Color(0xFF64748B)
    val accentColor = Color(0xFF059669)

    fun trySubmit(pin: String) {
        if (expectedPinHash.isNullOrBlank()) return
        if (hashPin(pin) == expectedPinHash) {
            errorMsg = null
            onUnlocked()
        } else {
            errorMsg = strings.pinWrongError
            pinInput = ""
        }
    }

    fun appendDigit(d: String) {
        if (pinInput.length >= 6) return
        errorMsg = null
        val next = pinInput + d
        pinInput = next
        if (!expectedPinHash.isNullOrBlank() && hashPin(next) == expectedPinHash) {
            onUnlocked()
        } else if (next.length == 6) {
            errorMsg = strings.pinWrongError
            pinInput = ""
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White),
        contentAlignment = Alignment.Center
    ) {
        // Watermark logo Finansialku transparan di tengah background putih
        Image(
            painter = painterResource(id = R.drawable.finansialku_logo),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(280.dp)
                .alpha(0.14f)
        )

        if (expectedPinHash == null) {
            // Menunggu DataStore siap agar tidak flash terbuka sebelum dicek
            CircularProgressIndicator(color = accentColor)
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = accentColor.copy(alpha = 0.12f),
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = strings.pinLockTitle,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = textDark,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = strings.pinLockSubtitle,
                        fontSize = 13.sp,
                        color = textMuted,
                        textAlign = TextAlign.Center
                    )
                }

                // Indikator titik PIN (maksimal 6 digit, mendukung 4-6 digit)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (i in 0 until 6) {
                        val filled = i < pinInput.length
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(if (filled) accentColor else Color.Transparent)
                                .border(
                                    width = 1.8.dp,
                                    color = if (filled) accentColor else Color(0xFFCBD5E1),
                                    shape = CircleShape
                                )
                        )
                    }
                }

                if (!errorMsg.isNullOrBlank()) {
                    Text(
                        text = errorMsg!!,
                        color = Color(0xFFDC2626),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center
                    )
                } else {
                    Spacer(modifier = Modifier.height(18.dp))
                }

                // Keypad angka 0-9
                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9")
                )

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    rows.forEach { row ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            row.forEach { digit ->
                                PinKeyButton(label = digit, textColor = textDark) {
                                    appendDigit(digit)
                                }
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Tombol hapus 1 digit
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFFF1F5F9).copy(alpha = 0.9f),
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .clickable {
                                    if (pinInput.isNotEmpty()) {
                                        pinInput = pinInput.dropLast(1)
                                    }
                                    errorMsg = null
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Backspace, contentDescription = "Backspace", tint = textDark)
                            }
                        }

                        PinKeyButton(label = "0", textColor = textDark) {
                            appendDigit("0")
                        }

                        // Tombol konfirmasi manual (untuk PIN 4 atau 5 digit)
                        Surface(
                            shape = CircleShape,
                            color = if (pinInput.length >= 4) accentColor else Color(0xFFE2E8F0),
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .clickable(enabled = pinInput.length >= 4) {
                                    trySubmit(pinInput)
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = "Unlock",
                                    tint = if (pinInput.length >= 4) Color.White else textMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PinKeyButton(
    label: String,
    textColor: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = Color(0xFFF8FAFC).copy(alpha = 0.92f),
        tonalElevation = 1.dp,
        modifier = Modifier
            .size(72.dp)
            .clip(CircleShape)
            .border(1.dp, Color(0xFFE2E8F0), CircleShape)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold,
                color = textColor
            )
        }
    }
}
