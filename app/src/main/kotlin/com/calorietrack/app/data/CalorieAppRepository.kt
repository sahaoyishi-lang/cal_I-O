package com.calorietrack.app.data

import android.content.Context
import com.calorietrack.app.model.CustomizedDietChart
import com.calorietrack.app.model.FoodItem
import com.calorietrack.app.model.LoggedMealEntry
import com.calorietrack.app.model.User
import com.calorietrack.app.model.UserProfile
import com.calorietrack.app.nutrition.NutritionCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class DailySummary(
    val totalCalories: Int,
    val burnedCalories: Int,
    val netCalories: Int,
    val targetCalories: Int,
    val remainingCalories: Int,
    val stepsCount: Int,
    val activitySourceLabel: String,
    val totalProtein: Int,
    val targetProtein: Int,
    val totalCarbs: Int,
    val targetCarbs: Int,
    val totalFat: Int,
    val targetFat: Int,
    val totalFiberGrams: Float,
    val totalSugarGrams: Float,
    val totalSodiumMg: Float,
    val totalPotassiumMg: Float,
    val totalCalciumMg: Float,
    val totalIronMg: Float,
    val totalVitaminCMg: Float,
    val waterDrankMl: Int,
    val targetWaterMl: Int
) {
    val calorieProgress: Float
        get() {
            val effectiveTarget = (targetCalories + burnedCalories).coerceAtLeast(1)
            return (totalCalories.toFloat() / effectiveTarget.toFloat()).coerceIn(0f, 1f)
        }

    val proteinProgress: Float
        get() = if (targetProtein > 0) (totalProtein.toFloat() / targetProtein.toFloat()).coerceIn(0f, 1f) else 0f

    val carbsProgress: Float
        get() = if (targetCarbs > 0) (totalCarbs.toFloat() / targetCarbs.toFloat()).coerceIn(0f, 1f) else 0f

    val fatProgress: Float
        get() = if (targetFat > 0) (totalFat.toFloat() / targetFat.toFloat()).coerceIn(0f, 1f) else 0f
}

class CalorieAppRepository private constructor() {

    private var dbHelper: CalorieDatabaseHelper? = null
    private var isInitialized = false

    // In-memory fallback for non-Android unit test usage
    private val memoryUsers = mutableMapOf<String, Pair<String, User>>()

    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    private val _dietChart = MutableStateFlow<CustomizedDietChart?>(null)
    val dietChart: StateFlow<CustomizedDietChart?> = _dietChart.asStateFlow()

    private val _selectedDateKey = MutableStateFlow(CalorieDatabaseHelper.todayDateKey())
    val selectedDateKey: StateFlow<String> = _selectedDateKey.asStateFlow()

    private val _loggedMeals = MutableStateFlow<List<LoggedMealEntry>>(emptyList())
    val loggedMeals: StateFlow<List<LoggedMealEntry>> = _loggedMeals.asStateFlow()

    private val _waterDrankMl = MutableStateFlow(0)
    val waterDrankMl: StateFlow<Int> = _waterDrankMl.asStateFlow()

    private val _activityRecord = MutableStateFlow(DailyActivityRecord(0, 0, "Not synced"))
    val activityRecord: StateFlow<DailyActivityRecord> = _activityRecord.asStateFlow()

    private val _dailyHistory = MutableStateFlow<List<DailyCalorieHistoryItem>>(emptyList())
    val dailyHistory: StateFlow<List<DailyCalorieHistoryItem>> = _dailyHistory.asStateFlow()

    /**
     * Initializes the SQLite relational database (`nutritrack.db`) and restores active session.
     */
    fun init(context: Context) {
        if (isInitialized) return
        isInitialized = true
        val helper = CalorieDatabaseHelper(context)
        dbHelper = helper
        helper.migrateLegacyPrefsIfNeeded()

        val activeEmail = helper.getActiveUserEmail()
        if (activeEmail != null) {
            val record = helper.getUserRecord(activeEmail)
            if (record != null) {
                loadUserState(record.user)
            }
        }
    }

    /**
     * Switches active viewing date (e.g., today or past day from history)
     */
    fun selectDate(dateKey: String) {
        _selectedDateKey.value = dateKey
        val user = _currentUser.value ?: return
        val helper = dbHelper ?: return
        _loggedMeals.value = helper.getMealsForDate(user.email, dateKey)
        _waterDrankMl.value = helper.getWaterForDate(user.email, dateKey)
        _activityRecord.value = helper.getActivityForDate(user.email, dateKey)
    }

    fun signUp(email: String, pass: String, name: String): Result<User> {
        val trimmedEmail = email.trim().lowercase()
        if (!EMAIL_REGEX.matches(trimmedEmail)) {
            return Result.failure(IllegalArgumentException("Please enter a valid email address"))
        }
        if (pass.length < 6) {
            return Result.failure(IllegalArgumentException("Password must be at least 6 characters"))
        }
        if (name.isBlank()) {
            return Result.failure(IllegalArgumentException("Please enter your name"))
        }

        val helper = dbHelper
        if (helper != null) {
            if (helper.getUserRecord(trimmedEmail) != null) {
                return Result.failure(IllegalArgumentException("An account with this email already exists. Please Sign In."))
            }
            val newUser = User(email = trimmedEmail, name = name.trim(), isProfileComplete = false)
            helper.upsertUser(newUser, passwordHash = pass, authProvider = "EMAIL")
            helper.setActiveUserEmail(trimmedEmail)
            loadUserState(newUser)
            return Result.success(newUser)
        } else {
            if (memoryUsers.containsKey(trimmedEmail)) {
                return Result.failure(IllegalArgumentException("An account with this email already exists. Please Sign In."))
            }
            val newUser = User(email = trimmedEmail, name = name.trim(), isProfileComplete = false)
            memoryUsers[trimmedEmail] = Pair(pass, newUser)
            loadUserState(newUser)
            return Result.success(newUser)
        }
    }

    fun signIn(email: String, pass: String): Result<User> {
        val trimmedEmail = email.trim().lowercase()
        val helper = dbHelper
        if (helper != null) {
            val record = helper.getUserRecord(trimmedEmail)
                ?: return Result.failure(IllegalArgumentException("No account found for $trimmedEmail. Please Sign Up first."))
            if (record.passwordHash == GOOGLE_OAUTH_MARKER) {
                return Result.failure(IllegalArgumentException("This account uses Google Sign-In. Please tap 'Continue with Google'."))
            }
            if (record.passwordHash != pass) {
                return Result.failure(IllegalArgumentException("Incorrect password. Please try again."))
            }
            helper.setActiveUserEmail(trimmedEmail)
            loadUserState(record.user)
            return Result.success(record.user)
        } else {
            val entry = memoryUsers[trimmedEmail]
                ?: return Result.failure(IllegalArgumentException("No account found for $trimmedEmail. Please Sign Up first."))
            if (entry.first != pass) {
                return Result.failure(IllegalArgumentException("Incorrect password. Please try again."))
            }
            loadUserState(entry.second)
            return Result.success(entry.second)
        }
    }

    fun signInWithGoogle(googleEmail: String, googleName: String = ""): Result<User> {
        val trimmedEmail = googleEmail.trim().lowercase()
        if (trimmedEmail.isBlank() || !EMAIL_REGEX.matches(trimmedEmail)) {
            return Result.failure(IllegalArgumentException("Invalid Google email address"))
        }

        val helper = dbHelper
        if (helper != null) {
            val existing = helper.getUserRecord(trimmedEmail)
            if (existing != null) {
                val cleanIncoming = googleName.trim()
                val userToLoad = if (cleanIncoming.isNotBlank() && existing.user.name.isBlank()) {
                    val updated = existing.user.copy(name = cleanIncoming)
                    helper.upsertUser(updated, existing.passwordHash, existing.authProvider)
                    updated
                } else {
                    existing.user
                }
                helper.setActiveUserEmail(trimmedEmail)
                loadUserState(userToLoad)
                return Result.success(userToLoad)
            }

            val derivedName = deriveDisplayName(trimmedEmail, googleName)
            val newUser = User(email = trimmedEmail, name = derivedName, isProfileComplete = false)
            helper.upsertUser(newUser, passwordHash = GOOGLE_OAUTH_MARKER, authProvider = "GOOGLE")
            helper.setActiveUserEmail(trimmedEmail)
            loadUserState(newUser)
            return Result.success(newUser)
        } else {
            val existing = memoryUsers[trimmedEmail]
            if (existing != null) {
                loadUserState(existing.second)
                return Result.success(existing.second)
            }
            val newUser = User(email = trimmedEmail, name = deriveDisplayName(trimmedEmail, googleName), isProfileComplete = false)
            memoryUsers[trimmedEmail] = Pair(GOOGLE_OAUTH_MARKER, newUser)
            loadUserState(newUser)
            return Result.success(newUser)
        }
    }

    fun signOut() {
        dbHelper?.setActiveUserEmail(null)
        _currentUser.value = null
        _dietChart.value = null
        _loggedMeals.value = emptyList()
        _waterDrankMl.value = 0
        _activityRecord.value = DailyActivityRecord(0, 0, "Not synced")
        _dailyHistory.value = emptyList()
    }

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

        val helper = dbHelper
        if (helper != null) {
            helper.saveUserProfile(updatedUser.email, finalName, profile, targets)
            helper.setActiveUserEmail(updatedUser.email)
        } else {
            val key = updatedUser.email.lowercase()
            memoryUsers[key] = Pair(memoryUsers[key]?.first ?: "local", updatedUser)
        }

        return chart
    }

    fun logMeal(entry: LoggedMealEntry) {
        val dateKey = _selectedDateKey.value
        val user = _currentUser.value
        val helper = dbHelper
        if (helper != null && user != null) {
            helper.insertMealLog(user.email, dateKey, entry)
            _loggedMeals.value = helper.getMealsForDate(user.email, dateKey)
            _dailyHistory.value = helper.getRecentDailyHistory(user.email)
        } else {
            val current = _loggedMeals.value.toMutableList()
            current.add(0, entry)
            _loggedMeals.value = current
        }
    }

    fun deleteMeal(id: String) {
        val dateKey = _selectedDateKey.value
        val user = _currentUser.value
        val helper = dbHelper
        if (helper != null && user != null) {
            helper.deleteMealLog(id)
            _loggedMeals.value = helper.getMealsForDate(user.email, dateKey)
            _dailyHistory.value = helper.getRecentDailyHistory(user.email)
        } else {
            _loggedMeals.value = _loggedMeals.value.filter { it.id != id }
        }
    }

    fun addWater(ml: Int = 250) {
        val newTotal = _waterDrankMl.value + ml
        _waterDrankMl.value = newTotal
        val user = _currentUser.value ?: return
        dbHelper?.saveWaterForDate(user.email, _selectedDateKey.value, newTotal)
    }

    fun resetWater() {
        _waterDrankMl.value = 0
        val user = _currentUser.value ?: return
        dbHelper?.saveWaterForDate(user.email, _selectedDateKey.value, 0)
    }

    fun updateBurnedCalories(
        caloriesKcal: Int,
        steps: Int = _activityRecord.value.steps,
        sourceLabel: String = "Da Fit / Walking",
        addToExisting: Boolean = false
    ) {
        val current = _activityRecord.value
        val newBurn = if (addToExisting) (current.burnedCalories + caloriesKcal) else caloriesKcal
        val newSteps = if (addToExisting && steps > 0 && current.steps > 0) (current.steps + steps) else steps
        val updated = DailyActivityRecord(
            burnedCalories = newBurn.coerceAtLeast(0),
            steps = newSteps.coerceAtLeast(0),
            sourceLabel = sourceLabel
        )
        _activityRecord.value = updated
        val user = _currentUser.value ?: return
        dbHelper?.saveActivityForDate(
            user.email,
            _selectedDateKey.value,
            updated.burnedCalories,
            updated.steps,
            updated.sourceLabel
        )
    }

    fun resetBurnedCalories() {
        val reset = DailyActivityRecord(0, 0, "Not synced")
        _activityRecord.value = reset
        val user = _currentUser.value ?: return
        dbHelper?.saveActivityForDate(user.email, _selectedDateKey.value, 0, 0, "Not synced")
    }

    fun getCachedFoodNutrition(key: String): FoodItem? {
        return dbHelper?.getCachedFoodNutrition(key)
    }

    fun cacheFoodNutrition(key: String, food: FoodItem) {
        dbHelper?.cacheFoodNutrition(key, food)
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
        var totalFiber = 0f
        var totalSugar = 0f
        var totalSodium = 0f
        var totalPotassium = 0f
        var totalCalcium = 0f
        var totalIron = 0f
        var totalVitC = 0f

        for (meal in _loggedMeals.value) {
            totalCal += meal.calories
            totalProt += meal.proteinGrams
            totalCarb += meal.carbsGrams
            totalFat += meal.fatGrams
            totalFiber += meal.fiberGrams
            totalSugar += meal.sugarGrams
            totalSodium += meal.sodiumMg
            totalPotassium += meal.potassiumMg
            totalCalcium += meal.calciumMg
            totalIron += meal.ironMg
            totalVitC += meal.vitaminCMg
        }

        val activity = _activityRecord.value
        val burned = activity.burnedCalories
        val effectiveGoal = targetCal + burned

        return DailySummary(
            totalCalories = totalCal,
            burnedCalories = burned,
            netCalories = totalCal - burned,
            targetCalories = targetCal,
            remainingCalories = (effectiveGoal - totalCal).coerceAtLeast(0),
            stepsCount = activity.steps,
            activitySourceLabel = activity.sourceLabel,
            totalProtein = totalProt,
            targetProtein = targetProt,
            totalCarbs = totalCarb,
            targetCarbs = targetCarb,
            totalFat = totalFat,
            targetFat = targetFat,
            totalFiberGrams = totalFiber,
            totalSugarGrams = totalSugar,
            totalSodiumMg = totalSodium,
            totalPotassiumMg = totalPotassium,
            totalCalciumMg = totalCalcium,
            totalIronMg = totalIron,
            totalVitaminCMg = totalVitC,
            waterDrankMl = _waterDrankMl.value,
            targetWaterMl = targetWater
        )
    }

    private fun loadUserState(user: User) {
        val todayKey = CalorieDatabaseHelper.todayDateKey()
        _selectedDateKey.value = todayKey
        _currentUser.value = user
        _dietChart.value = if (user.profile != null && user.targets != null) {
            NutritionCalculator.generateDietChart(user.profile, user.targets)
        } else null

        val helper = dbHelper
        if (helper != null) {
            _loggedMeals.value = helper.getMealsForDate(user.email, todayKey)
            _waterDrankMl.value = helper.getWaterForDate(user.email, todayKey)
            _activityRecord.value = helper.getActivityForDate(user.email, todayKey)
            _dailyHistory.value = helper.getRecentDailyHistory(user.email)
        } else {
            _loggedMeals.value = emptyList()
            _waterDrankMl.value = 0
            _activityRecord.value = DailyActivityRecord(0, 0, "Not synced")
            _dailyHistory.value = emptyList()
        }
    }

    private fun deriveDisplayName(email: String, suppliedName: String): String {
        if (suppliedName.isNotBlank()) return suppliedName.trim()
        return email.substringBefore("@")
            .split('.', '_', '-')
            .filter { it.isNotBlank() }
            .joinToString(" ") { part -> part.replaceFirstChar { it.uppercase() } }
            .ifBlank { "Google User" }
    }

    companion object {
        private const val GOOGLE_OAUTH_MARKER = "google_oauth"
        private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
        val instance by lazy { CalorieAppRepository() }
    }
}
