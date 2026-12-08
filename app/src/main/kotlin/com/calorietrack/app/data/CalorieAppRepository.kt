package com.calorietrack.app.data

import android.content.Context
import android.content.SharedPreferences
import com.calorietrack.app.model.ActivityLevel
import com.calorietrack.app.model.CustomizedDietChart
import com.calorietrack.app.model.DietaryPreference
import com.calorietrack.app.model.FitnessGoal
import com.calorietrack.app.model.Gender
import com.calorietrack.app.model.LogSource
import com.calorietrack.app.model.LoggedMealEntry
import com.calorietrack.app.model.MealSlot
import com.calorietrack.app.model.NutritionTargets
import com.calorietrack.app.model.PortionUnit
import com.calorietrack.app.model.User
import com.calorietrack.app.model.UserProfile
import com.calorietrack.app.nutrition.NutritionCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

data class DailySummary(
    val totalCalories: Int,
    val targetCalories: Int,
    val remainingCalories: Int,
    val totalProtein: Int,
    val targetProtein: Int,
    val totalCarbs: Int,
    val targetCarbs: Int,
    val totalFat: Int,
    val targetFat: Int,
    val waterDrankMl: Int,
    val targetWaterMl: Int
) {
    val calorieProgress: Float
        get() = if (targetCalories > 0) (totalCalories.toFloat() / targetCalories.toFloat()).coerceIn(0f, 1f) else 0f

    val proteinProgress: Float
        get() = if (targetProtein > 0) (totalProtein.toFloat() / targetProtein.toFloat()).coerceIn(0f, 1f) else 0f

    val carbsProgress: Float
        get() = if (targetCarbs > 0) (totalCarbs.toFloat() / targetCarbs.toFloat()).coerceIn(0f, 1f) else 0f

    val fatProgress: Float
        get() = if (targetFat > 0) (totalFat.toFloat() / targetFat.toFloat()).coerceIn(0f, 1f) else 0f
}

private data class UserSessionData(
    val passwordHash: String,
    var user: User,
    var dietChart: CustomizedDietChart? = null,
    val meals: MutableList<LoggedMealEntry> = mutableListOf(),
    var waterMl: Int = 0
)

class CalorieAppRepository private constructor() {

    private var prefs: SharedPreferences? = null
    private var isInitialized = false

    // Start with no active user session until restored from prefs or user signs in
    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    private val _dietChart = MutableStateFlow<CustomizedDietChart?>(null)
    val dietChart: StateFlow<CustomizedDietChart?> = _dietChart.asStateFlow()

    private val _loggedMeals = MutableStateFlow<List<LoggedMealEntry>>(emptyList())
    val loggedMeals: StateFlow<List<LoggedMealEntry>> = _loggedMeals.asStateFlow()

    private val _waterDrankMl = MutableStateFlow(0)
    val waterDrankMl: StateFlow<Int> = _waterDrankMl.asStateFlow()

    // Isolated per-user storage (key = normalized email)
    private val userDatabase = mutableMapOf<String, UserSessionData>()

    /**
     * Initializes local encrypted-style app-private persistence so users stay signed in
     * and retain their customized diet chart, logged meals, and hydration across restarts.
     */
    fun init(context: Context) {
        if (isInitialized) return
        isInitialized = true
        prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        loadFromPrefs()
    }

    /**
     * Create a brand new user account with Email & Password.
     * Starts with a fresh slate (0 calories, 0 water, clean profile).
     */
    fun signUp(email: String, pass: String, name: String): Result<User> {
        val trimmedEmail = email.trim().lowercase()
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()) {
            return Result.failure(IllegalArgumentException("Please enter a valid email address"))
        }
        if (pass.length < 6) {
            return Result.failure(IllegalArgumentException("Password must be at least 6 characters"))
        }
        if (name.isBlank()) {
            return Result.failure(IllegalArgumentException("Please enter your name"))
        }
        if (userDatabase.containsKey(trimmedEmail)) {
            return Result.failure(IllegalArgumentException("An account with this email already exists. Please Sign In."))
        }

        val newUser = User(
            email = trimmedEmail,
            name = name.trim(),
            isProfileComplete = false
        )

        val session = UserSessionData(
            passwordHash = pass,
            user = newUser,
            dietChart = null,
            meals = mutableListOf(),
            waterMl = 0
        )
        userDatabase[trimmedEmail] = session

        applyUserSession(session)
        saveToPrefs()
        return Result.success(newUser)
    }

    /**
     * Sign in to an existing account with Email & Password.
     */
    fun signIn(email: String, pass: String): Result<User> {
        val trimmedEmail = email.trim().lowercase()
        val session = userDatabase[trimmedEmail]
            ?: return Result.failure(IllegalArgumentException("No account found for $trimmedEmail. Please Sign Up first."))

        if (session.passwordHash == GOOGLE_OAUTH_MARKER) {
            return Result.failure(IllegalArgumentException("This account uses Google Sign-In. Please tap 'Continue with Google'."))
        }

        if (session.passwordHash != pass) {
            return Result.failure(IllegalArgumentException("Incorrect password. Please try again."))
        }

        applyUserSession(session)
        saveToPrefs()
        return Result.success(session.user)
    }

    /**
     * Sign In or Sign Up with Google.
     * If user exists, logs into their persisted account; if new, creates a fresh account.
     */
    fun signInWithGoogle(googleEmail: String, googleName: String = ""): Result<User> {
        val trimmedEmail = googleEmail.trim().lowercase()
        if (trimmedEmail.isBlank() || !android.util.Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()) {
            return Result.failure(IllegalArgumentException("Invalid Google email address"))
        }

        val existingSession = userDatabase[trimmedEmail]
        if (existingSession != null) {
            // Update name if Google provided a richer non-blank name and current one looks like an email prefix
            val cleanIncomingName = googleName.trim()
            if (cleanIncomingName.isNotBlank() && existingSession.user.name.isBlank()) {
                existingSession.user = existingSession.user.copy(name = cleanIncomingName)
            }
            applyUserSession(existingSession)
            saveToPrefs()
            return Result.success(existingSession.user)
        }

        // Format a clean default display name from email if display name wasn't provided
        val derivedName = if (googleName.isNotBlank()) {
            googleName.trim()
        } else {
            trimmedEmail.substringBefore("@")
                .split('.', '_', '-')
                .filter { it.isNotBlank() }
                .joinToString(" ") { part ->
                    part.replaceFirstChar { it.uppercase() }
                }
                .ifBlank { "Google User" }
        }

        val newUser = User(
            email = trimmedEmail,
            name = derivedName,
            isProfileComplete = false
        )

        val newSession = UserSessionData(
            passwordHash = GOOGLE_OAUTH_MARKER,
            user = newUser,
            dietChart = null,
            meals = mutableListOf(),
            waterMl = 0
        )
        userDatabase[trimmedEmail] = newSession

        applyUserSession(newSession)
        saveToPrefs()
        return Result.success(newUser)
    }

    /**
     * Sign out the active user and clear active session pointer.
     */
    fun signOut() {
        _currentUser.value = null
        _dietChart.value = null
        _loggedMeals.value = emptyList()
        _waterDrankMl.value = 0
        saveToPrefs()
    }

    /**
     * Save profile details (optional updated name, age, weight, height, goal, preference)
     * and compute personalized calorie targets & diet chart.
     */
    fun saveProfile(profile: UserProfile, updatedName: String? = null): CustomizedDietChart {
        val targets = NutritionCalculator.computeTargets(profile)
        val chart = NutritionCalculator.generateDietChart(profile, targets)

        val currentUserObj = _currentUser.value ?: User(email = "athlete@nutritrack.app", name = "Athlete")
        val finalName = if (!updatedName.isNullOrBlank()) updatedName.trim() else currentUserObj.name
        val updatedUser = currentUserObj.copy(
            name = finalName,
            isProfileComplete = true,
            profile = profile,
            targets = targets
        )

        _currentUser.value = updatedUser
        _dietChart.value = chart

        val key = updatedUser.email.lowercase()
        val session = userDatabase[key]
        if (session != null) {
            session.user = updatedUser
            session.dietChart = chart
        } else {
            userDatabase[key] = UserSessionData(
                passwordHash = "local",
                user = updatedUser,
                dietChart = chart,
                meals = _loggedMeals.value.toMutableList(),
                waterMl = _waterDrankMl.value
            )
        }

        saveToPrefs()
        return chart
    }

    fun logMeal(entry: LoggedMealEntry) {
        val current = _loggedMeals.value.toMutableList()
        current.add(0, entry)
        _loggedMeals.value = current

        val email = _currentUser.value?.email?.lowercase()
        if (email != null) {
            userDatabase[email]?.meals?.clear()
            userDatabase[email]?.meals?.addAll(current)
            saveToPrefs()
        }
    }

    fun deleteMeal(id: String) {
        val filtered = _loggedMeals.value.filter { it.id != id }
        _loggedMeals.value = filtered

        val email = _currentUser.value?.email?.lowercase()
        if (email != null) {
            userDatabase[email]?.meals?.clear()
            userDatabase[email]?.meals?.addAll(filtered)
            saveToPrefs()
        }
    }

    fun addWater(ml: Int = 250) {
        _waterDrankMl.value += ml
        val email = _currentUser.value?.email?.lowercase()
        if (email != null) {
            userDatabase[email]?.waterMl = _waterDrankMl.value
            saveToPrefs()
        }
    }

    fun resetWater() {
        _waterDrankMl.value = 0
        val email = _currentUser.value?.email?.lowercase()
        if (email != null) {
            userDatabase[email]?.waterMl = 0
            saveToPrefs()
        }
    }

    fun getDailySummary(): DailySummary {
        val user = _currentUser.value
        val targetCal = user?.targets?.dailyCalories ?: 2000
        val targetProt = user?.targets?.proteinGrams ?: 110
        val targetCarb = user?.targets?.carbsGrams ?: 220
        val targetFat = user?.targets?.fatGrams ?: 65
        val targetWater = user?.targets?.waterIntakeMl ?: 2500

        var totalCal = 0
        var totalProt = 0
        var totalCarb = 0
        var totalFat = 0

        for (meal in _loggedMeals.value) {
            totalCal += meal.calories
            totalProt += meal.proteinGrams
            totalCarb += meal.carbsGrams
            totalFat += meal.fatGrams
        }

        return DailySummary(
            totalCalories = totalCal,
            targetCalories = targetCal,
            remainingCalories = (targetCal - totalCal).coerceAtLeast(0),
            totalProtein = totalProt,
            targetProtein = targetProt,
            totalCarbs = totalCarb,
            targetCarbs = targetCarb,
            totalFat = totalFat,
            targetFat = targetFat,
            waterDrankMl = _waterDrankMl.value,
            targetWaterMl = targetWater
        )
    }

    private fun applyUserSession(session: UserSessionData) {
        _currentUser.value = session.user
        _dietChart.value = session.dietChart
        _loggedMeals.value = session.meals.toList()
        _waterDrankMl.value = session.waterMl
    }

    private fun saveToPrefs() {
        val sp = prefs ?: return
        try {
            val usersArray = JSONArray()
            for (session in userDatabase.values) {
                val obj = JSONObject().apply {
                    put("passwordHash", session.passwordHash)
                    put("email", session.user.email)
                    put("name", session.user.name)
                    put("isProfileComplete", session.user.isProfileComplete)
                    put("waterMl", session.waterMl)

                    session.user.profile?.let { prof ->
                        put("profile", JSONObject().apply {
                            put("age", prof.age)
                            put("gender", prof.gender.name)
                            put("weightKg", prof.weightKg.toDouble())
                            put("heightCm", prof.heightCm.toDouble())
                            put("activityLevel", prof.activityLevel.name)
                            put("goal", prof.goal.name)
                            put("preference", prof.preference.name)
                        })
                    }

                    val mealsArray = JSONArray()
                    for (meal in session.meals) {
                        mealsArray.put(JSONObject().apply {
                            put("id", meal.id)
                            put("foodName", meal.foodName)
                            put("mealSlot", meal.mealSlot.name)
                            put("quantity", meal.quantity.toDouble())
                            put("unit", meal.unit.name)
                            put("calories", meal.calories)
                            put("proteinGrams", meal.proteinGrams)
                            put("carbsGrams", meal.carbsGrams)
                            put("fatGrams", meal.fatGrams)
                            put("source", meal.source.name)
                            put("timestamp", meal.timestamp)
                            if (meal.imageUri != null) put("imageUri", meal.imageUri)
                            put("notes", meal.notes)
                        })
                    }
                    put("meals", mealsArray)
                }
                usersArray.put(obj)
            }

            sp.edit()
                .putString(KEY_USERS_JSON, usersArray.toString())
                .putString(KEY_ACTIVE_EMAIL, _currentUser.value?.email?.lowercase())
                .apply()
        } catch (_: Exception) {
        }
    }

    private fun loadFromPrefs() {
        val sp = prefs ?: return
        try {
            val usersJson = sp.getString(KEY_USERS_JSON, null) ?: return
            val usersArray = JSONArray(usersJson)
            userDatabase.clear()

            for (i in 0 until usersArray.length()) {
                val obj = usersArray.getJSONObject(i)
                val email = obj.getString("email").lowercase()
                val name = obj.getString("name")
                val passwordHash = obj.optString("passwordHash", GOOGLE_OAUTH_MARKER)
                val isProfileComplete = obj.optBoolean("isProfileComplete", false)
                val waterMl = obj.optInt("waterMl", 0)

                val profileObj = obj.optJSONObject("profile")
                val profile = profileObj?.let { p ->
                    UserProfile(
                        age = p.getInt("age"),
                        gender = Gender.valueOf(p.getString("gender")),
                        weightKg = p.getDouble("weightKg").toFloat(),
                        heightCm = p.getDouble("heightCm").toFloat(),
                        activityLevel = ActivityLevel.valueOf(p.getString("activityLevel")),
                        goal = FitnessGoal.valueOf(p.getString("goal")),
                        preference = DietaryPreference.valueOf(p.getString("preference"))
                    )
                }

                val targets = profile?.let { NutritionCalculator.computeTargets(it) }
                val dietChart = if (profile != null && targets != null) {
                    NutritionCalculator.generateDietChart(profile, targets)
                } else null

                val mealsList = mutableListOf<LoggedMealEntry>()
                val mealsArray = obj.optJSONArray("meals")
                if (mealsArray != null) {
                    for (j in 0 until mealsArray.length()) {
                        val m = mealsArray.getJSONObject(j)
                        mealsList.add(
                            LoggedMealEntry(
                                id = m.getString("id"),
                                foodName = m.getString("foodName"),
                                mealSlot = MealSlot.valueOf(m.getString("mealSlot")),
                                quantity = m.getDouble("quantity").toFloat(),
                                unit = PortionUnit.valueOf(m.getString("unit")),
                                calories = m.getInt("calories"),
                                proteinGrams = m.getInt("proteinGrams"),
                                carbsGrams = m.getInt("carbsGrams"),
                                fatGrams = m.getInt("fatGrams"),
                                source = LogSource.valueOf(m.getString("source")),
                                timestamp = m.optLong("timestamp", System.currentTimeMillis()),
                                imageUri = m.optString("imageUri").takeIf { it.isNotBlank() },
                                notes = m.optString("notes", "")
                            )
                        )
                    }
                }

                val user = User(
                    email = email,
                    name = name,
                    isProfileComplete = isProfileComplete && profile != null,
                    profile = profile,
                    targets = targets
                )

                userDatabase[email] = UserSessionData(
                    passwordHash = passwordHash,
                    user = user,
                    dietChart = dietChart,
                    meals = mealsList,
                    waterMl = waterMl
                )
            }

            val activeEmail = sp.getString(KEY_ACTIVE_EMAIL, null)?.lowercase()
            if (activeEmail != null) {
                userDatabase[activeEmail]?.let { session ->
                    applyUserSession(session)
                }
            }
        } catch (_: Exception) {
        }
    }

    companion object {
        private const val PREFS_NAME = "nutritrack_app_storage"
        private const val KEY_USERS_JSON = "users_json"
        private const val KEY_ACTIVE_EMAIL = "active_email"
        private const val GOOGLE_OAUTH_MARKER = "google_oauth"

        val instance by lazy { CalorieAppRepository() }
    }
}
