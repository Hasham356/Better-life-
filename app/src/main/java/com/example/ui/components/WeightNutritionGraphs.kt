package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.FoodLogEntry
import com.example.data.model.MealType
import com.example.data.model.WeightGoalMode
import com.example.data.model.WellnessEstimate
import com.example.ui.theme.CleanEmerald
import com.example.ui.theme.InkBlack
import com.example.ui.theme.MutedInk
import com.example.ui.theme.PastelLemon
import com.example.ui.theme.PastelMint
import com.example.ui.theme.PastelMist
import com.example.ui.theme.PastelPeach
import com.example.ui.theme.PastelSky
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftBorder
import com.example.ui.theme.SoftCrimson
import com.example.ui.theme.SoftCrimsonBg
import com.example.ui.theme.SoftStone
import com.example.ui.theme.SoftTrack
import com.example.ui.theme.WarmGold
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun WeightClosenessCard(
    currentWeightKg: Double,
    startingWeightKg: Double,
    targetWeightKg: Double,
    estimate: WellnessEstimate,
    targetDateLabel: String,
    onOpenQuickWeighIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val startKg = if (startingWeightKg > 0.0) startingWeightKg else currentWeightKg
    val kgRemaining = abs(currentWeightKg - targetWeightKg)
    val totalSpan = abs(startKg - targetWeightKg)
    val closenessRatio = when {
        kgRemaining <= 0.2 -> 1f
        totalSpan >= 0.3 -> ((totalSpan - kgRemaining) / totalSpan).toFloat().coerceIn(0.05f, 1f)
        else -> 0.12f
    }
    val animatedCloseness by animateFloatAsState(
        targetValue = closenessRatio,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 200f),
        label = "weight_closeness_ratio",
    )

    val cardBg = when (estimate.mode) {
        WeightGoalMode.LOSS -> PastelSky
        WeightGoalMode.GAIN -> PastelPeach
        WeightGoalMode.MAINTAIN -> PastelMint
    }
    val deltaDone = abs(startKg - currentWeightKg)
    val weeksRounded = estimate.estimatedWeeks.roundToInt().coerceAtLeast(1)

    Card(
        colors = CardDefaults.cardColors(containerColor = cardBg),
        shape = RoundedCornerShape(28.dp),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = painterResource(
                            id = when (estimate.mode) {
                                WeightGoalMode.LOSS -> R.drawable.vec_trending_down
                                WeightGoalMode.GAIN -> R.drawable.vec_trending_up
                                WeightGoalMode.MAINTAIN -> R.drawable.vec_target
                            }
                        ),
                        contentDescription = null,
                        tint = InkBlack,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "TARGET WEIGHT PROGRESS",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = InkBlack.copy(alpha = 0.72f),
                    )
                }

                OutlinedButton(
                    onClick = onOpenQuickWeighIn,
                    border = BorderStroke(1.2.dp, InkBlack),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("quick_weigh_in_button"),
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.vec_plus),
                        contentDescription = null,
                        tint = InkBlack,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Log Weight", color = InkBlack, style = MaterialTheme.typography.labelMedium)
                }
            }

            // Big Current vs Target + Distance Headline
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                WeightValueTile(
                    label = "CURRENT WEIGHT",
                    value = "${formatWeightKg(currentWeightKg)} kg",
                    highlight = false,
                    modifier = Modifier.weight(1f),
                )
                WeightValueTile(
                    label = "TARGET WEIGHT",
                    value = "${formatWeightKg(targetWeightKg)} kg",
                    highlight = true,
                    modifier = Modifier.weight(1f),
                )
            }

            // Clear closeness statement & visual milestone track
            Surface(
                color = PureWhite.copy(alpha = 0.86f),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (kgRemaining <= 0.2) {
                                    "You reached your target weight!"
                                } else {
                                    "${formatWeightKg(kgRemaining)} kg away from target"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = InkBlack,
                                modifier = Modifier.testTag("weight_closeness_text"),
                            )
                            Text(
                                text = if (estimate.mode == WeightGoalMode.MAINTAIN) {
                                    "BMI ${String.format(Locale.US, "%.1f", estimate.bmi)} • Steady maintenance mode"
                                } else {
                                    val movedLabel = if (deltaDone >= 0.2) {
                                        "${formatWeightKg(deltaDone)} kg moved • "
                                    } else ""
                                    "$movedLabel~$weeksRounded weeks (${estimate.estimatedDays}d) • Est. $targetDateLabel"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedInk,
                            )
                        }

                        Surface(
                            color = if (kgRemaining <= 0.2) CleanEmerald else InkBlack,
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Text(
                                text = "${(closenessRatio * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = PureWhite,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }

                    // Milestone Closeness Gauge Track
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(22.dp)
                    ) {
                        val barH = 8.dp.toPx()
                        val cy = size.height / 2f
                        val startX = 8.dp.toPx()
                        val endX = size.width - 8.dp.toPx()
                        val span = (endX - startX).coerceAtLeast(1f)
                        val markerX = startX + span * animatedCloseness

                        drawRoundRect(
                            color = SoftTrack,
                            topLeft = Offset(startX, cy - barH / 2f),
                            size = Size(span, barH),
                            cornerRadius = CornerRadius(barH / 2f, barH / 2f),
                        )
                        drawRoundRect(
                            color = if (kgRemaining <= 0.2) CleanEmerald else InkBlack,
                            topLeft = Offset(startX, cy - barH / 2f),
                            size = Size((markerX - startX).coerceAtLeast(barH), barH),
                            cornerRadius = CornerRadius(barH / 2f, barH / 2f),
                        )
                        drawCircle(
                            color = CleanEmerald,
                            radius = 6.dp.toPx(),
                            center = Offset(endX, cy),
                        )
                        drawCircle(
                            color = PureWhite,
                            radius = 7.dp.toPx(),
                            center = Offset(markerX, cy),
                        )
                        drawCircle(
                            color = InkBlack,
                            radius = 7.dp.toPx(),
                            center = Offset(markerX, cy),
                            style = Stroke(width = 2.5.dp.toPx()),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Start: ${formatWeightKg(startKg)} kg",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedInk,
                        )
                        Text(
                            text = "Now: ${formatWeightKg(currentWeightKg)} kg",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = InkBlack,
                        )
                        Text(
                            text = "Goal: ${formatWeightKg(targetWeightKg)} kg",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = CleanEmerald,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WeightValueTile(
    label: String,
    value: String,
    highlight: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = if (highlight) InkBlack else PureWhite.copy(alpha = 0.88f),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (highlight) PureWhite.copy(alpha = 0.72f) else MutedInk,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = if (highlight) PureWhite else InkBlack,
            )
        }
    }
}

@Composable
fun DailyCalorieBudgetCard(
    dailyTargetCalories: Int,
    consumedCalories: Int,
    maintenanceCalories: Int,
    bmrCalories: Int,
    mode: WeightGoalMode,
    dailyDelta: Int,
    modifier: Modifier = Modifier,
) {
    val remaining = dailyTargetCalories - consumedCalories
    val isOver = remaining < 0
    val ratio = if (dailyTargetCalories > 0) {
        (consumedCalories.toFloat() / dailyTargetCalories.toFloat()).coerceIn(0f, 1.25f)
    } else 0f
    val animatedSweep by animateFloatAsState(
        targetValue = (ratio.coerceIn(0f, 1f)) * 280f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 200f),
        label = "calorie_budget_sweep",
    )

    Card(
        colors = CardDefaults.cardColors(containerColor = PastelLemon),
        shape = RoundedCornerShape(28.dp),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = painterResource(id = R.drawable.vec_utensils),
                        contentDescription = null,
                        tint = InkBlack,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "TODAY'S CALORIE BUDGET",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = InkBlack.copy(alpha = 0.72f),
                    )
                }
                Surface(
                    color = if (isOver) SoftCrimsonBg else PureWhite.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text(
                        text = if (isOver) "Over by ${-remaining} kcal" else "$remaining kcal needed",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isOver) SoftCrimson else CleanEmerald,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.size(142.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val pad = 12.dp.toPx()
                        val arcSize = Size(size.width - pad * 2, size.height - pad * 2)
                        val topLeft = Offset(pad, pad)
                        drawArc(
                            color = InkBlack.copy(alpha = 0.12f),
                            startAngle = 130f,
                            sweepAngle = 280f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round),
                        )
                        drawArc(
                            color = if (isOver) SoftCrimson else InkBlack,
                            startAngle = 130f,
                            sweepAngle = animatedSweep.coerceAtLeast(10f),
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (isOver) "+${-remaining}" else "$remaining",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isOver) SoftCrimson else InkBlack,
                            modifier = Modifier.testTag("remaining_calories_text"),
                        )
                        Text(
                            text = if (isOver) "kcal over" else "kcal left",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedInk,
                        )
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BudgetRowStat(label = "Daily Goal", value = "$dailyTargetCalories kcal")
                    BudgetRowStat(label = "Eaten Today", value = "$consumedCalories kcal")
                    BudgetRowStat(
                        label = if (isOver) "Over Target" else "Still Needed",
                        value = if (isOver) "${-remaining} kcal" else "$remaining kcal",
                        accent = if (isOver) SoftCrimson else CleanEmerald,
                    )
                }
            }

            Text(
                text = when (mode) {
                    WeightGoalMode.LOSS -> "Includes -$dailyDelta kcal deficit • Maintenance $maintenanceCalories • BMR $bmrCalories"
                    WeightGoalMode.GAIN -> "Includes +$dailyDelta kcal surplus • Maintenance $maintenanceCalories • BMR $bmrCalories"
                    WeightGoalMode.MAINTAIN -> "Balanced intake • Maintenance $maintenanceCalories • BMR $bmrCalories"
                },
                style = MaterialTheme.typography.bodySmall,
                color = InkBlack.copy(alpha = 0.72f),
            )
        }
    }
}

@Composable
private fun BudgetRowStat(
    label: String,
    value: String,
    accent: Color = InkBlack,
) {
    Surface(
        color = PureWhite.copy(alpha = 0.8f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = label, style = MaterialTheme.typography.labelMedium, color = MutedInk)
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = accent,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FoodLoggerCard(
    isAnalyzing: Boolean,
    statusMessage: String,
    onLogFood: (description: String, mealType: MealType) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedMeal by remember { mutableStateOf(defaultMealForHour()) }
    var foodText by remember { mutableStateOf("") }
    var wasAnalyzing by remember { mutableStateOf(false) }

    LaunchedEffect(isAnalyzing) {
        if (wasAnalyzing && !isAnalyzing) {
            foodText = ""
        }
        wasAnalyzing = isAnalyzing
    }

    val quickFoods = remember {
        listOf(
            "2 boiled eggs & whole wheat toast",
            "Oatmeal with banana & honey",
            "Grilled chicken rice bowl",
            "Greek yogurt with berries",
        )
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.2.dp, SoftBorder),
        shape = RoundedCornerShape(26.dp),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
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
                        tint = InkBlack,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "LOG FOOD & AUTO-DETECT MACROS",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = InkBlack,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                MealType.entries.forEach { meal ->
                    val selected = selectedMeal == meal
                    FilterChip(
                        selected = selected,
                        onClick = { selectedMeal = meal },
                        label = { Text(meal.label, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = SoftStone,
                            labelColor = InkBlack,
                            selectedContainerColor = InkBlack,
                            selectedLabelColor = PureWhite,
                        ),
                        modifier = Modifier.testTag("meal_chip_${meal.key}"),
                    )
                }
            }

            OutlinedTextField(
                value = foodText,
                onValueChange = { if (it.length <= 240) foodText = it },
                label = { Text("What did you eat?") },
                placeholder = { Text("e.g. 2 eggs, avocado toast, latte") },
                enabled = !isAnalyzing,
                maxLines = 3,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = InkBlack,
                    unfocusedBorderColor = SoftBorder,
                    focusedLabelColor = InkBlack,
                    unfocusedLabelColor = MutedInk,
                    cursorColor = InkBlack,
                    focusedTextColor = InkBlack,
                    unfocusedTextColor = InkBlack,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("food_description_input"),
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                quickFoods.forEach { suggestion ->
                    Surface(
                        onClick = { if (!isAnalyzing) foodText = suggestion },
                        color = SoftStone,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, SoftBorder),
                    ) {
                        Text(
                            text = "+ $suggestion",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkBlack,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            Button(
                onClick = { onLogFood(foodText, selectedMeal) },
                enabled = !isAnalyzing && foodText.trim().length >= 2,
                colors = ButtonDefaults.buttonColors(
                    containerColor = InkBlack,
                    contentColor = PureWhite,
                    disabledContainerColor = SoftBorder,
                    disabledContentColor = MutedInk,
                ),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("log_food_button"),
            ) {
                if (isAnalyzing) {
                    CircularProgressIndicator(
                        color = PureWhite,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = statusMessage.ifBlank { "Calculating calories & macros..." },
                        style = MaterialTheme.typography.labelLarge,
                    )
                } else {
                    Icon(
                        painter = painterResource(id = R.drawable.vec_plus),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Detect Calories & Log Meal", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
fun MacroBreakdownGraphCard(
    consumedProtein: Int,
    consumedCarbs: Int,
    consumedFat: Int,
    consumedFiber: Int,
    targetProtein: Int,
    targetCarbs: Int,
    targetFat: Int,
    modifier: Modifier = Modifier,
) {
    val actualCals = consumedProtein * 4 + consumedCarbs * 4 + consumedFat * 9
    val hasLogged = actualCals > 0
    val pCals = if (hasLogged) consumedProtein * 4f else targetProtein * 4f
    val cCals = if (hasLogged) consumedCarbs * 4f else targetCarbs * 4f
    val fCals = if (hasLogged) consumedFat * 9f else targetFat * 9f
    val totalCals = (pCals + cCals + fCals).coerceAtLeast(1f)

    val pSweep by animateFloatAsState(
        targetValue = (pCals / totalCals) * 360f,
        animationSpec = tween(700, easing = FastOutSlowInEasing),
        label = "donut_protein",
    )
    val cSweep by animateFloatAsState(
        targetValue = (cCals / totalCals) * 360f,
        animationSpec = tween(700, easing = FastOutSlowInEasing),
        label = "donut_carbs",
    )
    val fSweep by animateFloatAsState(
        targetValue = (fCals / totalCals) * 360f,
        animationSpec = tween(700, easing = FastOutSlowInEasing),
        label = "donut_fat",
    )

    Card(
        colors = CardDefaults.cardColors(containerColor = SoftStone),
        shape = RoundedCornerShape(26.dp),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (hasLogged) "Today's Macros vs Goal" else "Macro Split & Targets",
                    style = MaterialTheme.typography.titleLarge,
                    color = InkBlack,
                )
                Surface(
                    color = PastelMint,
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text(
                        text = "Fiber ${consumedFiber}g",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = InkBlack,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.size(116.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeW = 14.dp.toPx()
                        val pad = strokeW / 2f + 4.dp.toPx()
                        val arcSize = Size(size.width - pad * 2, size.height - pad * 2)
                        val topLeft = Offset(pad, pad)

                        var start = -90f
                        drawArc(
                            color = InkBlack,
                            startAngle = start,
                            sweepAngle = pSweep.coerceAtLeast(4f),
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Butt),
                        )
                        start += pSweep
                        drawArc(
                            color = CleanEmerald,
                            startAngle = start,
                            sweepAngle = cSweep.coerceAtLeast(4f),
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Butt),
                        )
                        start += cSweep
                        drawArc(
                            color = WarmGold,
                            startAngle = start,
                            sweepAngle = fSweep.coerceAtLeast(4f),
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Butt),
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (hasLogged) "${consumedProtein + consumedCarbs + consumedFat}g" else "Target",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = InkBlack,
                        )
                        Text(
                            text = if (hasLogged) "macros" else "split",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedInk,
                        )
                    }
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MacroTargetBar(
                        label = "Protein",
                        eatenGrams = consumedProtein,
                        targetGrams = targetProtein,
                        accentColor = InkBlack,
                    )
                    MacroTargetBar(
                        label = "Carbs",
                        eatenGrams = consumedCarbs,
                        targetGrams = targetCarbs,
                        accentColor = CleanEmerald,
                    )
                    MacroTargetBar(
                        label = "Fats",
                        eatenGrams = consumedFat,
                        targetGrams = targetFat,
                        accentColor = WarmGold,
                    )
                }
            }
        }
    }
}

@Composable
private fun MacroTargetBar(
    label: String,
    eatenGrams: Int,
    targetGrams: Int,
    accentColor: Color,
) {
    val safeTarget = targetGrams.coerceAtLeast(1)
    val ratio = (eatenGrams.toFloat() / safeTarget.toFloat()).coerceIn(0f, 1f)
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(text = label, style = MaterialTheme.typography.labelMedium, color = InkBlack)
            Text(
                text = "${eatenGrams}g / ${targetGrams}g",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = InkBlack,
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        AnimatedStatBar(
            progress = ratio.coerceAtLeast(0.03f),
            accentColor = accentColor,
            trackColor = SoftBorder,
            height = 7.dp,
        )
    }
}

@Composable
fun WeeklyCalorieBarChartCard(
    foodLogs: List<FoodLogEntry>,
    todayDateKey: String,
    dailyTargetCalories: Int,
    modifier: Modifier = Modifier,
) {
    val daySlots = remember(foodLogs, todayDateKey) {
        val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val dayCharFmt = SimpleDateFormat("EEEEE", Locale.US)
        val totalsByDay = foodLogs.groupBy { it.dateKey }.mapValues { (_, list) -> list.sumOf { it.calories }.toInt() }
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -6)
        (0..6).map {
            val key = keyFmt.format(cal.time)
            val label = dayCharFmt.format(cal.time)
            val cals = totalsByDay[key] ?: 0
            cal.add(Calendar.DAY_OF_YEAR, 1)
            Triple(label, cals, key == todayDateKey)
        }
    }

    val maxVal = maxOf(
        dailyTargetCalories,
        daySlots.maxOfOrNull { it.second } ?: 0,
        1000,
    )

    Card(
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, SoftBorder),
        shape = RoundedCornerShape(24.dp),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "7-DAY CALORIE INTAKE",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MutedInk,
                )
                Text(
                    text = "Goal: $dailyTargetCalories kcal",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = InkBlack,
                )
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
            ) {
                val topPad = 10.dp.toPx()
                val bottomPad = 6.dp.toPx()
                val chartH = (size.height - topPad - bottomPad).coerceAtLeast(10f)
                val targetY = topPad + chartH * (1f - (dailyTargetCalories.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f))

                // Dashed goal line
                drawLine(
                    color = CleanEmerald,
                    start = Offset(0f, targetY),
                    end = Offset(size.width, targetY),
                    strokeWidth = 1.6.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
                )

                val slotW = size.width / 7f
                val barW = (slotW * 0.46f).coerceAtMost(28.dp.toPx())

                daySlots.forEachIndexed { idx, (_, cals, isToday) ->
                    val centerX = slotW * idx + slotW / 2f
                    val barRatio = (cals.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                    val barH = (chartH * barRatio).coerceAtLeast(6.dp.toPx())
                    val barTop = topPad + chartH - barH

                    val barColor = when {
                        cals == 0 -> SoftTrack
                        cals > dailyTargetCalories * 1.12 -> SoftCrimson
                        isToday -> InkBlack
                        else -> PastelSky
                    }
                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(centerX - barW / 2f, barTop),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround,
            ) {
                daySlots.forEach { (label, cals, isToday) ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                            color = if (isToday) InkBlack else MutedInk,
                        )
                        Text(
                            text = if (cals > 0) "${cals}" else "-",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isToday) InkBlack else MutedInk,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LoggedFoodEntryCard(
    entry: FoodLogEntry,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val mealType = MealType.fromKey(entry.mealType)
    val badgeColor = when (mealType) {
        MealType.BREAKFAST -> PastelLemon
        MealType.LUNCH -> PastelMint
        MealType.DINNER -> PastelPeach
        MealType.SNACK -> PastelMist
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, SoftBorder),
        shape = RoundedCornerShape(22.dp),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                color = badgeColor,
                shape = CircleShape,
                modifier = Modifier.size(44.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(
                            id = when (mealType) {
                                MealType.BREAKFAST -> R.drawable.vec_sun
                                MealType.LUNCH -> R.drawable.vec_sun_high
                                MealType.DINNER -> R.drawable.vec_moon
                                MealType.SNACK -> R.drawable.vec_utensils
                            }
                        ),
                        contentDescription = mealType.label,
                        tint = InkBlack,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = entry.mealName.ifBlank { entry.foodDescription },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = InkBlack,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (entry.nutritionTag.isNotBlank()) {
                        Surface(color = SoftStone, shape = RoundedCornerShape(8.dp)) {
                            Text(
                                text = entry.nutritionTag,
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedInk,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "P ${entry.proteinGrams}g • C ${entry.carbsGrams}g • F ${entry.fatGrams}g • Fiber ${entry.fiberGrams}g",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedInk,
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${entry.calories}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = InkBlack,
                )
                Text(
                    text = "kcal",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedInk,
                )
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("delete_food_${entry.id}"),
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.vec_trash),
                    contentDescription = "Remove meal",
                    tint = MutedInk,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

private fun defaultMealForHour(): MealType {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when {
        hour in 5..10 -> MealType.BREAKFAST
        hour in 11..15 -> MealType.LUNCH
        hour in 17..22 -> MealType.DINNER
        else -> MealType.SNACK
    }
}

fun formatWeightKg(value: Double): String {
    return if (value % 1.0 == 0.0) {
        value.toInt().toString()
    } else {
        String.format(Locale.US, "%.1f", value)
    }
}
