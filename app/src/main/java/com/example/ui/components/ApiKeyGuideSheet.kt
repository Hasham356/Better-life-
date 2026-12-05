package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.ui.screens.auricTextFieldColors
import com.example.ui.theme.BurgundyDeep
import com.example.ui.theme.BurgundyMain
import com.example.ui.theme.BurgundySoftWash
import com.example.ui.theme.InkBlack
import com.example.ui.theme.MutedInk
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftBorder
import com.example.ui.theme.SoftStone

@Composable
fun ApiKeyGuideSheet(
    hasSavedKey: Boolean,
    maskedKeyPreview: String?,
    isVerifying: Boolean,
    errorMessage: String?,
    onSaveKey: (String) -> Unit,
    onRemoveKey: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val focusManager = LocalFocusManager.current
    val directUrl = stringResource(id = R.string.api_key_guide_url)

    var keyInput by remember { mutableStateOf("") }
    var revealKey by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    val displayedError = localError ?: errorMessage

    fun submitKey() {
        focusManager.clearFocus()
        val trimmed = keyInput.trim().replace(Regex("\\s+"), "")
        if (trimmed.isBlank()) {
            localError = "Paste your copied AIza... key above first."
            return
        }
        localError = null
        onSaveKey(trimmed)
    }

    Dialog(
        onDismissRequest = { if (!isVerifying) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        BackHandler(enabled = !isVerifying) {
            onDismiss()
        }

        Surface(
            color = PureWhite,
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                OrbitalAmbientBackground()

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        // Top Header Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(InkBlack),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Key,
                                        contentDescription = null,
                                        tint = PureWhite,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = stringResource(id = R.string.api_key_guide_title),
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = InkBlack,
                                    )
                                    Text(
                                        text = "Quick 3-step visual setup",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedInk,
                                    )
                                }
                            }

                            IconButton(
                                onClick = { if (!isVerifying) onDismiss() },
                                enabled = !isVerifying,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("apikey_guide_close_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close setup guide",
                                    tint = InkBlack,
                                )
                            }
                        }

                        // Status Pill Card
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (hasSavedKey) BurgundyMain else SoftStone,
                            ),
                            border = if (hasSavedKey) null else BorderStroke(1.3.dp, BurgundyMain),
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = if (hasSavedKey) {
                                        Icons.Rounded.CheckCircle
                                    } else {
                                        Icons.Rounded.Key
                                    },
                                    contentDescription = null,
                                    tint = if (hasSavedKey) PureWhite else BurgundyMain,
                                    modifier = Modifier.size(22.dp),
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (hasSavedKey) {
                                            "Personal Key Connected (${maskedKeyPreview ?: "Saved"})"
                                        } else {
                                            "Personal Key Not Set Yet"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (hasSavedKey) PureWhite else InkBlack,
                                    )
                                    Text(
                                        text = if (hasSavedKey) {
                                            "Better Life is calling Google AI directly using your encrypted key on this phone."
                                        } else {
                                            "Takes 30 seconds • Free with any Google account • Saved encrypted on your phone only."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (hasSavedKey) {
                                            PureWhite.copy(alpha = 0.85f)
                                        } else {
                                            MutedInk
                                        },
                                    )
                                }
                            }
                        }

                        // Section Title for Visual Walkthrough
                        Text(
                            text = "See these 3 steps before opening the page",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = InkBlack,
                        )

                        VisualStepCard(
                            stepNumber = 1,
                            title = "Tap \"+ Create API key\"",
                            description = "Sign in with your Google account when the page loads, then tap the \"+ Create API key\" button.",
                            imageRes = R.drawable.img_apikey_step1_1796478455159,
                            imageDescription = "Screenshot illustration showing the + Create API key button",
                            cardColor = PureWhite,
                        )

                        VisualStepCard(
                            stepNumber = 2,
                            title = "Pick a project & tap \"Create\"",
                            description = "Choose \"Create API key in new project\" (or select a project) and tap Create.",
                            imageRes = R.drawable.img_apikey_step2_1796478457973,
                            imageDescription = "Screenshot illustration showing the Create API key in new project dialog",
                            cardColor = SoftStone,
                        )

                        VisualStepCard(
                            stepNumber = 3,
                            title = "Tap \"Copy\", then come back here",
                            description = "Tap Copy next to your new AIza... key, return to Better Life, and paste it below.",
                            imageRes = R.drawable.img_apikey_step3_1796478458120,
                            imageDescription = "Screenshot illustration showing the newly created API key and Copy button",
                            cardColor = PureWhite,
                        )

                        // Direct URL Launch Card
                        Card(
                            colors = CardDefaults.cardColors(containerColor = BurgundyMain),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = "DIRECT CREATE-KEY LINK",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = PureWhite.copy(alpha = 0.82f),
                                )
                                Surface(
                                    color = PureWhite.copy(alpha = 0.9f),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, SoftBorder),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = directUrl,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.SemiBold,
                                            ),
                                            color = InkBlack,
                                            modifier = Modifier.weight(1f),
                                        )
                                        IconButton(
                                            onClick = {
                                                clipboard.setText(AnnotatedString(directUrl))
                                                Toast.makeText(
                                                    context,
                                                    "Link copied to clipboard",
                                                    Toast.LENGTH_SHORT,
                                                ).show()
                                            },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("copy_apikey_url_button"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ContentCopy,
                                                contentDescription = "Copy direct URL",
                                                tint = InkBlack,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }

                                Button(
                                    onClick = {
                                        val opened = runCatching {
                                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(directUrl))
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            context.startActivity(intent)
                                            true
                                        }.getOrDefault(false)
                                        if (!opened) {
                                            clipboard.setText(AnnotatedString(directUrl))
                                            localError = "No browser found to auto-open. The link was copied — open Chrome and paste it."
                                        }
                                    },
                                    shape = RoundedCornerShape(18.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = InkBlack,
                                        contentColor = PureWhite,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .testTag("open_aistudio_apikey_button"),
                                ) {
                                    Text(
                                        text = stringResource(id = R.string.api_key_open_page),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }

                        // Paste & Verify Section
                        Card(
                            colors = CardDefaults.cardColors(containerColor = SoftStone),
                            shape = RoundedCornerShape(24.dp),
                            border = BorderStroke(1.dp, SoftBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Paste Your Key Here",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = InkBlack,
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            val clip = clipboard.getText()?.text.orEmpty().trim()
                                            if (clip.isBlank()) {
                                                localError = "Clipboard is empty — tap Copy on the Google AI Studio page first."
                                            } else {
                                                keyInput = clip
                                                localError = null
                                            }
                                        },
                                        enabled = !isVerifying,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, InkBlack),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("paste_apikey_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ContentPaste,
                                            contentDescription = null,
                                            tint = InkBlack,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Paste",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = InkBlack,
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = keyInput,
                                    onValueChange = {
                                        keyInput = it.take(120)
                                        localError = null
                                    },
                                    label = { Text("Google AI API Key") },
                                    placeholder = { Text("AIzaSy...") },
                                    singleLine = true,
                                    enabled = !isVerifying,
                                    visualTransformation = if (revealKey) {
                                        VisualTransformation.None
                                    } else {
                                        PasswordVisualTransformation()
                                    },
                                    trailingIcon = {
                                        IconButton(
                                            onClick = { revealKey = !revealKey },
                                            modifier = Modifier.minimumInteractiveComponentSize(),
                                        ) {
                                            Icon(
                                                imageVector = if (revealKey) {
                                                    Icons.Rounded.VisibilityOff
                                                } else {
                                                    Icons.Rounded.Visibility
                                                },
                                                contentDescription = if (revealKey) "Hide key" else "Show key",
                                                tint = InkBlack,
                                            )
                                        }
                                    },
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Ascii,
                                        imeAction = ImeAction.Done,
                                    ),
                                    keyboardActions = KeyboardActions(onDone = { submitKey() }),
                                    shape = RoundedCornerShape(18.dp),
                                    colors = auricTextFieldColors(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("apikey_input_field"),
                                )

                                if (!displayedError.isNullOrBlank()) {
                                    Surface(
                                        color = BurgundySoftWash,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, BurgundyMain.copy(alpha = 0.45f)),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ErrorOutline,
                                                contentDescription = null,
                                                tint = BurgundyMain,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = displayedError,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = BurgundyDeep,
                                            )
                                        }
                                    }
                                }

                                Button(
                                    onClick = { submitKey() },
                                    enabled = !isVerifying,
                                    shape = RoundedCornerShape(18.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = InkBlack,
                                        contentColor = PureWhite,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .testTag("save_verify_apikey_button"),
                                ) {
                                    if (isVerifying) {
                                        CircularProgressIndicator(
                                            color = PureWhite,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = "Checking key...",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    } else {
                                        Text(
                                            text = "Save & Activate Key",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }

                                if (hasSavedKey) {
                                    OutlinedButton(
                                        onClick = onRemoveKey,
                                        enabled = !isVerifying,
                                        shape = RoundedCornerShape(16.dp),
                                        border = BorderStroke(1.2.dp, BurgundyMain),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("remove_apikey_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = null,
                                            tint = BurgundyMain,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Remove Saved Key",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = BurgundyMain,
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun VisualStepCard(
    stepNumber: Int,
    title: String,
    description: String,
    @DrawableRes imageRes: Int,
    imageDescription: String,
    cardColor: androidx.compose.ui.graphics.Color,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = cardColor),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.2.dp, BurgundyMain.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(BurgundyMain),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "$stepNumber",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = InkBlack,
                )
            }

            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = InkBlack.copy(alpha = 0.8f),
            )

            Surface(
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, SoftBorder),
                color = PureWhite,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Image(
                    painter = painterResource(id = imageRes),
                    contentDescription = imageDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(4f / 3f),
                )
            }
        }
    }
}
