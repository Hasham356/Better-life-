package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CommitmentIntensity
import com.example.data.model.FoodLogEntry
import com.example.data.model.GenderOption
import com.example.data.model.MealType
import com.example.data.model.UserProfile
import com.example.data.model.WeightGoalMode
import com.example.data.model.calculateWellnessEstimate
import com.example.ui.components.BodyWellnessVectorIllustration
import com.example.ui.components.DailyCalorieBudgetCard
import com.example.ui.components.FoodLoggerCard
import com.example.ui.components.LoggedFoodEntryCard
import com.example.ui.components.MacroBreakdownGraphCard
import com.example.ui.components.WeeklyCalorieBarChartCard
import com.example.ui.components.WeightClosenessCard
import com.example.ui.components.WeightTrajectoryChart
import com.example.ui.components.formatWeightKg
import com.example.ui.theme.BurgundyMain
import com.example.ui.theme.InkBlack
import com.example.ui.theme.MutedInk
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftBorder
import com.example.ui.theme.SoftStone
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun WeightCaloriesScreen(
    profile: UserProfile,
    foodLogs: List<FoodLogEntry>,
    todayDateKey: String,
    isBusyAction: Boolean,
    isAnalyzingFood: Boolean,
    foodStatus: String,
    hasPersonalKey: Boolean = false,
    onOpenApiKeySetup: () -> Unit = {},
    onLogFood: (description: String, mealType: MealType) -> Unit,
    onDeleteFoodLog: (logId: String) -> Unit,
    onQuickLogWeight: (newWeightKg: Double) -> Unit,
    onUpdateBodyProfile: (
        age: Long,
        gender: GenderOption,
        heightCm: Long,
        weightKg: Double,
        targetWeightKg: Double,
        intensity: CommitmentIntensity,
    ) -> Unit,
) {
    val estimate = remember(
        profile.age,
        profile.gender,
        profile.heightCm,
        profile.weightKg,
        profile.targetWeightKg,
        profile.commitmentIntensity,
    ) {
        calculateWellnessEstimate(
            age = profile.age,
            genderKey = profile.gender,
            heightCm = profile.heightCm,
            weightKg = profile.weightKg,
            targetWeightKg = profile.targetWeightKg,
            intensityKey = profile.commitmentIntensity,
        )
    }

    val targetDateFormatted = remember(estimate.estimatedDays) {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, estimate.estimatedDays)
        SimpleDateFormat("MMM d", Locale.US).format(cal.time)
    }

    val todayFoods = remember(foodLogs, todayDateKey) {
        foodLogs.filter { it.dateKey == todayDateKey }
    }
    val consumedCalories = remember(todayFoods) { todayFoods.sumOf { it.calories }.toInt() }
    val consumedProtein = remember(todayFoods) { todayFoods.sumOf { it.proteinGrams }.toInt() }
    val consumedCarbs = remember(todayFoods) { todayFoods.sumOf { it.carbsGrams }.toInt() }
    val consumedFat = remember(todayFoods) { todayFoods.sumOf { it.fatGrams }.toInt() }
    val consumedFiber = remember(todayFoods) { todayFoods.sumOf { it.fiberGrams }.toInt() }

    var showEditDialog by remember { mutableStateOf(false) }
    var showWeighInDialog by remember { mutableStateOf(false) }
    var waterGlasses by remember { mutableIntStateOf(4) }

    val modeLabel = when (estimate.mode) {
        WeightGoalMode.LOSS -> "WEIGHT LOSS PLAN"
        WeightGoalMode.GAIN -> "WEIGHT GAIN PLAN"
        WeightGoalMode.MAINTAIN -> "MAINTENANCE PLAN"
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp),
        contentPadding = PaddingValues(top = 14.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            Row(
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = modeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedInk,
                    )
                    Text(
                        text = "Weight & Calories",
                        style = MaterialTheme.typography.headlineLarge,
                        color = InkBlack,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    androidx.compose.material3.IconButton(
                        onClick = onOpenApiKeySetup,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .background(if (hasPersonalKey) BurgundyMain else SoftStone)
                            .testTag("wellness_apikey_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Key,
                            contentDescription = if (hasPersonalKey) "Personal AI Key Connected" else "Setup Free AI Key",
                            tint = if (hasPersonalKey) PureWhite else InkBlack,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    OutlinedButton(
                        onClick = { showEditDialog = true },
                        border = BorderStroke(1.2.dp, InkBlack),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.testTag("edit_body_stats_button"),
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.vec_scale),
                            contentDescription = null,
                            tint = InkBlack,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Edit Stats", color = InkBlack, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        // Animated black-and-white vector hero illustration
        item {
            BodyWellnessVectorIllustration(
                isWeightLoss = estimate.mode == WeightGoalMode.LOSS,
                isMaintain = estimate.mode == WeightGoalMode.MAINTAIN,
                height = 146.dp,
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxWidth(),
            )
        }

        // 1. Current vs Target Weight & Closeness Gauge + Quick Log Weight
        item {
            WeightClosenessCard(
                currentWeightKg = profile.weightKg,
                startingWeightKg = profile.startingWeightKg,
                targetWeightKg = profile.targetWeightKg,
                estimate = estimate,
                targetDateLabel = targetDateFormatted,
                onOpenQuickWeighIn = { showWeighInDialog = true },
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxWidth(),
            )
        }

        // 2. Daily Calorie Budget Ring: Eaten vs Needed Remaining
        item {
            DailyCalorieBudgetCard(
                dailyTargetCalories = estimate.dailyTargetCalories,
                consumedCalories = consumedCalories,
                maintenanceCalories = estimate.maintenanceCalories,
                bmrCalories = estimate.bmrCalories,
                mode = estimate.mode,
                dailyDelta = estimate.dailyCalorieDelta,
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxWidth(),
            )
        }

        // 3. Auto-Detect Food & Macro Logger
        item {
            FoodLoggerCard(
                isAnalyzing = isAnalyzingFood,
                statusMessage = foodStatus,
                onLogFood = onLogFood,
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxWidth(),
            )
        }

        // 4. Macro Split Donut Graph + Eaten vs Target Progress Bars
        item {
            MacroBreakdownGraphCard(
                consumedProtein = consumedProtein,
                consumedCarbs = consumedCarbs,
                consumedFat = consumedFat,
                consumedFiber = consumedFiber,
                targetProtein = estimate.proteinGrams,
                targetCarbs = estimate.carbsGrams,
                targetFat = estimate.fatGrams,
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxWidth(),
            )
        }

        // 5. Today's Logged Meals Header
        item {
            Row(
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Today's Meals (${todayFoods.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = InkBlack,
                )
                Text(
                    text = "$consumedCalories / ${estimate.dailyTargetCalories} kcal",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = InkBlack,
                )
            }
        }

        if (todayFoods.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = SoftStone),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .widthIn(max = 620.dp)
                        .fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.vec_utensils),
                            contentDescription = null,
                            tint = InkBlack,
                            modifier = Modifier.size(24.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "No meals logged today yet",
                                style = MaterialTheme.typography.titleSmall,
                                color = InkBlack,
                            )
                            Text(
                                text = "Type what you ate above to auto-calculate calories, protein, carbs, fats, and remaining daily intake.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedInk,
                            )
                        }
                    }
                }
            }
        } else {
            items(todayFoods, key = { it.id }) { entry ->
                LoggedFoodEntryCard(
                    entry = entry,
                    onDelete = { onDeleteFoodLog(entry.id) },
                    modifier = Modifier
                        .widthIn(max = 620.dp)
                        .fillMaxWidth(),
                )
            }
        }

        // 6. 7-Day Calorie Intake vs Target Bar Graph
        item {
            WeeklyCalorieBarChartCard(
                foodLogs = foodLogs,
                todayDateKey = todayDateKey,
                dailyTargetCalories = estimate.dailyTargetCalories,
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxWidth(),
            )
        }

        // 7. Weight Trajectory Bezier Projection Chart
        item {
            WeightTrajectoryChart(
                currentKg = profile.weightKg,
                targetKg = profile.targetWeightKg,
                estimatedWeeks = estimate.estimatedWeeks.roundToInt().coerceAtLeast(1),
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxWidth(),
            )
        }

        // 8. Interactive Daily Hydration Check-In Tracker
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = PureWhite),
                border = BorderStroke(1.4.dp, BurgundyMain),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                painter = painterResource(id = R.drawable.vec_sparkles),
                                contentDescription = null,
                                tint = BurgundyMain,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "DAILY HYDRATION CHECK",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = InkBlack,
                            )
                        }
                        Text(
                            text = "$waterGlasses / 8 glasses",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = BurgundyMain,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        for (cup in 1..8) {
                            val filled = cup <= waterGlasses
                            Surface(
                                onClick = {
                                    waterGlasses = if (waterGlasses == cup) cup - 1 else cup
                                },
                                color = if (filled) BurgundyMain else SoftStone,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, if (filled) BurgundyMain else SoftBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "$cup",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (filled) PureWhite else InkBlack,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 9. Body Profile Summary Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SoftStone),
                border = BorderStroke(1.dp, SoftBorder),
                shape = RoundedCornerShape(26.dp),
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "BODY PROFILE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedInk,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        MetricPill(label = "AGE", value = "${profile.age} yrs", modifier = Modifier.weight(1f))
                        MetricPill(
                            label = "GENDER",
                            value = GenderOption.fromKey(profile.gender).label,
                            modifier = Modifier.weight(1f),
                        )
                        MetricPill(label = "HEIGHT", value = "${profile.heightCm} cm", modifier = Modifier.weight(1f))
                    }
                    Text(
                        text = "Activity level: ${CommitmentIntensity.fromKey(profile.commitmentIntensity).label}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkBlack,
                    )
                }
            }
        }
    }

    if (showWeighInDialog) {
        QuickWeighInDialog(
            currentKg = profile.weightKg,
            targetKg = profile.targetWeightKg,
            isBusy = isBusyAction,
            onDismiss = { showWeighInDialog = false },
            onSave = { newWeight ->
                showWeighInDialog = false
                onQuickLogWeight(newWeight)
            },
        )
    }

    if (showEditDialog) {
        EditBodyStatsDialog(
            profile = profile,
            isBusy = isBusyAction,
            onDismiss = { showEditDialog = false },
            onSave = { age, gender, heightCm, weightKg, targetWeightKg, intensity ->
                showEditDialog = false
                onUpdateBodyProfile(age, gender, heightCm, weightKg, targetWeightKg, intensity)
            },
        )
    }
}

@Composable
private fun MetricPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = PureWhite.copy(alpha = 0.78f),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.Start,
        ) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = MutedInk)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = InkBlack,
            )
        }
    }
}

@Composable
private fun QuickWeighInDialog(
    currentKg: Double,
    targetKg: Double,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit,
) {
    var weightText by remember { mutableStateOf(formatWeightKg(currentKg)) }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        containerColor = PureWhite,
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                text = "Log Today's Weight",
                style = MaterialTheme.typography.titleLarge,
                color = InkBlack,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Target: ${formatWeightKg(targetKg)} kg • Enter your current weight to update how close you are.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedInk,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = {
                            val v = ((weightText.toDoubleOrNull() ?: currentKg) - 0.5).coerceIn(25.0, 350.0)
                            weightText = formatWeightKg(v)
                        },
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text("-0.5", color = InkBlack)
                    }
                    OutlinedTextField(
                        value = weightText,
                        onValueChange = { raw ->
                            val clean = raw.filter { it.isDigit() || it == '.' }
                            if (clean.count { it == '.' } <= 1) weightText = clean.take(5)
                        },
                        label = { Text("Weight kg") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        colors = auricTextFieldColors(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_weight_input"),
                    )
                    OutlinedButton(
                        onClick = {
                            val v = ((weightText.toDoubleOrNull() ?: currentKg) + 0.5).coerceIn(25.0, 350.0)
                            weightText = formatWeightKg(v)
                        },
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text("+0.5", color = InkBlack)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val value = (weightText.toDoubleOrNull() ?: currentKg).coerceIn(25.0, 350.0)
                    onSave(value)
                },
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = InkBlack, contentColor = PureWhite),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("save_quick_weight_button"),
            ) {
                Text("Save Weight")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) {
                Text("Cancel", color = MutedInk)
            }
        },
    )
}

@Composable
private fun EditBodyStatsDialog(
    profile: UserProfile,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        age: Long,
        gender: GenderOption,
        heightCm: Long,
        weightKg: Double,
        targetWeightKg: Double,
        intensity: CommitmentIntensity,
    ) -> Unit,
) {
    var ageText by remember { mutableStateOf(profile.age.toString()) }
    var gender by remember { mutableStateOf(GenderOption.fromKey(profile.gender)) }
    var heightText by remember { mutableStateOf(profile.heightCm.toString()) }
    var weightText by remember { mutableStateOf(formatWeightKg(profile.weightKg)) }
    var targetWeightText by remember { mutableStateOf(formatWeightKg(profile.targetWeightKg)) }
    var intensity by remember { mutableStateOf(CommitmentIntensity.fromKey(profile.commitmentIntensity)) }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        containerColor = PureWhite,
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                text = "Update Body & Weight Stats",
                style = MaterialTheme.typography.titleLarge,
                color = InkBlack,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GenderOption.entries.forEach { option ->
                        val selected = gender == option
                        FilterChip(
                            selected = selected,
                            onClick = { gender = option },
                            label = { Text(option.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = SoftStone,
                                labelColor = InkBlack,
                                selectedContainerColor = InkBlack,
                                selectedLabelColor = PureWhite,
                            ),
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = ageText,
                        onValueChange = { ageText = it.filter { c -> c.isDigit() }.take(3) },
                        label = { Text("Age") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = auricTextFieldColors(),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = heightText,
                        onValueChange = { heightText = it.filter { c -> c.isDigit() }.take(3) },
                        label = { Text("Height cm") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = auricTextFieldColors(),
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = weightText,
                        onValueChange = { raw ->
                            val clean = raw.filter { it.isDigit() || it == '.' }
                            if (clean.count { it == '.' } <= 1) weightText = clean.take(5)
                        },
                        label = { Text("Weight kg") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        colors = auricTextFieldColors(),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = targetWeightText,
                        onValueChange = { raw ->
                            val clean = raw.filter { it.isDigit() || it == '.' }
                            if (clean.count { it == '.' } <= 1) targetWeightText = clean.take(5)
                        },
                        label = { Text("Target kg") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        colors = auricTextFieldColors(),
                        modifier = Modifier.weight(1f),
                    )
                }
                Text("Daily Activity Pace", style = MaterialTheme.typography.labelMedium, color = MutedInk)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CommitmentIntensity.entries.forEach { option ->
                        val selected = intensity == option
                        FilterChip(
                            selected = selected,
                            onClick = { intensity = option },
                            label = {
                                Text(
                                    when (option) {
                                        CommitmentIntensity.STEADY -> "Light"
                                        CommitmentIntensity.AMBITIOUS -> "Steady"
                                        CommitmentIntensity.MONK_MODE -> "All-In"
                                    }
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = SoftStone,
                                labelColor = InkBlack,
                                selectedContainerColor = InkBlack,
                                selectedLabelColor = PureWhite,
                            ),
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val ageVal = (ageText.toLongOrNull() ?: profile.age).coerceIn(13L, 120L)
                    val heightVal = (heightText.toLongOrNull() ?: profile.heightCm).coerceIn(100L, 250L)
                    val weightVal = (weightText.toDoubleOrNull() ?: profile.weightKg).coerceIn(25.0, 350.0)
                    val targetVal = (targetWeightText.toDoubleOrNull() ?: profile.targetWeightKg).coerceIn(25.0, 350.0)
                    onSave(ageVal, gender, heightVal, weightVal, targetVal, intensity)
                },
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = InkBlack, contentColor = PureWhite),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("save_body_stats_button"),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) {
                Text("Cancel", color = MutedInk)
            }
        },
    )
}
