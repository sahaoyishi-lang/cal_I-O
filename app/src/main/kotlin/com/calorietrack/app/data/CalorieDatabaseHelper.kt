package com.calorietrack.app.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.calorietrack.app.model.ActivityLevel
import com.calorietrack.app.model.DietaryPreference
import com.calorietrack.app.model.FitnessGoal
import com.calorietrack.app.model.FoodItem
import com.calorietrack.app.model.Gender
import com.calorietrack.app.model.LogSource
import com.calorietrack.app.model.LoggedMealEntry
import com.calorietrack.app.model.MealSlot
import com.calorietrack.app.model.NutritionTargets
import com.calorietrack.app.model.PortionUnit
import com.calorietrack.app.model.User
import com.calorietrack.app.model.UserProfile
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class StoredUserRecord(
    val user: User,
    val passwordHash: String,
    val authProvider: String
)

data class DailyCalorieHistoryItem(
    val dateKey: String,
    val totalCalories: Int,
    val proteinGrams: Int,
    val carbsGrams: Int,
    val fatGrams: Int,
    val mealCount: Int
)

data class DailyActivityRecord(
    val burnedCalories: Int,
    val steps: Int,
    val sourceLabel: String
)

/**
 * Relational SQLite database (`nutritrack.db`) storing:
 * - User accounts & active session
 * - Personal body details (age, gender, weight, height, activity, goal, diet targets)
 * - Date-indexed daily calorie, macro, and micronutrient food logs
 * - Date-indexed daily water hydration logs
 * - Cached AI / Google Lens / OpenFoodFacts / USDA food nutrition data
 */
class CalorieDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DATABASE_NAME, null, DATABASE_VERSION) {

    private val appContext = context.applicationContext

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS users (
                email TEXT PRIMARY KEY,
                name TEXT NOT NULL,
                password_hash TEXT NOT NULL,
                auth_provider TEXT NOT NULL,
                is_profile_complete INTEGER NOT NULL DEFAULT 0,
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS user_profiles (
                user_email TEXT PRIMARY KEY,
                age INTEGER NOT NULL,
                gender TEXT NOT NULL,
                weight_kg REAL NOT NULL,
                height_cm REAL NOT NULL,
                activity_level TEXT NOT NULL,
                goal TEXT NOT NULL,
                diet_preference TEXT NOT NULL,
                daily_calories INTEGER NOT NULL,
                bmr INTEGER NOT NULL,
                tdee INTEGER NOT NULL,
                protein_g INTEGER NOT NULL,
                carbs_g INTEGER NOT NULL,
                fat_g INTEGER NOT NULL,
                water_ml INTEGER NOT NULL,
                updated_at INTEGER NOT NULL,
                FOREIGN KEY (user_email) REFERENCES users(email) ON DELETE CASCADE
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS daily_meal_logs (
                id TEXT PRIMARY KEY,
                user_email TEXT NOT NULL,
                date_key TEXT NOT NULL,
                food_name TEXT NOT NULL,
                meal_slot TEXT NOT NULL,
                quantity REAL NOT NULL,
                unit TEXT NOT NULL,
                calories INTEGER NOT NULL,
                protein_g INTEGER NOT NULL,
                carbs_g INTEGER NOT NULL,
                fat_g INTEGER NOT NULL,
                fiber_g REAL NOT NULL DEFAULT 0,
                sugar_g REAL NOT NULL DEFAULT 0,
                sodium_mg REAL NOT NULL DEFAULT 0,
                potassium_mg REAL NOT NULL DEFAULT 0,
                calcium_mg REAL NOT NULL DEFAULT 0,
                iron_mg REAL NOT NULL DEFAULT 0,
                vitamin_c_mg REAL NOT NULL DEFAULT 0,
                source TEXT NOT NULL,
                timestamp INTEGER NOT NULL,
                image_uri TEXT,
                notes TEXT,
                FOREIGN KEY (user_email) REFERENCES users(email) ON DELETE CASCADE
            )
            """.trimIndent()
        )

        db.execSQL(
            "CREATE INDEX IF NOT EXISTS idx_daily_meals_user_date ON daily_meal_logs(user_email, date_key, timestamp DESC)"
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS daily_water_logs (
                user_email TEXT NOT NULL,
                date_key TEXT NOT NULL,
                water_ml INTEGER NOT NULL DEFAULT 0,
                updated_at INTEGER NOT NULL,
                PRIMARY KEY (user_email, date_key),
                FOREIGN KEY (user_email) REFERENCES users(email) ON DELETE CASCADE
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS food_nutrition_cache (
                food_key TEXT PRIMARY KEY,
                id TEXT NOT NULL,
                name TEXT NOT NULL,
                category TEXT NOT NULL,
                default_unit TEXT NOT NULL,
                default_qty REAL NOT NULL,
                calories_100g REAL NOT NULL,
                protein_100g REAL NOT NULL,
                carbs_100g REAL NOT NULL,
                fat_100g REAL NOT NULL,
                fiber_100g REAL NOT NULL DEFAULT 0,
                sugar_100g REAL NOT NULL DEFAULT 0,
                sodium_mg_100g REAL NOT NULL DEFAULT 0,
                potassium_mg_100g REAL NOT NULL DEFAULT 0,
                calcium_mg_100g REAL NOT NULL DEFAULT 0,
                iron_mg_100g REAL NOT NULL DEFAULT 0,
                vitamin_c_mg_100g REAL NOT NULL DEFAULT 0,
                description TEXT NOT NULL,
                updated_at INTEGER NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS app_session (
                id INTEGER PRIMARY KEY CHECK (id = 1),
                active_user_email TEXT
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS daily_activity_logs (
                user_email TEXT NOT NULL,
                date_key TEXT NOT NULL,
                burned_calories INTEGER NOT NULL DEFAULT 0,
                steps INTEGER NOT NULL DEFAULT 0,
                source_label TEXT NOT NULL DEFAULT 'Manual',
                updated_at INTEGER NOT NULL,
                PRIMARY KEY (user_email, date_key),
                FOREIGN KEY (user_email) REFERENCES users(email) ON DELETE CASCADE
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        onCreate(db)
    }

    fun getUserRecord(email: String): StoredUserRecord? {
        val cleanEmail = email.trim().lowercase()
        val db = readableDatabase
        db.rawQuery(
            """
            SELECT u.email, u.name, u.password_hash, u.auth_provider, u.is_profile_complete,
                   p.age, p.gender, p.weight_kg, p.height_cm, p.activity_level, p.goal, p.diet_preference,
                   p.daily_calories, p.bmr, p.tdee, p.protein_g, p.carbs_g, p.fat_g, p.water_ml
            FROM users u
            LEFT JOIN user_profiles p ON u.email = p.user_email
            WHERE u.email = ?
            """.trimIndent(),
            arrayOf(cleanEmail)
        ).use { cursor ->
            if (!cursor.moveToFirst()) return null
            val name = cursor.getString(1)
            val passwordHash = cursor.getString(2)
            val authProvider = cursor.getString(3)
            val isProfileComplete = cursor.getInt(4) == 1

            var profile: UserProfile? = null
            var targets: NutritionTargets? = null
            if (!cursor.isNull(5)) {
                profile = UserProfile(
                    age = cursor.getInt(5),
                    gender = runCatching { Gender.valueOf(cursor.getString(6)) }.getOrDefault(Gender.FEMALE),
                    weightKg = cursor.getFloat(7),
                    heightCm = cursor.getFloat(8),
                    activityLevel = runCatching { ActivityLevel.valueOf(cursor.getString(9)) }.getOrDefault(ActivityLevel.MODERATE),
                    goal = runCatching { FitnessGoal.valueOf(cursor.getString(10)) }.getOrDefault(FitnessGoal.MAINTAIN),
                    preference = runCatching { DietaryPreference.valueOf(cursor.getString(11)) }.getOrDefault(DietaryPreference.BALANCED)
                )
                targets = NutritionTargets(
                    dailyCalories = cursor.getInt(12),
                    bmr = cursor.getInt(13),
                    tdee = cursor.getInt(14),
                    proteinGrams = cursor.getInt(15),
                    carbsGrams = cursor.getInt(16),
                    fatGrams = cursor.getInt(17),
                    waterIntakeMl = cursor.getInt(18)
                )
            }

            val user = User(
                email = cleanEmail,
                name = name,
                isProfileComplete = isProfileComplete && profile != null,
                profile = profile,
                targets = targets
            )
            return StoredUserRecord(user = user, passwordHash = passwordHash, authProvider = authProvider)
        }
    }

    fun upsertUser(user: User, passwordHash: String, authProvider: String) {
        val db = writableDatabase
        val values = ContentValues().apply {
            put("email", user.email.trim().lowercase())
            put("name", user.name.trim())
            put("password_hash", passwordHash)
            put("auth_provider", authProvider)
            put("is_profile_complete", if (user.isProfileComplete) 1 else 0)
            put("created_at", System.currentTimeMillis())
        }
        db.insertWithOnConflict("users", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun saveUserProfile(email: String, name: String, profile: UserProfile, targets: NutritionTargets) {
        val cleanEmail = email.trim().lowercase()
        val db = writableDatabase
        db.beginTransaction()
        try {
            // Ensure user row exists
            val existing = getUserRecord(cleanEmail)
            if (existing == null) {
                upsertUser(
                    User(email = cleanEmail, name = name, isProfileComplete = true, profile = profile, targets = targets),
                    passwordHash = "local",
                    authProvider = "LOCAL"
                )
            } else {
                val userUpdate = ContentValues().apply {
                    put("name", name.trim())
                    put("is_profile_complete", 1)
                }
                db.update("users", userUpdate, "email = ?", arrayOf(cleanEmail))
            }

            val profileValues = ContentValues().apply {
                put("user_email", cleanEmail)
                put("age", profile.age)
                put("gender", profile.gender.name)
                put("weight_kg", profile.weightKg)
                put("height_cm", profile.heightCm)
                put("activity_level", profile.activityLevel.name)
                put("goal", profile.goal.name)
                put("diet_preference", profile.preference.name)
                put("daily_calories", targets.dailyCalories)
                put("bmr", targets.bmr)
                put("tdee", targets.tdee)
                put("protein_g", targets.proteinGrams)
                put("carbs_g", targets.carbsGrams)
                put("fat_g", targets.fatGrams)
                put("water_ml", targets.waterIntakeMl)
                put("updated_at", System.currentTimeMillis())
            }
            db.insertWithOnConflict("user_profiles", null, profileValues, SQLiteDatabase.CONFLICT_REPLACE)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun setActiveUserEmail(email: String?) {
        val db = writableDatabase
        val values = ContentValues().apply {
            put("id", 1)
            if (email != null) {
                put("active_user_email", email.trim().lowercase())
            } else {
                putNull("active_user_email")
            }
        }
        db.insertWithOnConflict("app_session", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getActiveUserEmail(): String? {
        readableDatabase.rawQuery("SELECT active_user_email FROM app_session WHERE id = 1", null).use { cursor ->
            if (cursor.moveToFirst() && !cursor.isNull(0)) {
                return cursor.getString(0)
            }
        }
        return null
    }

    fun insertMealLog(userEmail: String, dateKey: String, entry: LoggedMealEntry) {
        val cleanEmail = userEmail.trim().lowercase()
        val db = writableDatabase
        val values = ContentValues().apply {
            put("id", entry.id)
            put("user_email", cleanEmail)
            put("date_key", dateKey)
            put("food_name", entry.foodName)
            put("meal_slot", entry.mealSlot.name)
            put("quantity", entry.quantity)
            put("unit", entry.unit.name)
            put("calories", entry.calories)
            put("protein_g", entry.proteinGrams)
            put("carbs_g", entry.carbsGrams)
            put("fat_g", entry.fatGrams)
            put("fiber_g", entry.fiberGrams)
            put("sugar_g", entry.sugarGrams)
            put("sodium_mg", entry.sodiumMg)
            put("potassium_mg", entry.potassiumMg)
            put("calcium_mg", entry.calciumMg)
            put("iron_mg", entry.ironMg)
            put("vitamin_c_mg", entry.vitaminCMg)
            put("source", entry.source.name)
            put("timestamp", entry.timestamp)
            if (entry.imageUri != null) put("image_uri", entry.imageUri) else putNull("image_uri")
            put("notes", entry.notes)
        }
        db.insertWithOnConflict("daily_meal_logs", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun deleteMealLog(mealId: String) {
        writableDatabase.delete("daily_meal_logs", "id = ?", arrayOf(mealId))
    }

    fun getMealsForDate(userEmail: String, dateKey: String): List<LoggedMealEntry> {
        val cleanEmail = userEmail.trim().lowercase()
        val list = mutableListOf<LoggedMealEntry>()
        readableDatabase.rawQuery(
            """
            SELECT id, food_name, meal_slot, quantity, unit, calories, protein_g, carbs_g, fat_g,
                   fiber_g, sugar_g, sodium_mg, potassium_mg, calcium_mg, iron_mg, vitamin_c_mg,
                   source, timestamp, image_uri, notes
            FROM daily_meal_logs
            WHERE user_email = ? AND date_key = ?
            ORDER BY timestamp DESC
            """.trimIndent(),
            arrayOf(cleanEmail, dateKey)
        ).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(
                    LoggedMealEntry(
                        id = cursor.getString(0),
                        foodName = cursor.getString(1),
                        mealSlot = runCatching { MealSlot.valueOf(cursor.getString(2)) }.getOrDefault(MealSlot.LUNCH),
                        quantity = cursor.getFloat(3),
                        unit = runCatching { PortionUnit.valueOf(cursor.getString(4)) }.getOrDefault(PortionUnit.BOWLS),
                        calories = cursor.getInt(5),
                        proteinGrams = cursor.getInt(6),
                        carbsGrams = cursor.getInt(7),
                        fatGrams = cursor.getInt(8),
                        fiberGrams = cursor.getFloat(9),
                        sugarGrams = cursor.getFloat(10),
                        sodiumMg = cursor.getFloat(11),
                        potassiumMg = cursor.getFloat(12),
                        calciumMg = cursor.getFloat(13),
                        ironMg = cursor.getFloat(14),
                        vitaminCMg = cursor.getFloat(15),
                        source = runCatching { LogSource.valueOf(cursor.getString(16)) }.getOrDefault(LogSource.MANUAL),
                        timestamp = cursor.getLong(17),
                        imageUri = if (cursor.isNull(18)) null else cursor.getString(18),
                        notes = cursor.getString(19) ?: ""
                    )
                )
            }
        }
        return list
    }

    fun getRecentDailyHistory(userEmail: String, limitDays: Int = 7): List<DailyCalorieHistoryItem> {
        val cleanEmail = userEmail.trim().lowercase()
        val results = mutableListOf<DailyCalorieHistoryItem>()
        readableDatabase.rawQuery(
            """
            SELECT date_key, SUM(calories), SUM(protein_g), SUM(carbs_g), SUM(fat_g), COUNT(*)
            FROM daily_meal_logs
            WHERE user_email = ?
            GROUP BY date_key
            ORDER BY date_key DESC
            LIMIT ?
            """.trimIndent(),
            arrayOf(cleanEmail, limitDays.toString())
        ).use { cursor ->
            while (cursor.moveToNext()) {
                results.add(
                    DailyCalorieHistoryItem(
                        dateKey = cursor.getString(0),
                        totalCalories = cursor.getInt(1),
                        proteinGrams = cursor.getInt(2),
                        carbsGrams = cursor.getInt(3),
                        fatGrams = cursor.getInt(4),
                        mealCount = cursor.getInt(5)
                    )
                )
            }
        }
        return results
    }

    fun getWaterForDate(userEmail: String, dateKey: String): Int {
        val cleanEmail = userEmail.trim().lowercase()
        readableDatabase.rawQuery(
            "SELECT water_ml FROM daily_water_logs WHERE user_email = ? AND date_key = ?",
            arrayOf(cleanEmail, dateKey)
        ).use { cursor ->
            if (cursor.moveToFirst()) return cursor.getInt(0)
        }
        return 0
    }

    fun saveWaterForDate(userEmail: String, dateKey: String, waterMl: Int) {
        val cleanEmail = userEmail.trim().lowercase()
        val values = ContentValues().apply {
            put("user_email", cleanEmail)
            put("date_key", dateKey)
            put("water_ml", waterMl)
            put("updated_at", System.currentTimeMillis())
        }
        writableDatabase.insertWithOnConflict("daily_water_logs", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getActivityForDate(userEmail: String, dateKey: String): DailyActivityRecord {
        val cleanEmail = userEmail.trim().lowercase()
        readableDatabase.rawQuery(
            "SELECT burned_calories, steps, source_label FROM daily_activity_logs WHERE user_email = ? AND date_key = ?",
            arrayOf(cleanEmail, dateKey)
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                return DailyActivityRecord(
                    burnedCalories = cursor.getInt(0),
                    steps = cursor.getInt(1),
                    sourceLabel = cursor.getString(2) ?: "Manual"
                )
            }
        }
        return DailyActivityRecord(burnedCalories = 0, steps = 0, sourceLabel = "Not synced")
    }

    fun saveActivityForDate(userEmail: String, dateKey: String, burnedCalories: Int, steps: Int, sourceLabel: String) {
        val cleanEmail = userEmail.trim().lowercase()
        val values = ContentValues().apply {
            put("user_email", cleanEmail)
            put("date_key", dateKey)
            put("burned_calories", burnedCalories.coerceAtLeast(0))
            put("steps", steps.coerceAtLeast(0))
            put("source_label", sourceLabel)
            put("updated_at", System.currentTimeMillis())
        }
        writableDatabase.insertWithOnConflict("daily_activity_logs", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun cacheFoodNutrition(foodKey: String, food: FoodItem) {
        val values = ContentValues().apply {
            put("food_key", foodKey.trim().lowercase())
            put("id", food.id)
            put("name", food.name)
            put("category", food.category)
            put("default_unit", food.defaultServingUnit.name)
            put("default_qty", food.defaultServingQuantity)
            put("calories_100g", food.caloriesPer100g)
            put("protein_100g", food.proteinPer100g)
            put("carbs_100g", food.carbsPer100g)
            put("fat_100g", food.fatPer100g)
            put("fiber_100g", food.fiberPer100g)
            put("sugar_100g", food.sugarPer100g)
            put("sodium_mg_100g", food.sodiumMgPer100g)
            put("potassium_mg_100g", food.potassiumMgPer100g)
            put("calcium_mg_100g", food.calciumMgPer100g)
            put("iron_mg_100g", food.ironMgPer100g)
            put("vitamin_c_mg_100g", food.vitaminCMgPer100g)
            put("description", food.description)
            put("updated_at", System.currentTimeMillis())
        }
        writableDatabase.insertWithOnConflict("food_nutrition_cache", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getCachedFoodNutrition(foodKey: String): FoodItem? {
        val key = foodKey.trim().lowercase()
        readableDatabase.rawQuery(
            """
            SELECT id, name, category, default_unit, default_qty,
                   calories_100g, protein_100g, carbs_100g, fat_100g,
                   fiber_100g, sugar_100g, sodium_mg_100g, potassium_mg_100g,
                   calcium_mg_100g, iron_mg_100g, vitamin_c_mg_100g, description
            FROM food_nutrition_cache
            WHERE food_key = ?
            """.trimIndent(),
            arrayOf(key)
        ).use { cursor ->
            if (!cursor.moveToFirst()) return null
            return FoodItem(
                id = cursor.getString(0),
                name = cursor.getString(1),
                category = cursor.getString(2),
                defaultServingUnit = runCatching { PortionUnit.valueOf(cursor.getString(3)) }.getOrDefault(PortionUnit.BOWLS),
                defaultServingQuantity = cursor.getFloat(4),
                caloriesPer100g = cursor.getFloat(5),
                proteinPer100g = cursor.getFloat(6),
                carbsPer100g = cursor.getFloat(7),
                fatPer100g = cursor.getFloat(8),
                fiberPer100g = cursor.getFloat(9),
                sugarPer100g = cursor.getFloat(10),
                sodiumMgPer100g = cursor.getFloat(11),
                potassiumMgPer100g = cursor.getFloat(12),
                calciumMgPer100g = cursor.getFloat(13),
                ironMgPer100g = cursor.getFloat(14),
                vitaminCMgPer100g = cursor.getFloat(15),
                description = cursor.getString(16) ?: ""
            )
        }
    }

    /**
     * One-time migration from legacy SharedPreferences (`nutritrack_app_storage`) into SQLite
     * so users upgrading from earlier APKs preserve their account & food logs seamlessly.
     */
    fun migrateLegacyPrefsIfNeeded() {
        val legacyPrefs = appContext.getSharedPreferences("nutritrack_app_storage", Context.MODE_PRIVATE)
        val legacyUsersJson = legacyPrefs.getString("users_json", null) ?: return

        // Only migrate if SQLite `users` table is currently empty
        readableDatabase.rawQuery("SELECT COUNT(*) FROM users", null).use { c ->
            if (c.moveToFirst() && c.getInt(0) > 0) {
                legacyPrefs.edit().clear().apply()
                return
            }
        }

        try {
            val dateFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val usersArray = JSONArray(legacyUsersJson)
            for (i in 0 until usersArray.length()) {
                val obj = usersArray.getJSONObject(i)
                val email = obj.getString("email").lowercase()
                val name = obj.getString("name")
                val passwordHash = obj.optString("passwordHash", "google_oauth")
                val authProvider = if (passwordHash == "google_oauth") "GOOGLE" else "EMAIL"
                val isProfileComplete = obj.optBoolean("isProfileComplete", false)
                val waterMl = obj.optInt("waterMl", 0)

                val profileObj = obj.optJSONObject("profile")
                val profile = profileObj?.let { p ->
                    UserProfile(
                        age = p.getInt("age"),
                        gender = runCatching { Gender.valueOf(p.getString("gender")) }.getOrDefault(Gender.FEMALE),
                        weightKg = p.getDouble("weightKg").toFloat(),
                        heightCm = p.getDouble("heightCm").toFloat(),
                        activityLevel = runCatching { ActivityLevel.valueOf(p.getString("activityLevel")) }.getOrDefault(ActivityLevel.MODERATE),
                        goal = runCatching { FitnessGoal.valueOf(p.getString("goal")) }.getOrDefault(FitnessGoal.MAINTAIN),
                        preference = runCatching { DietaryPreference.valueOf(p.getString("preference")) }.getOrDefault(DietaryPreference.BALANCED)
                    )
                }

                val targets = profile?.let { com.calorietrack.app.nutrition.NutritionCalculator.computeTargets(it) }
                val user = User(
                    email = email,
                    name = name,
                    isProfileComplete = isProfileComplete && profile != null,
                    profile = profile,
                    targets = targets
                )
                upsertUser(user, passwordHash, authProvider)
                if (profile != null && targets != null) {
                    saveUserProfile(email, name, profile, targets)
                }

                val todayKey = dateFormatter.format(Date())
                if (waterMl > 0) {
                    saveWaterForDate(email, todayKey, waterMl)
                }

                val mealsArray = obj.optJSONArray("meals")
                if (mealsArray != null) {
                    for (j in 0 until mealsArray.length()) {
                        val m = mealsArray.getJSONObject(j)
                        val ts = m.optLong("timestamp", System.currentTimeMillis())
                        val dateKey = dateFormatter.format(Date(ts))
                        insertMealLog(
                            email,
                            dateKey,
                            LoggedMealEntry(
                                id = m.getString("id"),
                                foodName = m.getString("foodName"),
                                mealSlot = runCatching { MealSlot.valueOf(m.getString("mealSlot")) }.getOrDefault(MealSlot.LUNCH),
                                quantity = m.getDouble("quantity").toFloat(),
                                unit = runCatching { PortionUnit.valueOf(m.getString("unit")) }.getOrDefault(PortionUnit.BOWLS),
                                calories = m.getInt("calories"),
                                proteinGrams = m.getInt("proteinGrams"),
                                carbsGrams = m.getInt("carbsGrams"),
                                fatGrams = m.getInt("fatGrams"),
                                source = runCatching { LogSource.valueOf(m.getString("source")) }.getOrDefault(LogSource.MANUAL),
                                timestamp = ts,
                                imageUri = m.optString("imageUri").takeIf { it.isNotBlank() },
                                notes = m.optString("notes", "")
                            )
                        )
                    }
                }
            }

            val activeEmail = legacyPrefs.getString("active_email", null)
            setActiveUserEmail(activeEmail)
            legacyPrefs.edit().clear().apply()
        } catch (_: Exception) {
        }
    }

    companion object {
        const val DATABASE_NAME = "nutritrack.db"
        private const val DATABASE_VERSION = 2

        fun todayDateKey(): String {
            return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        }
    }
}
