package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Key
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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ai.GeneratedSixtyDayPlan
import com.example.data.ai.PurposeAiService
import com.example.data.model.BadgeEmblemType
import com.example.data.model.BadgeRarity
import com.example.data.model.CommitmentIntensity
import com.example.data.model.GenderOption
import com.example.data.model.UiState
import com.example.data.model.WeightGoalMode
import com.example.data.model.calculateWellnessEstimate
import com.example.ui.components.AnimatedAuraOrb
import com.example.ui.components.BlackCircleActionButton
import com.example.ui.components.BodyWellnessVectorIllustration
import com.example.ui.components.DynamicBadgeCrest
import com.example.ui.components.MindfulFocusHeroIllustration
import com.example.ui.components.OrbitalAmbientBackground
import com.example.ui.theme.BurgundyDeep
import com.example.ui.theme.BurgundyMain
import com.example.ui.theme.BurgundySoftWash
import com.example.ui.theme.InkBlack
import com.example.ui.theme.MutedInk
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftBorder
import com.example.ui.theme.SoftStone
import com.example.ui.theme.SubtleInk
import kotlin.math.roundToInt

private val presetHobbies = listOf(
    "Running", "Drawing", "Reading", "Photography", "Music",
    "Cooking", "Gaming", "Cycling", "Journaling", "Yoga"
)

private val presetValues = listOf(
    "Discipline", "Health", "Creativity", "Focus", "Honesty",
    "Courage", "Growth", "Balance", "Gratitude", "Patience"
)

private val presetInterests = listOf(
    "Fitness", "Coding", "Design", "Mindfulness", "Business",
    "Finance", "Psychology", "Languages", "Writing", "Nutrition"
)

private val presetGoalDays = listOf(20, 30, 40, 60, 90)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    initialName: String,
    planPreviewState: UiState<GeneratedSixtyDayPlan>?,
    generationStatus: String,
    isSavingPlan: Boolean,
    actionError: String?,
    hasPersonalKey: Boolean = false,
    onOpenApiKeySetup: () -> Unit = {},
    onGeneratePlan: (
        displayName: String,
        hobbies: List<String>,
        values: List<String>,
        interests: List<String>,
        mainGoal: String,
        targetDays: Int,
        age: Long,
        gender: GenderOption,
        heightCm: Long,
        weightKg: Double,
        targetWeightKg: Double,
        intensity: CommitmentIntensity,
    ) -> Unit,
    onCommitPlan: (
        displayName: String,
        hobbies: List<String>,
        values: List<String>,
        interests: List<String>,
        mainGoal: String,
        targetDays: Int,
        age: Long,
        gender: GenderOption,
        heightCm: Long,
        weightKg: Double,
        targetWeightKg: Double,
        intensity: CommitmentIntensity,
        plan: GeneratedSixtyDayPlan,
    ) -> Unit,
) {
    var step by remember { mutableIntStateOf(0) }
    var displayName by remember { mutableStateOf(initialName.ifBlank { "" }) }

    val selectedHobbies = remember { mutableStateListOf<String>() }
    var customHobby by remember { mutableStateOf("") }

    val selectedValues = remember { mutableStateListOf<String>() }
    var customValue by remember { mutableStateOf("") }

    val selectedInterests = remember { mutableStateListOf<String>() }
    var customInterest by remember { mutableStateOf("") }

    // Body stats & target weight state (Step 2)
    var ageText by remember { mutableStateOf("25") }
    var gender by remember { mutableStateOf(GenderOption.OTHER) }
    var heightText by remember { mutableStateOf("170") }
    var weightText by remember { mutableStateOf("70") }
    var targetWeightText by remember { mutableStateOf("65") }

    // Main goal & selectable timeline state (Step 3)
    var mainGoal by remember { mutableStateOf("") }
    var targetDays by remember { mutableIntStateOf(60) }
    var intensity by remember { mutableStateOf(CommitmentIntensity.AMBITIOUS) }
    var validationMessage by remember { mutableStateOf<String?>(null) }

    val parsedAge = ageText.toLongOrNull() ?: 25L
    val parsedHeight = heightText.toLongOrNull() ?: 170L
    val parsedWeight = weightText.toDoubleOrNull() ?: 70.0
    val parsedTargetWeight = targetWeightText.toDoubleOrNull() ?: 65.0

    val scrollState = rememberScrollState()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val showingPlanReveal = planPreviewState is UiState.Success

    LaunchedEffect(planPreviewState, validationMessage) {
        if (planPreviewState is UiState.Loading || planPreviewState is UiState.Success) {
            scrollState.animateScrollTo(0)
        } else if (planPreviewState is UiState.Error || validationMessage != null) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    BackHandler(enabled = step > 0 && planPreviewState !is UiState.Loading) {
        if (!showingPlanReveal) {
            focusManager.clearFocus()
            keyboardController?.hide()
            step -= 1
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        OrbitalAmbientBackground()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                if (planPreviewState is UiState.Loading) {
                    GeneratingPlanStage(
                        mainGoal = mainGoal,
                        targetDays = targetDays,
                        generationStatus = generationStatus,
                    )
                } else if (planPreviewState is UiState.Success) {
                    SixtyDayProjectionReveal(
                        plan = planPreviewState.data,
                        mainGoal = mainGoal,
                        targetDays = targetDays,
                        isSaving = isSavingPlan,
                        error = actionError,
                        onBeginJourney = {
                            onCommitPlan(
                                displayName,
                                selectedHobbies.toList(),
                                selectedValues.toList(),
                                selectedInterests.toList(),
                                mainGoal,
                                targetDays,
                                parsedAge.coerceIn(13L, 120L),
                                gender,
                                parsedHeight.coerceIn(100L, 250L),
                                parsedWeight.coerceIn(25.0, 350.0),
                                parsedTargetWeight.coerceIn(25.0, 350.0),
                                intensity,
                                planPreviewState.data,
                            )
                        },
                        onRetry = {
                            onGeneratePlan(
                                displayName,
                                selectedHobbies.toList(),
                                selectedValues.toList(),
                                selectedInterests.toList(),
                                mainGoal,
                                targetDays,
                                parsedAge.coerceIn(13L, 120L),
                                gender,
                                parsedHeight.coerceIn(100L, 250L),
                                parsedWeight.coerceIn(25.0, 350.0),
                                parsedTargetWeight.coerceIn(25.0, 350.0),
                                intensity,
                            )
                        },
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (step > 0) {
                            BlackCircleActionButton(
                                iconRes = R.drawable.vec_arrow_left,
                                contentDescription = "Back",
                                size = 44.dp,
                                onClick = {
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                    validationMessage = null
                                    step -= 1
                                },
                                modifier = Modifier.testTag("onboarding_back_button"),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "STEP ${step + 1} OF 4",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedInk,
                            )
                            Text(
                                text = when (step) {
                                    0 -> "Keep Your Mind Fresh"
                                    1 -> "What Matters to You"
                                    2 -> "Your Body & Weight Goal"
                                    else -> "Your Goal & Timeline"
                                },
                                style = MaterialTheme.typography.headlineLarge,
                                color = InkBlack,
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            onClick = onOpenApiKeySetup,
                            color = if (hasPersonalKey) BurgundyMain else SoftStone,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(
                                1.dp,
                                if (hasPersonalKey) BurgundyDeep else SoftBorder,
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("onboarding_apikey_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Key,
                                    contentDescription = if (hasPersonalKey) "Personal AI Key Connected" else "Setup Free AI Key",
                                    tint = if (hasPersonalKey) PureWhite else InkBlack,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (hasPersonalKey) "Key Active" else "AI Key",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (hasPersonalKey) PureWhite else InkBlack,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    when (step) {
                        0 -> MindfulFocusHeroIllustration(height = 190.dp)
                        2 -> {
                            val liveMode = when {
                                parsedTargetWeight < parsedWeight - 0.2 -> WeightGoalMode.LOSS
                                parsedTargetWeight > parsedWeight + 0.2 -> WeightGoalMode.GAIN
                                else -> WeightGoalMode.MAINTAIN
                            }
                            BodyWellnessVectorIllustration(
                                isWeightLoss = liveMode == WeightGoalMode.LOSS,
                                isMaintain = liveMode == WeightGoalMode.MAINTAIN,
                                height = 148.dp,
                            )
                        }
                        else -> {
                            Surface(
                                color = BurgundyMain,
                                shape = RoundedCornerShape(24.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(InkBlack),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            painter = painterResource(
                                                id = if (step == 1) R.drawable.vec_heart else R.drawable.vec_target
                                            ),
                                            contentDescription = null,
                                            tint = PureWhite,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = if (step == 1) {
                                            "Pick values and interests you care about so every step feels personal."
                                        } else {
                                            "Pick ONE main goal and choose how many days you want. Every 10 days unlocks a road checkpoint."
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = PureWhite,
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    AnimatedContent(targetState = step, label = "onboarding_step") { currentStep ->
                        when (currentStep) {
                            0 -> {
                                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                    OutlinedTextField(
                                        value = displayName,
                                        onValueChange = { displayName = it.take(50) },
                                        label = { Text("Your name") },
                                        placeholder = { Text("Enter your first name or nickname") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(18.dp),
                                        colors = auricTextFieldColors(),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("onboarding_name_input"),
                                    )

                                    Text(
                                        text = "Pick hobbies you enjoy — we blend them into your daily challenges",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = InkBlack,
                                    )

                                    ChipSelectorSection(
                                        presets = presetHobbies,
                                        selected = selectedHobbies,
                                        customInput = customHobby,
                                        onCustomInputChange = { customHobby = it },
                                        placeholder = "Add another hobby...",
                                        tagPrefix = "hobby",
                                    )
                                }
                            }
                            1 -> {
                                Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                                    Text(
                                        text = "Core values you want to live by",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = InkBlack,
                                    )
                                    ChipSelectorSection(
                                        presets = presetValues,
                                        selected = selectedValues,
                                        customInput = customValue,
                                        onCustomInputChange = { customValue = it },
                                        placeholder = "Add a value...",
                                        tagPrefix = "value",
                                    )

                                    Text(
                                        text = "Topics or skills you want to explore",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = InkBlack,
                                    )
                                    ChipSelectorSection(
                                        presets = presetInterests,
                                        selected = selectedInterests,
                                        customInput = customInterest,
                                        onCustomInputChange = { customInterest = it },
                                        placeholder = "Add an interest...",
                                        tagPrefix = "interest",
                                    )
                                }
                            }
                            2 -> {
                                val estimate = calculateWellnessEstimate(
                                    age = parsedAge.coerceIn(13L, 120L),
                                    genderKey = gender.key,
                                    heightCm = parsedHeight.coerceIn(100L, 250L),
                                    weightKg = parsedWeight.coerceIn(25.0, 350.0),
                                    targetWeightKg = parsedTargetWeight.coerceIn(25.0, 350.0),
                                    intensityKey = intensity.key,
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                    Text(
                                        text = "Gender",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = InkBlack,
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        GenderOption.entries.forEach { option ->
                                            val isSelected = gender == option
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = { gender = option },
                                                label = { Text(option.label) },
                                                leadingIcon = {
                                                    Icon(
                                                        painter = painterResource(id = R.drawable.vec_user),
                                                        contentDescription = null,
                                                        modifier = Modifier.size(15.dp),
                                                    )
                                                },
                                                shape = RoundedCornerShape(16.dp),
                                                colors = FilterChipDefaults.filterChipColors(
                                                    containerColor = SoftStone,
                                                    labelColor = InkBlack,
                                                    iconColor = InkBlack,
                                                    selectedContainerColor = InkBlack,
                                                    selectedLabelColor = PureWhite,
                                                    selectedLeadingIconColor = PureWhite,
                                                ),
                                                border = FilterChipDefaults.filterChipBorder(
                                                    enabled = true,
                                                    selected = isSelected,
                                                    borderColor = SoftBorder,
                                                    selectedBorderColor = InkBlack,
                                                ),
                                                modifier = Modifier.testTag("gender_${option.key}"),
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        OutlinedTextField(
                                            value = ageText,
                                            onValueChange = { raw ->
                                                ageText = raw.filter { it.isDigit() }.take(3)
                                            },
                                            label = { Text("Age (years)") },
                                            leadingIcon = {
                                                Icon(
                                                    painter = painterResource(id = R.drawable.vec_user),
                                                    contentDescription = null,
                                                    tint = InkBlack,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            shape = RoundedCornerShape(18.dp),
                                            colors = auricTextFieldColors(),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("onboarding_age_input"),
                                        )
                                        OutlinedTextField(
                                            value = heightText,
                                            onValueChange = { raw ->
                                                heightText = raw.filter { it.isDigit() }.take(3)
                                            },
                                            label = { Text("Height (cm)") },
                                            leadingIcon = {
                                                Icon(
                                                    painter = painterResource(id = R.drawable.vec_ruler),
                                                    contentDescription = null,
                                                    tint = InkBlack,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            shape = RoundedCornerShape(18.dp),
                                            colors = auricTextFieldColors(),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("onboarding_height_input"),
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        OutlinedTextField(
                                            value = weightText,
                                            onValueChange = { raw ->
                                                val cleaned = raw.filter { it.isDigit() || it == '.' }
                                                if (cleaned.count { it == '.' } <= 1) {
                                                    weightText = cleaned.take(5)
                                                }
                                            },
                                            label = { Text("Weight (kg)") },
                                            leadingIcon = {
                                                Icon(
                                                    painter = painterResource(id = R.drawable.vec_scale),
                                                    contentDescription = null,
                                                    tint = InkBlack,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            singleLine = true,
                                            shape = RoundedCornerShape(18.dp),
                                            colors = auricTextFieldColors(),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("onboarding_weight_input"),
                                        )
                                        OutlinedTextField(
                                            value = targetWeightText,
                                            onValueChange = { raw ->
                                                val cleaned = raw.filter { it.isDigit() || it == '.' }
                                                if (cleaned.count { it == '.' } <= 1) {
                                                    targetWeightText = cleaned.take(5)
                                                }
                                            },
                                            label = { Text("Target (kg)") },
                                            leadingIcon = {
                                                Icon(
                                                    painter = painterResource(
                                                        id = if (parsedTargetWeight <= parsedWeight) {
                                                            R.drawable.vec_trending_down
                                                        } else {
                                                            R.drawable.vec_trending_up
                                                        }
                                                    ),
                                                    contentDescription = null,
                                                    tint = InkBlack,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            singleLine = true,
                                            shape = RoundedCornerShape(18.dp),
                                            colors = auricTextFieldColors(),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("onboarding_target_weight_input"),
                                        )
                                    }

                                    // Live daily calories & estimated timeline preview card
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = BurgundyMain),
                                        shape = RoundedCornerShape(22.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(16.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(CircleShape)
                                                    .background(InkBlack),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    painter = painterResource(id = R.drawable.vec_utensils),
                                                    contentDescription = null,
                                                    tint = PureWhite,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                val modeText = when (estimate.mode) {
                                                    WeightGoalMode.LOSS -> "Fat Loss Target"
                                                    WeightGoalMode.GAIN -> "Weight Gain Target"
                                                    WeightGoalMode.MAINTAIN -> "Maintain Weight Target"
                                                }
                                                Text(
                                                    text = "$modeText • ${estimate.dailyTargetCalories} kcal/day",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = PureWhite,
                                                )
                                                val timelineText = if (estimate.mode == WeightGoalMode.MAINTAIN) {
                                                    "Right at your goal weight — steady maintenance calories."
                                                } else {
                                                    "About ${estimate.estimatedWeeks.roundToInt().coerceAtLeast(1)} weeks (${estimate.estimatedDays} days) to reach ${targetWeightText.ifBlank { "goal" }} kg."
                                                }
                                                Text(
                                                    text = timelineText,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = PureWhite.copy(alpha = 0.86f),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            else -> {
                                val checkpointCount = ((targetDays + 9) / 10).coerceIn(1, 12)
                                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                    OutlinedTextField(
                                        value = mainGoal,
                                        onValueChange = { mainGoal = it.take(200) },
                                        label = { Text("Your ONE Main Goal") },
                                        placeholder = { Text("e.g., Run 5K comfortably or finish my portfolio") },
                                        minLines = 2,
                                        maxLines = 4,
                                        shape = RoundedCornerShape(18.dp),
                                        colors = auricTextFieldColors(),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("onboarding_main_goal_input"),
                                    )

                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = PureWhite),
                                        border = BorderStroke(1.3.dp, BurgundyMain),
                                        shape = RoundedCornerShape(24.dp),
                                        modifier = Modifier.fillMaxWidth(),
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
                                                Text(
                                                    text = "Goal Duration",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = InkBlack,
                                                )
                                                Surface(
                                                    color = BurgundyMain,
                                                    shape = RoundedCornerShape(12.dp),
                                                ) {
                                                    Text(
                                                        text = "$targetDays Days",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = PureWhite,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                    )
                                                }
                                            }

                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                presetGoalDays.forEach { days ->
                                                    val isSelected = targetDays == days
                                                    FilterChip(
                                                        selected = isSelected,
                                                        onClick = { targetDays = days },
                                                        label = { Text("${days}d") },
                                                        shape = RoundedCornerShape(14.dp),
                                                        colors = FilterChipDefaults.filterChipColors(
                                                            containerColor = SoftStone,
                                                            labelColor = InkBlack,
                                                            selectedContainerColor = InkBlack,
                                                            selectedLabelColor = PureWhite,
                                                        ),
                                                        border = FilterChipDefaults.filterChipBorder(
                                                            enabled = true,
                                                            selected = isSelected,
                                                            borderColor = SoftBorder,
                                                            selectedBorderColor = InkBlack,
                                                        ),
                                                        modifier = Modifier.testTag("goal_days_chip_$days"),
                                                    )
                                                }
                                            }

                                            Slider(
                                                value = targetDays.toFloat(),
                                                onValueChange = { targetDays = it.roundToInt().coerceIn(10, 120) },
                                                valueRange = 10f..120f,
                                                steps = 21,
                                                colors = SliderDefaults.colors(
                                                    thumbColor = BurgundyMain,
                                                    activeTrackColor = BurgundyMain,
                                                    inactiveTrackColor = SoftStone,
                                                ),
                                                modifier = Modifier.testTag("goal_days_slider"),
                                            )

                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Icon(
                                                    painter = painterResource(id = R.drawable.vec_map_pin),
                                                    contentDescription = null,
                                                    tint = BurgundyMain,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "$checkpointCount checkpoints along your road (10 days each)",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = InkBlack.copy(alpha = 0.85f),
                                                )
                                            }
                                        }
                                    }

                                    Text(
                                        text = "Choose your daily pace",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = InkBlack,
                                    )

                                    CommitmentIntensity.entries.forEach { option ->
                                        val isSelected = intensity == option
                                        Card(
                                            colors = CardDefaults.cardColors(
                                                containerColor = if (isSelected) BurgundyMain else SoftStone
                                            ),
                                            border = BorderStroke(
                                                width = if (isSelected) 2.dp else 1.dp,
                                                color = if (isSelected) BurgundyDeep else SoftBorder,
                                            ),
                                            shape = RoundedCornerShape(22.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(22.dp))
                                                .clickable { intensity = option }
                                                .testTag("intensity_${option.key}"),
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(16.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = option.label,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        color = if (isSelected) PureWhite else InkBlack,
                                                    )
                                                    Text(
                                                        text = option.subtitle,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = if (isSelected) PureWhite.copy(alpha = 0.84f) else MutedInk,
                                                    )
                                                }
                                                if (isSelected) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.CheckCircle,
                                                        contentDescription = "Selected",
                                                        tint = PureWhite,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    val errorToShow = validationMessage
                        ?: (planPreviewState as? UiState.Error)?.message
                    if (errorToShow != null) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Card(
                            colors = CardDefaults.cardColors(containerColor = BurgundySoftWash),
                            border = BorderStroke(1.dp, BurgundyMain.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_error_banner"),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = BurgundyDeep,
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = errorToShow,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = BurgundyDeep,
                                    )
                                }
                                if (PurposeAiService.isAppCheckOrKeyError(errorToShow)) {
                                    Button(
                                        onClick = onOpenApiKeySetup,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = InkBlack,
                                            contentColor = PureWhite,
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("onboarding_error_setup_apikey_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Key,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Setup Free AI Key (30s)",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            repeat(4) { dotIndex ->
                                Box(
                                    modifier = Modifier
                                        .height(6.dp)
                                        .width(if (dotIndex == step) 26.dp else 6.dp)
                                        .clip(CircleShape)
                                        .background(if (dotIndex == step) InkBlack else SubtleInk.copy(alpha = 0.45f))
                                )
                            }
                        }

                        Button(
                            onClick = {
                                focusManager.clearFocus()
                                keyboardController?.hide()
                                validationMessage = null
                                when (step) {
                                    0 -> {
                                        if (displayName.trim().isEmpty()) {
                                            validationMessage = "Please enter your name."
                                        } else if (selectedHobbies.isEmpty()) {
                                            validationMessage = "Pick at least one hobby so we can personalize your days."
                                        } else {
                                            step = 1
                                        }
                                    }
                                    1 -> {
                                        if (selectedValues.isEmpty() || selectedInterests.isEmpty()) {
                                            validationMessage = "Pick at least one value and one interest."
                                        } else {
                                            step = 2
                                        }
                                    }
                                    2 -> {
                                        val ageVal = ageText.toLongOrNull()
                                        val heightVal = heightText.toLongOrNull()
                                        val weightVal = weightText.toDoubleOrNull()
                                        val targetWeightVal = targetWeightText.toDoubleOrNull()
                                        when {
                                            ageVal == null || ageVal !in 13L..120L ->
                                                validationMessage = "Please enter an age between 13 and 120."
                                            heightVal == null || heightVal !in 100L..250L ->
                                                validationMessage = "Please enter height in cm between 100 and 250."
                                            weightVal == null || weightVal !in 25.0..350.0 ->
                                                validationMessage = "Please enter weight in kg between 25 and 350."
                                            targetWeightVal == null || targetWeightVal !in 25.0..350.0 ->
                                                validationMessage = "Please enter target weight in kg between 25 and 350."
                                            else -> step = 3
                                        }
                                    }
                                    else -> {
                                        if (mainGoal.trim().length < 5) {
                                            validationMessage = "Please write your Main Goal (at least 5 characters)."
                                        } else {
                                            onGeneratePlan(
                                                displayName,
                                                selectedHobbies.toList(),
                                                selectedValues.toList(),
                                                selectedInterests.toList(),
                                                mainGoal,
                                                targetDays,
                                                parsedAge.coerceIn(13L, 120L),
                                                gender,
                                                parsedHeight.coerceIn(100L, 250L),
                                                parsedWeight.coerceIn(25.0, 350.0),
                                                parsedTargetWeight.coerceIn(25.0, 350.0),
                                                intensity,
                                            )
                                        }
                                    }
                                }
                            },
                            shape = RoundedCornerShape(22.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = InkBlack,
                                contentColor = PureWhite,
                            ),
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("onboarding_continue_button"),
                        ) {
                            Text(
                                text = if (step == 3) "Create My $targetDays-Day Plan" else "Next",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                painter = painterResource(id = R.drawable.vec_arrow_right),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipSelectorSection(
    presets: List<String>,
    selected: MutableList<String>,
    customInput: String,
    onCustomInputChange: (String) -> Unit,
    placeholder: String,
    tagPrefix: String,
) {
    val allOptions = remember(presets, selected.toList()) {
        (presets + selected).distinct()
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        allOptions.forEach { item ->
            val isSelected = selected.contains(item)
            FilterChip(
                selected = isSelected,
                onClick = {
                    if (isSelected) selected.remove(item)
                    else if (selected.size < 10) selected.add(item)
                },
                label = { Text(item) },
                shape = RoundedCornerShape(16.dp),
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = SoftStone,
                    labelColor = InkBlack,
                    selectedContainerColor = InkBlack,
                    selectedLabelColor = PureWhite,
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isSelected,
                    borderColor = SoftBorder,
                    selectedBorderColor = InkBlack,
                ),
                modifier = Modifier.testTag("${tagPrefix}_chip_$item"),
            )
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedTextField(
            value = customInput,
            onValueChange = { onCustomInputChange(it.take(30)) },
            placeholder = { Text(placeholder) },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            colors = auricTextFieldColors(),
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(8.dp))
        IconButton(
            onClick = {
                val trimmed = customInput.trim()
                if (trimmed.isNotEmpty() && !selected.contains(trimmed) && selected.size < 10) {
                    selected.add(trimmed)
                    onCustomInputChange("")
                }
            },
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(InkBlack)
                .testTag("${tagPrefix}_add_custom"),
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Add custom",
                tint = PureWhite,
            )
        }
    }
}

@Composable
private fun GeneratingPlanStage(
    mainGoal: String,
    targetDays: Int,
    generationStatus: String,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 72.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AnimatedAuraOrb(
            auraLevel = 1,
            auraXp = 60,
            size = 190.dp,
            centerTitle = "$targetDays Days",
            centerSubtitle = "Getting ready",
        )
        Spacer(modifier = Modifier.height(28.dp))
        Text(
            text = "Creating Your $targetDays-Day Plan",
            style = MaterialTheme.typography.headlineMedium,
            color = InkBlack,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Building simple daily steps, health habits, and your starter badge for:\n\"$mainGoal\"",
            style = MaterialTheme.typography.bodyLarge,
            color = MutedInk,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = generationStatus,
            style = MaterialTheme.typography.labelMedium,
            color = InkBlack,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(18.dp))
        CircularProgressIndicator(color = InkBlack, strokeWidth = 2.5.dp)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SixtyDayProjectionReveal(
    plan: GeneratedSixtyDayPlan,
    mainGoal: String,
    targetDays: Int,
    isSaving: Boolean,
    error: String?,
    onBeginJourney: () -> Unit,
    onRetry: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(
            colors = CardDefaults.cardColors(containerColor = BurgundyMain),
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(InkBlack),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.vec_route),
                            contentDescription = null,
                            tint = PureWhite,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "YOUR $targetDays-DAY ROAD",
                            style = MaterialTheme.typography.labelSmall,
                            color = PureWhite.copy(alpha = 0.78f),
                        )
                        Text(
                            text = plan.visionHeadline,
                            style = MaterialTheme.typography.titleLarge,
                            color = PureWhite,
                        )
                    }
                }
                Text(
                    text = mainGoal,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = PureWhite.copy(alpha = 0.9f),
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    plan.projectedOutcomes.take(4).forEach { outcome ->
                        Surface(
                            color = PureWhite,
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.vec_sparkle),
                                    contentDescription = null,
                                    tint = BurgundyMain,
                                    modifier = Modifier.size(13.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = outcome,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = InkBlack,
                                )
                            }
                        }
                    }
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painter = painterResource(id = R.drawable.vec_mountain),
                contentDescription = null,
                tint = InkBlack,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "${plan.phases.size} 3D Road Checkpoints",
                style = MaterialTheme.typography.titleLarge,
                color = InkBlack,
            )
        }

        plan.phases.forEachIndexed { index, phase ->
            val useBorderedWhite = index % 2 == 0
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (useBorderedWhite) PureWhite else SoftStone
                ),
                border = BorderStroke(
                    width = if (useBorderedWhite) 1.2.dp else 1.dp,
                    color = if (useBorderedWhite) BurgundyMain else SoftBorder,
                ),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(InkBlack),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(
                                id = if (index == plan.phases.lastIndex) R.drawable.vec_trophy else R.drawable.vec_map_pin
                            ),
                            contentDescription = null,
                            tint = PureWhite,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${phase.dayRangeLabel.uppercase()} • ${phase.title}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = InkBlack,
                        )
                        Text(
                            text = phase.expectedAchievement,
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedInk,
                        )
                    }
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = BurgundyDeep),
            shape = RoundedCornerShape(24.dp),
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DynamicBadgeCrest(
                    emblemType = BadgeEmblemType.fromKey(plan.genesisBadge.emblemType),
                    rarity = BadgeRarity.fromKey(plan.genesisBadge.rarity),
                    size = 58.dp,
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "STARTER BADGE READY",
                        style = MaterialTheme.typography.labelSmall,
                        color = PureWhite.copy(alpha = 0.78f),
                    )
                    Text(
                        text = plan.genesisBadge.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhite,
                    )
                    Text(
                        text = plan.genesisBadge.lore,
                        style = MaterialTheme.typography.bodyMedium,
                        color = PureWhite.copy(alpha = 0.85f),
                    )
                }
            }
        }

        if (error != null) {
            Text(
                text = error,
                style = MaterialTheme.typography.bodyMedium,
                color = BurgundyMain,
            )
        }

        Button(
            onClick = onBeginJourney,
            enabled = !isSaving,
            shape = RoundedCornerShape(22.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = InkBlack,
                contentColor = PureWhite,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .testTag("begin_day_1_button"),
        ) {
            if (isSaving) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = PureWhite,
                    strokeWidth = 2.5.dp,
                )
            } else {
                Text(
                    text = "Start Day 1",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        OutlinedButton(
            onClick = onRetry,
            enabled = !isSaving,
            border = BorderStroke(1.dp, SoftBorder),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
        ) {
            Text(
                text = "Create a Different Plan",
                color = InkBlack,
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
fun auricTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = InkBlack,
    unfocusedBorderColor = SoftBorder,
    focusedLabelColor = InkBlack,
    unfocusedLabelColor = MutedInk,
    cursorColor = InkBlack,
    focusedTextColor = InkBlack,
    unfocusedTextColor = InkBlack,
    focusedContainerColor = SoftStone,
    unfocusedContainerColor = SoftStone,
)
