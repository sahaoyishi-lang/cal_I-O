package com.calorietrack.app.ui.upload

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.health.connect.client.PermissionController
import com.calorietrack.app.health.HealthConnectAvailability
import com.calorietrack.app.health.HealthConnectManager
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun ActivityBurnDialog(
    currentBurnedKcal: Int,
    currentSteps: Int,
    onDismiss: () -> Unit,
    onSaveBurn: (caloriesKcal: Int, steps: Int, sourceLabel: String, addToExisting: Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var caloriesInput by remember { mutableStateOf(if (currentBurnedKcal > 0) currentBurnedKcal.toString() else "") }
    var stepsInput by remember { mutableStateOf(if (currentSteps > 0) currentSteps.toString() else "") }
    var sourceInput by remember { mutableStateOf("Da Fit / Walking") }
    var addToExisting by remember { mutableStateOf(false) }

    var isSyncing by remember { mutableStateOf(false) }
    var syncStatus by remember { mutableStateOf<String?>(null) }

    suspend fun performHealthSync() {
        isSyncing = true
        val res = HealthConnectManager.readTodayActivity(context)
        isSyncing = false
        res.fold(
            onSuccess = { data ->
                if (data.activeCaloriesKcal > 0 || data.steps > 0) {
                    caloriesInput = data.activeCaloriesKcal.toString()
                    stepsInput = data.steps.toString()
                    sourceInput = "Health Connect (Watch Sync)"
                    addToExisting = false
                }
                syncStatus = data.statusMessage
            },
            onFailure = { err ->
                syncStatus = err.message ?: "Could not sync with Health Connect"
            }
        )
    }

    val healthPermissionLauncher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract()
    ) { granted ->
        if (granted.containsAll(HealthConnectManager.requiredPermissions)) {
            scope.launch { performHealthSync() }
        } else {
            syncStatus = "Permission needed in Health Connect to read your steps & burned kcal."
        }
    }

    fun triggerHealthConnectSync() {
        val availability = HealthConnectManager.checkAvailability(context)
        when (availability) {
            HealthConnectAvailability.NOT_INSTALLED -> {
                syncStatus = "Health Connect isn't installed on this Android version. You can enter your Da Fit kcal directly below!"
            }
            HealthConnectAvailability.NEEDS_UPDATE -> {
                syncStatus = "Please update Health Connect from Play Store, or enter your Da Fit kcal below."
                HealthConnectManager.openHealthConnectOrPlayStore(context)
            }
            HealthConnectAvailability.AVAILABLE -> {
                scope.launch {
                    if (HealthConnectManager.hasAllPermissions(context)) {
                        performHealthSync()
                    } else {
                        healthPermissionLauncher.launch(HealthConnectManager.requiredPermissions)
                    }
                }
            }
        }
    }

    val scrollState = rememberScrollState()

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(scrollState)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.DirectionsWalk,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                "Walking & Watch Burn",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Sync Da Fit / Health App or log kcal burned",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                // Auto Sync via Health Connect Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.Watch, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        "Auto-Sync Watch / Health App",
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        "Reads Da Fit, Google Fit & Samsung Health via Health Connect",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                    )
                                }
                            }
                            Button(
                                onClick = { triggerHealthConnectSync() },
                                enabled = !isSyncing,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                if (isSyncing) {
                                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                } else {
                                    Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Sync", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        if (syncStatus != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = syncStatus ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                // Manual / Da Fit Direct Input
                Text(
                    "Or enter kcal from Da Fit / Walking:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )

                OutlinedTextField(
                    value = caloriesInput,
                    onValueChange = { if (it.all { ch -> ch.isDigit() } && it.length <= 5) caloriesInput = it },
                    label = { Text("Kilocalories Burned (kcal)") },
                    placeholder = { Text("e.g. 265") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = stepsInput,
                    onValueChange = {
                        if (it.all { ch -> ch.isDigit() } && it.length <= 6) {
                            stepsInput = it
                            val s = it.toIntOrNull()
                            if (s != null && s > 0 && caloriesInput.isBlank()) {
                                // Helper estimate (~0.04 kcal per step) only if kcal box is empty
                                caloriesInput = (s * 0.04f).roundToInt().toString()
                            }
                        }
                    },
                    label = { Text("Steps Walked (optional)") },
                    placeholder = { Text("e.g. 6500") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                // Quick Walking Presets
                Text("Quick Walking Presets:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val presets = listOf(
                        Triple("30m Walk", 140, 3500),
                        Triple("5k Steps", 200, 5000),
                        Triple("10k Steps", 400, 10000)
                    )
                    presets.forEach { (label, kcal, stp) ->
                        OutlinedButton(
                            onClick = {
                                caloriesInput = kcal.toString()
                                stepsInput = stp.toString()
                                sourceInput = label
                            },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Replace vs Add Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !addToExisting,
                        onClick = { addToExisting = false },
                        label = { Text("Set Day Total", fontSize = 11.sp) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = addToExisting,
                        onClick = { addToExisting = true },
                        label = { Text("Add Extra Walk", fontSize = 11.sp) },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Tip Card for Da Fit setup
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "Da Fit Tip: Open Da Fit -> Profile -> Google Fit / Health Connect -> Connect. Then tap 'Sync' above anytime!",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Save Button
                Button(
                    onClick = {
                        val kcal = caloriesInput.toIntOrNull() ?: 0
                        val stp = stepsInput.toIntOrNull() ?: 0
                        onSaveBurn(kcal, stp, sourceInput, addToExisting)
                        onDismiss()
                    },
                    enabled = (caloriesInput.toIntOrNull() ?: 0) > 0 || (stepsInput.toIntOrNull() ?: 0) > 0,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    val displayKcal = caloriesInput.toIntOrNull() ?: ((stepsInput.toIntOrNull() ?: 0) * 0.04f).roundToInt()
                    Text(
                        if (addToExisting) "Add +$displayKcal kcal Burned" else "Save $displayKcal kcal Burned",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
