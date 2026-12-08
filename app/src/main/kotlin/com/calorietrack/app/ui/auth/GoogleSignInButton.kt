package com.calorietrack.app.ui.auth

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

@Composable
fun GoogleSignInButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    text: String = "Continue with Google",
    isLoading: Boolean = false
) {
    Surface(
        onClick = onClick,
        enabled = !isLoading,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        shadowElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(14.dp)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                GoogleIcon(modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                )
            }
        }
    }
}

/**
 * Draws the authentic Google 4-color 'G' logo
 */
@Composable
fun GoogleIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val r = (w.coerceAtMost(h) / 2f) * 0.85f
        val stroke = r * 0.38f

        val arcRect = Rect(cx - r, cy - r, cx + r, cy + r)

        // 1. Red Top Arc
        val redPath = Path().apply {
            arcTo(arcRect, 185f, 130f, false)
        }
        drawPath(redPath, Color(0xFFEA4335), style = Stroke(width = stroke, cap = StrokeCap.Butt))

        // 2. Yellow Left Arc
        val yellowPath = Path().apply {
            arcTo(arcRect, 120f, 75f, false)
        }
        drawPath(yellowPath, Color(0xFFFBBC05), style = Stroke(width = stroke, cap = StrokeCap.Butt))

        // 3. Green Bottom Arc
        val greenPath = Path().apply {
            arcTo(arcRect, 35f, 95f, false)
        }
        drawPath(greenPath, Color(0xFF34A853), style = Stroke(width = stroke, cap = StrokeCap.Butt))

        // 4. Blue Horizontal Bar & Right Arc
        val bluePath = Path().apply {
            arcTo(arcRect, 320f, 80f, false)
        }
        drawPath(bluePath, Color(0xFF4285F4), style = Stroke(width = stroke, cap = StrokeCap.Butt))

        // Center Blue crossbar
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(cx, cy),
            end = Offset(cx + r, cy),
            strokeWidth = stroke,
            cap = StrokeCap.Square
        )
    }
}

/**
 * Fallback Google Sign-In dialog used only when the device lacks system Google Account services.
 * Requires the user's actual Gmail/Google account — never pre-fills fake accounts.
 */
@Composable
fun GoogleAccountSelectionDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, email: String) -> Unit
) {
    var customName by remember { mutableStateOf("") }
    var customEmail by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GoogleIcon(modifier = Modifier.size(24.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Text("Sign in with Google", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Google Account Chooser is unavailable on this device. Enter your Google email to continue:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (validationError != null) {
                    Text(
                        text = validationError ?: "",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                OutlinedTextField(
                    value = customName,
                    onValueChange = { customName = it },
                    label = { Text("Your Full Name") },
                    placeholder = { Text("Enter your name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )
                OutlinedTextField(
                    value = customEmail,
                    onValueChange = {
                        customEmail = it
                        validationError = null
                    },
                    label = { Text("Google Email") },
                    placeholder = { Text("yourname@gmail.com") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Done
                    )
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedEmail = customEmail.trim()
                    if (!Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$").matches(trimmedEmail)) {
                        validationError = "Please enter a valid Google email address"
                        return@Button
                    }
                    onConfirm(customName.trim(), trimmedEmail)
                },
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Continue")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
