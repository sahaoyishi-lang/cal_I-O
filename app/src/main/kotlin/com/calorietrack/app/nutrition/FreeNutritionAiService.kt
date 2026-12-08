package com.calorietrack.app.nutrition

import com.calorietrack.app.data.CalorieAppRepository
import com.calorietrack.app.model.FoodItem
import com.calorietrack.app.model.PortionUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class NutritionLookupResult(
    val foodItem: FoodItem,
    val sourceLabel: String // e.g., "USDA FoodData AI", "OpenFoodFacts Live", "Local Database", "AI Estimate"
)

/**
 * 100% Free Integrated Nutrition & Micronutrient AI Resolver.
 * Uses:
 * 1. Curated local database + SQLite nutrition cache
 * 2. USDA FoodData Central free API (Foundation/Survey/Branded foods + full micronutrients)
 * 3. OpenFoodFacts free Search & Barcode APIs (no API key required)
 * 4. On-device OCR text parser for Google Lens screenshots & nutrition panels
 */
object FreeNutritionAiService {

    /**
     * Extracts clean food name when text is shared or pasted from Google Lens / browser.
     */
    fun cleanGoogleLensText(raw: String): String {
        val withoutUrls = raw
            .replace(Regex("https?://\\S+"), " ")
            .replace(Regex("(?i)(shared via google lens|search on google|google lens|wikipedia|recipe|calories in)"), " ")
            .lineSequence()
            .map { it.trim() }
            .firstOrNull { line ->
                line.length in 2..65 &&
                    line.any { it.isLetter() } &&
                    !line.startsWith("www.", ignoreCase = true)
            } ?: raw

        return withoutUrls
            .replace(Regex("[|\\-–—•]+$"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(55)
    }

    /**
     * Parses OCR text from a Google Lens screenshot or a Nutrition Facts food label.
     */
    fun extractFoodOrLabelFromOcr(ocrText: String): FoodItem? {
        if (ocrText.isBlank()) return null
        val lower = ocrText.lowercase()

        // 1. Check if photo is a Nutrition Facts panel
        val hasNutritionPanel = lower.contains("nutrition facts") ||
            (lower.contains("calories") && (lower.contains("protein") || lower.contains("carbohydrate")))

        if (hasNutritionPanel) {
            fun extractFloat(pattern: String): Float? {
                val match = Regex(pattern, RegexOption.IGNORE_CASE).find(ocrText)
                return match?.groupValues?.getOrNull(1)?.toFloatOrNull()
            }

            val kcal = extractFloat("(?:calories|energy)\\s*[:\\-]?\\s*(\\d+(?:\\.\\d+)?)")
            val protein = extractFloat("protein\\s*[:\\-]?\\s*(\\d+(?:\\.\\d+)?)\\s*g?") ?: 0f
            val carbs = extractFloat("(?:total\\s+)?carbohydrate[s]?\\s*[:\\-]?\\s*(\\d+(?:\\.\\d+)?)\\s*g?") ?: 0f
            val fat = extractFloat("(?:total\\s+)?fat\\s*[:\\-]?\\s*(\\d+(?:\\.\\d+)?)\\s*g?") ?: 0f
            val fiber = extractFloat("(?:dietary\\s+)?fiber\\s*[:\\-]?\\s*(\\d+(?:\\.\\d+)?)\\s*g?") ?: 0f
            val sugar = extractFloat("(?:total\\s+)?sugars?\\s*[:\\-]?\\s*(\\d+(?:\\.\\d+)?)\\s*g?") ?: 0f
            val sodium = extractFloat("sodium\\s*[:\\-]?\\s*(\\d+(?:\\.\\d+)?)\\s*mg?") ?: 0f

            if (kcal != null && kcal > 0f) {
                return FoodItem(
                    id = "ocr_label_${System.currentTimeMillis()}",
                    name = "Scanned Nutrition Label",
                    category = "OCR Nutrition Label",
                    defaultServingUnit = PortionUnit.PACKET,
                    defaultServingQuantity = 1.0f,
                    caloriesPer100g = kcal,
                    proteinPer100g = protein,
                    carbsPer100g = carbs,
                    fatPer100g = fat,
                    fiberPer100g = fiber,
                    sugarPer100g = sugar,
                    sodiumMgPer100g = sodium,
                    description = "Extracted directly from Nutrition Facts photo"
                )
            }
        }

        // 2. Otherwise check if OCR captured a recognizable dish keyword (e.g. menu or Google Lens screenshot)
        val lines = ocrText.lineSequence()
            .map { it.trim() }
            .filter { line ->
                line.length in 3..45 &&
                    line.any { it.isLetter() } &&
                    !line.equals("Search", ignoreCase = true) &&
                    !line.equals("Homework", ignoreCase = true) &&
                    !line.equals("Translate", ignoreCase = true) &&
                    !line.equals("Google Lens", ignoreCase = true)
            }
            .toList()

        for (line in lines) {
            val match = FoodDatabase.findBestMatchForLabels(listOf(line))
            if (match != null) return match
        }

        return null
    }

    /**
     * Resolves complete Calories, Macros, and Micronutrients for any food name
     * cleanly off the main thread using free public databases + SQLite cache.
     */
    suspend fun resolveFoodWithMicronutrients(
        rawQuery: String,
        repository: CalorieAppRepository
    ): NutritionLookupResult = withContext(Dispatchers.IO) {
        val cleanQuery = cleanGoogleLensText(rawQuery)
        if (cleanQuery.isBlank()) {
            val fallback = FoodDatabase.findById("rice_cooked_white")!!
            return@withContext NutritionLookupResult(fallback, "Local Database")
        }

        // 1. Check exact / curated local match first
        val exactLocal = FoodDatabase.foods.firstOrNull {
            it.name.equals(cleanQuery, ignoreCase = true) ||
                it.name.contains(cleanQuery, ignoreCase = true)
        }
        if (exactLocal != null) {
            return@withContext NutritionLookupResult(exactLocal, "Curated Food Database")
        }

        // 2. Check SQLite cached online AI nutrition lookup
        val cacheKey = cleanQuery.lowercase()
        repository.getCachedFoodNutrition(cacheKey)?.let { cached ->
            return@withContext NutritionLookupResult(cached, "Cached Nutrition DB")
        }

        // 3. Query Free USDA FoodData Central (Survey & Foundation foods with deep micronutrients)
        val usdaMatch = queryUsdaFoodData(cleanQuery)
        if (usdaMatch != null) {
            repository.cacheFoodNutrition(cacheKey, usdaMatch)
            return@withContext NutritionLookupResult(usdaMatch, "USDA FoodData (Free AI)")
        }

        // 4. Query Free OpenFoodFacts Search API (No API key required)
        val offMatch = queryOpenFoodFactsSearch(cleanQuery)
        if (offMatch != null) {
            repository.cacheFoodNutrition(cacheKey, offMatch)
            return@withContext NutritionLookupResult(offMatch, "OpenFoodFacts Live (Free)")
        }

        // 5. Smart Local Keyword + Category Estimation
        val estimated = FoodDatabase.findOrCreateFood(cleanQuery)
        NutritionLookupResult(estimated, "On-Device AI Estimate")
    }

    /**
     * Free live Barcode product + micronutrient lookup via OpenFoodFacts Product API v2
     */
    suspend fun lookupBarcodeOnline(
        barcode: String,
        repository: CalorieAppRepository
    ): BarcodeItem? = withContext(Dispatchers.IO) {
        val clean = barcode.trim()
        BarcodeDatabase.lookup(clean)?.let { return@withContext it }

        val cacheKey = "barcode_$clean"
        repository.getCachedFoodNutrition(cacheKey)?.let { cachedFood ->
            return@withContext BarcodeItem(
                barcode = clean,
                brand = cachedFood.category,
                foodItem = cachedFood,
                servingDescription = "100g / 1 serving (${cachedFood.name})"
            )
        }

        try {
            val url = URL("https://world.openfoodfacts.org/api/v2/product/${URLEncoder.encode(clean, "UTF-8")}.json?fields=product_name,brands,nutriments")
            val jsonStr = httpGet(url) ?: return@withContext null
            val root = JSONObject(jsonStr)
            if (root.optInt("status", 0) != 1) return@withContext null

            val product = root.optJSONObject("product") ?: return@withContext null
            val productName = product.optString("product_name").trim().ifBlank { "Scanned Product ($clean)" }
            val brand = product.optString("brands").split(",").firstOrNull()?.trim().orEmpty().ifBlank { "Packaged Food" }
            val nutriments = product.optJSONObject("nutriments") ?: return@withContext null

            val food = parseOpenFoodFactsNutriments(
                id = "barcode_$clean",
                name = productName,
                category = brand,
                nutriments = nutriments,
                defaultUnit = PortionUnit.PACKET
            ) ?: return@withContext null

            repository.cacheFoodNutrition(cacheKey, food)
            BarcodeItem(
                barcode = clean,
                brand = brand,
                foodItem = food,
                servingDescription = "100g / 1 packet ($productName)"
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun queryUsdaFoodData(query: String): FoodItem? {
        return try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val url = URL("https://api.nal.usda.gov/fdc/v1/foods/search?api_key=DEMO_KEY&query=$encoded&pageSize=3")
            val jsonStr = httpGet(url) ?: return null
            val root = JSONObject(jsonStr)
            val foods = root.optJSONArray("foods") ?: return null
            if (foods.length() == 0) return null

            val firstFood = foods.getJSONObject(0)
            val description = firstFood.optString("description", query).trim()
            val nutrients = firstFood.optJSONArray("foodNutrients") ?: return null

            var calories = 0f
            var protein = 0f
            var carbs = 0f
            var fat = 0f
            var fiber = 0f
            var sugar = 0f
            var sodiumMg = 0f
            var potassiumMg = 0f
            var calciumMg = 0f
            var ironMg = 0f
            var vitaminCMg = 0f

            for (i in 0 until nutrients.length()) {
                val n = nutrients.getJSONObject(i)
                val name = n.optString("nutrientName").lowercase()
                val unit = n.optString("unitName").lowercase()
                val value = n.optDouble("value", 0.0).toFloat()

                when {
                    name.contains("energy") && unit == "kcal" && calories == 0f -> calories = value
                    name.contains("protein") -> protein = value
                    name.contains("carbohydrate") -> carbs = value
                    name.contains("total lipid") -> fat = value
                    name.contains("fiber") -> fiber = value
                    name.contains("sugars") -> sugar = value
                    name.startsWith("sodium") -> sodiumMg = if (unit == "g") value * 1000f else value
                    name.startsWith("potassium") -> potassiumMg = if (unit == "g") value * 1000f else value
                    name.startsWith("calcium") -> calciumMg = if (unit == "g") value * 1000f else value
                    name.startsWith("iron") -> ironMg = value
                    name.contains("vitamin c") || name.contains("ascorbic acid") -> vitaminCMg = value
                }
            }

            if (calories <= 0f && protein == 0f && carbs == 0f && fat == 0f) return null

            val lowerQuery = query.lowercase()
            val preferredUnit = inferPortionUnit(lowerQuery)

            FoodItem(
                id = "usda_${query.lowercase().replace(Regex("[^a-z0-9]+"), "_")}",
                name = formatTitle(query),
                category = "USDA Verified",
                defaultServingUnit = preferredUnit,
                defaultServingQuantity = 1.0f,
                caloriesPer100g = calories,
                proteinPer100g = protein,
                carbsPer100g = carbs,
                fatPer100g = fat,
                fiberPer100g = fiber,
                sugarPer100g = sugar,
                sodiumMgPer100g = sodiumMg,
                potassiumMgPer100g = potassiumMg,
                calciumMgPer100g = calciumMg,
                ironMgPer100g = ironMg,
                vitaminCMgPer100g = vitaminCMg,
                description = "Matched via USDA: $description"
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun queryOpenFoodFactsSearch(query: String): FoodItem? {
        return try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val url = URL("https://world.openfoodfacts.org/cgi/search.pl?search_terms=$encoded&search_simple=1&action=process&json=1&page_size=4&fields=product_name,nutriments")
            val jsonStr = httpGet(url) ?: return null
            val root = JSONObject(jsonStr)
            val products = root.optJSONArray("products") ?: return null

            for (i in 0 until products.length()) {
                val p = products.getJSONObject(i)
                val nutriments = p.optJSONObject("nutriments") ?: continue
                val parsed = parseOpenFoodFactsNutriments(
                    id = "off_${query.lowercase().replace(Regex("[^a-z0-9]+"), "_")}",
                    name = formatTitle(query),
                    category = "OpenFoodFacts",
                    nutriments = nutriments,
                    defaultUnit = inferPortionUnit(query.lowercase())
                )
                if (parsed != null) return parsed
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    private fun parseOpenFoodFactsNutriments(
        id: String,
        name: String,
        category: String,
        nutriments: JSONObject,
        defaultUnit: PortionUnit
    ): FoodItem? {
        val calories = nutriments.optDouble("energy-kcal_100g", -1.0).toFloat()
            .takeIf { it > 0f } ?: nutriments.optDouble("energy-kcal", 0.0).toFloat()
        if (calories <= 0f) return null

        val protein = nutriments.optDouble("proteins_100g", 0.0).toFloat().coerceAtLeast(0f)
        val carbs = nutriments.optDouble("carbohydrates_100g", 0.0).toFloat().coerceAtLeast(0f)
        val fat = nutriments.optDouble("fat_100g", 0.0).toFloat().coerceAtLeast(0f)
        val fiber = nutriments.optDouble("fiber_100g", 0.0).toFloat().coerceAtLeast(0f)
        val sugar = nutriments.optDouble("sugars_100g", 0.0).toFloat().coerceAtLeast(0f)

        // OpenFoodFacts stores sodium/potassium/calcium/iron/vitamin-c in grams per 100g -> convert to mg
        val sodiumMg = (nutriments.optDouble("sodium_100g", 0.0).toFloat().coerceAtLeast(0f) * 1000f)
        val potassiumMg = (nutriments.optDouble("potassium_100g", 0.0).toFloat().coerceAtLeast(0f) * 1000f)
        val calciumMg = (nutriments.optDouble("calcium_100g", 0.0).toFloat().coerceAtLeast(0f) * 1000f)
        val ironMg = (nutriments.optDouble("iron_100g", 0.0).toFloat().coerceAtLeast(0f) * 1000f)
        val vitCMg = (nutriments.optDouble("vitamin-c_100g", 0.0).toFloat().coerceAtLeast(0f) * 1000f)

        return FoodItem(
            id = id,
            name = name,
            category = category,
            defaultServingUnit = defaultUnit,
            defaultServingQuantity = 1.0f,
            caloriesPer100g = calories,
            proteinPer100g = protein,
            carbsPer100g = carbs,
            fatPer100g = fat,
            fiberPer100g = fiber,
            sugarPer100g = sugar,
            sodiumMgPer100g = sodiumMg,
            potassiumMgPer100g = potassiumMg,
            calciumMgPer100g = calciumMg,
            ironMgPer100g = ironMg,
            vitaminCMgPer100g = vitCMg,
            description = "Live nutrition & micronutrient breakdown for $name"
        )
    }

    private fun httpGet(url: URL): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5000
                readTimeout = 6000
                setRequestProperty("User-Agent", "CalorieTrack-Android/1.0 (https://github.com/sahaoyishi-lang/cal_I-O)")
                setRequestProperty("Accept", "application/json")
            }
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else {
                null
            }
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun inferPortionUnit(lower: String): PortionUnit {
        return when {
            lower.contains("roti") || lower.contains("paratha") || lower.contains("naan") ||
                lower.contains("dosa") || lower.contains("idli") || lower.contains("samosa") ||
                lower.contains("burger") || lower.contains("egg") || lower.contains("apple") ||
                lower.contains("banana") -> PortionUnit.PIECES
            lower.contains("pizza") || lower.contains("bread") || lower.contains("cake") -> PortionUnit.SLICES
            lower.contains("tea") || lower.contains("coffee") || lower.contains("milk") ||
                lower.contains("juice") || lower.contains("shake") -> PortionUnit.CUPS
            else -> PortionUnit.BOWLS
        }
    }

    private fun formatTitle(text: String): String {
        return text.trim().split(Regex("\\s+")).joinToString(" ") { word ->
            word.replaceFirstChar { it.uppercase() }
        }
    }
}
