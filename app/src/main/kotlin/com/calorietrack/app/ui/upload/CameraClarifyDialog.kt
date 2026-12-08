package com.calorietrack.app.ui.upload

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.calorietrack.app.data.CalorieAppRepository
import com.calorietrack.app.model.FoodItem
import com.calorietrack.app.model.LogSource
import com.calorietrack.app.model.LoggedMealEntry
import com.calorietrack.app.model.MealSlot
import com.calorietrack.app.model.PortionUnit
import com.calorietrack.app.nutrition.FoodCandidate
import com.calorietrack.app.nutrition.FoodDatabase
import com.calorietrack.app.nutrition.FoodVisionClassifier
import com.calorietrack.app.nutrition.FreeNutritionAiService
import com.calorietrack.app.nutrition.GoogleLensHelper
import com.calorietrack.app.nutrition.VoiceFoodParser
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CameraClarifyDialog(
    initialFood: FoodItem? = null,
    initialQueryText: String? = null,
    initialImageUri: Uri? = null,
    onDismiss: () -> Unit,
    onConfirmLog: (LoggedMealEntry) -> Unit,
    repository: CalorieAppRepository = CalorieAppRepository.instance
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val clipboardManager = LocalClipboardManager.current
    val coroutineScope = rememberCoroutineScope()

    var capturedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var currentPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var autoOpenGoogleLens by remember { mutableStateOf(true) }

    var selectedFood by remember { mutableStateOf(initialFood ?: FoodDatabase.findById("rice_cooked_white")!!) }
    var selectedUnit by remember { mutableStateOf(selectedFood.defaultServingUnit) }
    var quantity by remember { mutableFloatStateOf(selectedFood.defaultServingQuantity) }
    var selectedMealSlot by remember { mutableStateOf(MealSlot.LUNCH) }

    // AI & Google Lens status
    var isAnalyzing by remember { mutableStateOf(false) }
    var isFetchingNutrition by remember { mutableStateOf(false) }
    var nutritionSourceBadge by remember { mutableStateOf("Local Food DB") }
    var topCandidates by remember { mutableStateOf<List<FoodCandidate>>(emptyList()) }
    var detectionMessage by remember { mutableStateOf<String?>(null) }
    var openedGoogleLens by remember { mutableStateOf(false) }

    val relatedFoods = remember(selectedFood) {
        FoodDatabase.getRelatedFoods(selectedFood)
    }

    // Manual typing & voice input states
    var manualInputMode by remember { mutableStateOf<String?>(null) } // "text" or null
    var manualTypedText by remember { mutableStateOf("") }

    // Food Search picker dialog state
    var showFoodSearchDialog by remember { mutableStateOf(false) }

    fun resolveFoodWithFreeAi(rawQuery: String, sourcePrefix: String = "AI") {
        val cleaned = FreeNutritionAiService.cleanGoogleLensText(rawQuery)
        if (cleaned.isBlank()) return

        coroutineScope.launch {
            isFetchingNutrition = true
            detectionMessage = "$sourcePrefix: Fetching calories & micronutrients for \"$cleaned\"..."

            // Handle quantities like "2 bowls of Rajma" or "150g Poha" if spoken/typed
            val parsedVoice = VoiceFoodParser.parse(rawQuery).firstOrNull()
            val lookupName = parsedVoice?.foodItem?.name ?: cleaned

            val result = FreeNutritionAiService.resolveFoodWithMicronutrients(lookupName, repository)
            selectedFood = result.foodItem
            selectedUnit = parsedVoice?.unit ?: result.foodItem.defaultServingUnit
            quantity = parsedVoice?.quantity ?: result.foodItem.defaultServingQuantity
            nutritionSourceBadge = result.sourceLabel
            detectionMessage = "$sourcePrefix identified: ${result.foodItem.name} (${result.sourceLabel})"
            isFetchingNutrition = false
        }
    }

    // Speech Recognizer Launcher for Voice input
    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                manualInputMode = null
                resolveFoodWithFreeAi(spoken, sourcePrefix = "Voice AI")
            }
        }
    }

    fun launchSpeechInput() {
        try {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Say the food from Google Lens (e.g. 1 bowl of Paneer Curry)")
            }
            speechLauncher.launch(intent)
        } catch (e: Exception) {
            Toast.makeText(context, "Voice input not supported on this device", Toast.LENGTH_SHORT).show()
        }
    }

    fun applyManualFoodName(name: String) {
        if (name.isBlank()) return
        manualTypedText = ""
        manualInputMode = null
        focusManager.clearFocus()
        resolveFoodWithFreeAi(name, sourcePrefix = "Google Lens / Input")
    }

    fun pasteFromGoogleLens() {
        val clipText = clipboardManager.getText()?.text?.trim()
        if (clipText.isNullOrBlank()) {
            Toast.makeText(
                context,
                "Copy the dish name inside Google Lens first, or tap Write / Speak / Share to CalorieTrack.",
                Toast.LENGTH_SHORT
            ).show()
        } else {
            applyManualFoodName(clipText)
        }
    }

    fun openPhotoInGoogleLens(bitmap: Bitmap) {
        val uri = GoogleLensHelper.saveBitmapForLens(context, bitmap)
        if (uri != null) {
            val launched = GoogleLensHelper.launchGoogleLensWithPhoto(context, uri)
            if (launched) {
                openedGoogleLens = true
                detectionMessage = "Opened in Google Lens! Tap Share -> CalorieTrack or copy dish name & return."
            }
        }
    }

    fun runFoodRecognition(bitmap: Bitmap, triggerLensIfEnabled: Boolean = false) {
        isAnalyzing = true
        detectionMessage = "Running free on-device Vision + OCR AI..."

        val shareUri = GoogleLensHelper.saveBitmapForLens(context, bitmap)

        try {
            val inputImage = InputImage.fromBitmap(bitmap, 0)
            val labeler = ImageLabeling.getClient(ImageLabelerOptions.DEFAULT_OPTIONS)
            val textRecognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

            // 1. Run OCR first/in-parallel to catch Nutrition Labels or Google Lens screenshots
            textRecognizer.process(inputImage)
                .addOnSuccessListener { visionText ->
                    val ocrFood = FreeNutritionAiService.extractFoodOrLabelFromOcr(visionText.text)
                    if (ocrFood != null) {
                        selectedFood = ocrFood
                        selectedUnit = ocrFood.defaultServingUnit
                        quantity = ocrFood.defaultServingQuantity
                        nutritionSourceBadge = if (ocrFood.category == "OCR Nutrition Label") "OCR Label Scan" else "OCR Match"
                        detectionMessage = "OCR detected: ${ocrFood.name}! Adjust serving below."
                        isAnalyzing = false
                        return@addOnSuccessListener
                    }

                    // 2. Otherwise run ML Kit Image Labeling + Color/Texture Classifier
                    labeler.process(inputImage)
                        .addOnSuccessListener { labels ->
                            val labelPairs = labels.map { it.text to it.confidence }
                            val result = FoodVisionClassifier.classifyImage(bitmap, labelPairs)
                            selectedFood = result.bestMatch
                            selectedUnit = result.bestMatch.defaultServingUnit
                            quantity = result.bestMatch.defaultServingQuantity
                            topCandidates = result.candidates
                            nutritionSourceBadge = "Free Vision AI"
                            detectionMessage = if (triggerLensIfEnabled && autoOpenGoogleLens) {
                                "Google Lens opened! You can also Share back, Paste, Write, or Speak the dish."
                            } else {
                                "AI suggested: ${result.bestMatch.name} (${(result.confidence * 100).toInt()}% match)"
                            }
                            isAnalyzing = false
                        }
                        .addOnFailureListener {
                            val result = FoodVisionClassifier.classifyImage(bitmap, emptyList())
                            selectedFood = result.bestMatch
                            selectedUnit = result.bestMatch.defaultServingUnit
                            quantity = result.bestMatch.defaultServingQuantity
                            topCandidates = result.candidates
                            nutritionSourceBadge = "Color Vision AI"
                            detectionMessage = "Suggested: ${result.bestMatch.name}. Use Google Lens for exact dish."
                            isAnalyzing = false
                        }
                }
                .addOnFailureListener {
                    val result = FoodVisionClassifier.classifyImage(bitmap, emptyList())
                    selectedFood = result.bestMatch
                    selectedUnit = result.bestMatch.defaultServingUnit
                    quantity = result.bestMatch.defaultServingQuantity
                    topCandidates = result.candidates
                    isAnalyzing = false
                }
        } catch (e: Exception) {
            val result = FoodVisionClassifier.classifyImage(bitmap, emptyList())
            selectedFood = result.bestMatch
            selectedUnit = result.bestMatch.defaultServingUnit
            quantity = result.bestMatch.defaultServingQuantity
            topCandidates = result.candidates
            isAnalyzing = false
        }

        if (triggerLensIfEnabled && autoOpenGoogleLens && shareUri != null) {
            val launched = GoogleLensHelper.launchGoogleLensWithPhoto(context, shareUri)
            if (launched) {
                openedGoogleLens = true
            }
        }
    }

    // Handle incoming shared text or image from Google Lens!
    LaunchedEffect(initialQueryText) {
        if (!initialQueryText.isNullOrBlank()) {
            openedGoogleLens = true
            resolveFoodWithFreeAi(initialQueryText, sourcePrefix = "Google Lens")
        }
    }

    LaunchedEffect(initialImageUri) {
        if (initialImageUri != null) {
            val uprightBitmap = FoodVisionClassifier.decodeUprightBitmap(context, initialImageUri)
            if (uprightBitmap != null) {
                capturedBitmap = uprightBitmap
                runFoodRecognition(uprightBitmap, triggerLensIfEnabled = false)
            }
        }
    }

    fun createTempPictureUri(ctx: Context): Uri {
        val tempFile = File.createTempFile("food_snap_", ".jpg", ctx.cacheDir).apply {
            createNewFile()
            deleteOnExit()
        }
        return FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", tempFile)
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && currentPhotoUri != null) {
            val uprightBitmap = FoodVisionClassifier.decodeUprightBitmap(context, currentPhotoUri!!)
            if (uprightBitmap != null) {
                capturedBitmap = uprightBitmap
                runFoodRecognition(uprightBitmap, triggerLensIfEnabled = true)
            } else {
                Toast.makeText(context, "Could not load captured photo", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val takePreviewLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            capturedBitmap = bitmap
            runFoodRecognition(bitmap, triggerLensIfEnabled = true)
        }
    }

    fun launchCamera() {
        try {
            val uri = createTempPictureUri(context)
            currentPhotoUri = uri
            takePictureLauncher.launch(uri)
        } catch (e: Exception) {
            takePreviewLauncher.launch(null)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            launchCamera()
        } else {
            Toast.makeText(context, "Camera permission is required to snap food photos.", Toast.LENGTH_LONG).show()
        }
    }

    fun requestCameraAndLaunch() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            launchCamera()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val uprightBitmap = FoodVisionClassifier.decodeUprightBitmap(context, uri)
            if (uprightBitmap != null) {
                capturedBitmap = uprightBitmap
                runFoodRecognition(uprightBitmap, triggerLensIfEnabled = true)
            } else {
                Toast.makeText(context, "Could not load image", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val currentNutrition = selectedFood.calculateNutrition(quantity, selectedUnit)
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
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Google Lens + Free AI Scanner",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            "Identifies food, calories, macros & micronutrients",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { requestCameraAndLaunch() }) {
                        Icon(
                            Icons.Default.CameraAlt,
                            contentDescription = "Retake photo",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // Auto Google Lens Toggle Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.ImageSearch,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            "Auto-open Google Lens on photo",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = autoOpenGoogleLens,
                        onCheckedChange = { autoOpenGoogleLens = it }
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Camera View / Captured Image Box
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(165.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    if (capturedBitmap != null) {
                        Image(
                            bitmap = capturedBitmap!!.asImageBitmap(),
                            contentDescription = "Food picture",
                            modifier = Modifier.fillMaxSize()
                        )

                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                onClick = { openPhotoInGoogleLens(capturedBitmap!!) },
                                color = MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(12.dp),
                                shadowElevation = 3.dp
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.ImageSearch,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp),
                                        tint = MaterialTheme.colorScheme.onPrimary
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        "Identify with Google Lens",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }

                            Surface(
                                onClick = { requestCameraAndLaunch() },
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Retake", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Icon(
                                Icons.Default.ImageSearch,
                                contentDescription = null,
                                modifier = Modifier.size(38.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                "Snap or upload food (or Google Lens screenshot)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { requestCameraAndLaunch() },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text("Camera", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                                OutlinedButton(
                                    onClick = { galleryLauncher.launch("image/*") },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text("Gallery", fontSize = 12.sp)
                                }
                                FilledTonalButton(
                                    onClick = { GoogleLensHelper.launchGoogleLensLiveCamera(context) },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Default.CenterFocusStrong, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Lens", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    if (isAnalyzing || isFetchingNutrition) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    if (isFetchingNutrition) "Free AI computing macros & micros..." else "Analyzing photo...",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                // AI / Google Lens Status Banner
                if (detectionMessage != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = detectionMessage ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Related & Suggested Foods Chips
                val suggestedChips = remember(selectedFood, topCandidates, relatedFoods) {
                    (listOf(selectedFood) + topCandidates.map { it.food } + relatedFoods)
                        .distinctBy { it.id }
                        .take(8)
                }
                if (suggestedChips.isNotEmpty()) {
                    Text(
                        text = "Suggested & Similar Foods (tap to switch):",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.Start)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(suggestedChips) { food ->
                            val isSelected = selectedFood.id == food.id
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedFood = food
                                    selectedUnit = food.defaultServingUnit
                                    quantity = food.defaultServingQuantity
                                    nutritionSourceBadge = food.category
                                },
                                label = {
                                    Text(
                                        food.name,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                leadingIcon = if (isSelected) {
                                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                } else null
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                // Google Lens Input Bar: Write / Paste / Speak (triggers Free Nutrition AI!)
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(14.dp)
                        )
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = if (openedGoogleLens) "From Google Lens? Confirm meal for AI nutrition:" else "Enter / Speak / Paste dish name (Free Nutrition AI):",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    manualInputMode = if (manualInputMode == "text") null else "text"
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Write", fontSize = 11.sp)
                            }

                            FilledTonalButton(
                                onClick = { pasteFromGoogleLens() },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Paste", fontSize = 11.sp)
                            }

                            Button(
                                onClick = { launchSpeechInput() },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Speak", fontSize = 11.sp)
                            }
                        }

                        AnimatedVisibility(visible = manualInputMode == "text") {
                            Column(modifier = Modifier.padding(top = 10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = manualTypedText,
                                        onValueChange = { manualTypedText = it },
                                        label = { Text("Write exact meal / Google Lens name") },
                                        placeholder = { Text("e.g. Masala Dosa, Avocado Toast, Biryani") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                        keyboardActions = KeyboardActions(onDone = { applyManualFoodName(manualTypedText) })
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Button(
                                        onClick = { applyManualFoodName(manualTypedText) },
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text("Lookup")
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Active Food Header with "Search All"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selectedFood.name,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${selectedFood.caloriesPer100g.toInt()} kcal/100g • Source: $nutritionSourceBadge",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    OutlinedButton(
                        onClick = { showFoodSearchDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Search All", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Portion Clarifier Section
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(16.dp)
                        )
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "Clarify Exact Amount Taken",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            "Serving Unit:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val availableUnits = listOf(PortionUnit.BOWLS, PortionUnit.GRAMS, PortionUnit.CUPS, PortionUnit.PIECES, PortionUnit.SLICES)
                            availableUnits.forEach { unit ->
                                val isSelected = selectedUnit == unit
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        selectedUnit = unit
                                        if (unit == PortionUnit.GRAMS) {
                                            quantity = 150f
                                        } else if (quantity > 10f) {
                                            quantity = 1.0f
                                        }
                                    },
                                    label = { Text(unit.displayName.split(" ").first(), fontSize = 11.sp) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Amount Selected", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                                Text(
                                    text = if (selectedUnit == PortionUnit.GRAMS) "${quantity.roundToInt()} grams" else "$quantity ${selectedUnit.displayName}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalIconButton(
                                    onClick = {
                                        val step = if (selectedUnit == PortionUnit.GRAMS) 25f else 0.5f
                                        quantity = (quantity - step).coerceAtLeast(step)
                                    }
                                ) {
                                    Icon(Icons.Default.Remove, contentDescription = "Decrease")
                                }

                                FilledTonalIconButton(
                                    onClick = {
                                        val step = if (selectedUnit == PortionUnit.GRAMS) 25f else 0.5f
                                        quantity += step
                                    }
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "Increase")
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val presets = if (selectedUnit == PortionUnit.GRAMS) {
                                listOf(100f to "100g", 150f to "150g", 200f to "200g", 250f to "250g")
                            } else {
                                listOf(0.5f to "½", 1.0f to "1", 1.5f to "1½", 2.0f to "2")
                            }
                            presets.forEach { (presetVal, presetLabel) ->
                                OutlinedButton(
                                    onClick = { quantity = presetVal },
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(presetLabel, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // =========================================================
                // COMPLETE MACRONUTRIENTS + MICRONUTRIENTS BREAKDOWN CARD
                // =========================================================
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Calories & Macronutrients",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                "${currentNutrition.calories} kcal",
                                fontWeight = FontWeight.ExtraBold,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            NutrientBadge("Protein", "${currentNutrition.proteinGrams}g")
                            NutrientBadge("Carbs", "${currentNutrition.carbsGrams}g")
                            NutrientBadge("Fats", "${currentNutrition.fatGrams}g")
                            NutrientBadge("Weight", "${currentNutrition.weightGrams}g")
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 10.dp),
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.18f)
                        )

                        Text(
                            "Micronutrients (Vitamins & Minerals)",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            NutrientBadge("Fiber", "${currentNutrition.fiberGrams}g")
                            NutrientBadge("Sugar", "${currentNutrition.sugarGrams}g")
                            NutrientBadge("Sodium", "${currentNutrition.sodiumMg.toInt()}mg")
                            NutrientBadge("Potassium", "${currentNutrition.potassiumMg.toInt()}mg")
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            NutrientBadge("Calcium", "${currentNutrition.calciumMg.toInt()}mg")
                            NutrientBadge("Iron", "${currentNutrition.ironMg}mg")
                            NutrientBadge("Vit C", "${currentNutrition.vitaminCMg}mg")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Meal Slot Selector
                Text("Select Meal Time:", style = MaterialTheme.typography.labelSmall, modifier = Modifier.align(Alignment.Start))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MealSlot.values().forEach { slot ->
                        val isSelected = selectedMealSlot == slot
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedMealSlot = slot },
                            label = { Text(slot.displayName.split(" ").first(), fontSize = 11.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Confirm & Log Button
                Button(
                    onClick = {
                        val entry = LoggedMealEntry(
                            id = UUID.randomUUID().toString(),
                            foodName = selectedFood.name,
                            mealSlot = selectedMealSlot,
                            quantity = quantity,
                            unit = selectedUnit,
                            calories = currentNutrition.calories,
                            proteinGrams = currentNutrition.proteinGrams,
                            carbsGrams = currentNutrition.carbsGrams,
                            fatGrams = currentNutrition.fatGrams,
                            fiberGrams = currentNutrition.fiberGrams,
                            sugarGrams = currentNutrition.sugarGrams,
                            sodiumMg = currentNutrition.sodiumMg,
                            potassiumMg = currentNutrition.potassiumMg,
                            calciumMg = currentNutrition.calciumMg,
                            ironMg = currentNutrition.ironMg,
                            vitaminCMg = currentNutrition.vitaminCMg,
                            source = LogSource.CAMERA_AI,
                            notes = "Source: $nutritionSourceBadge"
                        )
                        onConfirmLog(entry)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "Confirm & Log ${currentNutrition.calories} kcal",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }
        }
    }

    if (showFoodSearchDialog) {
        FoodSearchAndSelectionDialog(
            onDismiss = { showFoodSearchDialog = false },
            onFoodSelected = { food ->
                selectedFood = food
                selectedUnit = food.defaultServingUnit
                quantity = food.defaultServingQuantity
                nutritionSourceBadge = food.category
                showFoodSearchDialog = false
            },
            onLookupOnline = { customQuery ->
                showFoodSearchDialog = false
                resolveFoodWithFreeAi(customQuery, sourcePrefix = "Free Nutrition AI")
            }
        )
    }
}

@Composable
private fun NutrientBadge(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f))
    }
}

@Composable
private fun FoodSearchAndSelectionDialog(
    onDismiss: () -> Unit,
    onFoodSelected: (FoodItem) -> Unit,
    onLookupOnline: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val searchResults = remember(searchQuery) {
        FoodDatabase.search(searchQuery)
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.82f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Select / Search Food", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search any dish e.g. Dosa, Poha, Chicken...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                if (searchQuery.trim().length >= 2) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { onLookupOnline(searchQuery.trim()) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Ask Free Nutrition AI for \"${searchQuery.trim()}\"", fontSize = 12.sp)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    "${searchResults.size} local foods matching:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(8.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(searchResults) { food ->
                        Card(
                            onClick = { onFoodSelected(food) },
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(food.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        "${food.category} • ${food.caloriesPer100g.toInt()} kcal/100g",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        "${food.caloriesPer100g.toInt()} kcal",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
