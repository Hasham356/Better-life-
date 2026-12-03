package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.BadgeEmblemType
import com.example.data.model.BadgeRarity
import com.example.data.model.CustomBadge
import com.example.ui.theme.InkBlack
import com.example.ui.theme.MutedInk
import com.example.ui.theme.PureWhite

@Composable
fun BadgeUnlockedDialog(
    badge: CustomBadge,
    onDismiss: () -> Unit,
) {
    val rarity = BadgeRarity.fromKey(badge.rarity)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        shape = RoundedCornerShape(28.dp),
        title = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "NEW BADGE EARNED",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedInk,
                )
                Spacer(modifier = Modifier.height(12.dp))
                DynamicBadgeCrest(
                    emblemType = BadgeEmblemType.fromKey(badge.emblemType),
                    rarity = rarity,
                    size = 92.dp,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = badge.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = InkBlack,
                    textAlign = TextAlign.Center,
                )
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "${rarity.label.uppercase()} • +${badge.auraBonus} BONUS PTS",
                    style = MaterialTheme.typography.labelMedium,
                    color = MutedInk,
                )
                Text(
                    text = badge.lore,
                    style = MaterialTheme.typography.bodyLarge,
                    color = InkBlack,
                    textAlign = TextAlign.Center,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = InkBlack,
                    contentColor = PureWhite,
                ),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("dismiss_badge_dialog_button"),
            ) {
                Text("Save Badge", fontWeight = FontWeight.Bold)
            }
        },
    )
}
