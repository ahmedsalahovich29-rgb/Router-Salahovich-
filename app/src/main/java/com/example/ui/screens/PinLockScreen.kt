package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.i18n.LocalAppStrings
import com.example.core.security.KeystoreCrypto
import com.example.ui.theme.CyanAccent

@Composable
fun PinLockScreen(
    expectedHash: String,
    onUnlocked: () -> Unit
) {
    val strings = LocalAppStrings.current
    var entered by remember { mutableStateOf("") }
    var wrongError by remember { mutableStateOf(false) }

    fun pushDigit(digit: String) {
        if (entered.length >= 4) return
        wrongError = false
        entered += digit
        if (entered.length == 4) {
            if (KeystoreCrypto.hashPin(entered) == expectedHash) {
                onUnlocked()
            } else {
                wrongError = true
                entered = ""
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier.padding(24.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = CyanAccent,
                modifier = Modifier.size(48.dp)
            )
            Text(strings.enterPinPrompt, style = MaterialTheme.typography.titleLarge)

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                repeat(4) { idx ->
                    val filled = idx < entered.length
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(
                                if (filled) CyanAccent
                                else MaterialTheme.colorScheme.outline
                            )
                    )
                }
            }

            if (wrongError) {
                Text(strings.wrongPinMsg, color = MaterialTheme.colorScheme.error)
            }

            Spacer(Modifier.height(8.dp))
            val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"))
            rows.forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    row.forEach { d ->
                        Surface(
                            onClick = { pushDigit(d) },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.size(68.dp).testTag("pin_key_$d")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(d, style = MaterialTheme.typography.headlineSmall)
                            }
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.size(68.dp))
                Surface(
                    onClick = { pushDigit("0") },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.size(68.dp).testTag("pin_key_0")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("0", style = MaterialTheme.typography.headlineSmall)
                    }
                }
                IconButton(
                    onClick = { if (entered.isNotEmpty()) entered = entered.dropLast(1) },
                    modifier = Modifier.size(68.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = "Backspace")
                }
            }
        }
    }
}
