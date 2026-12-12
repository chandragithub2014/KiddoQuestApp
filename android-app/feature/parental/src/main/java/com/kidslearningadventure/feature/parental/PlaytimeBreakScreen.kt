package com.kidslearningadventure.feature.parental

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kidslearningadventure.core.ui.components.AdventureMascot
import com.kidslearningadventure.core.ui.components.AdventureSkyBackground
import com.kidslearningadventure.core.ui.components.Chunky3DButton
import com.kidslearningadventure.core.ui.components.KidCard
import com.kidslearningadventure.core.ui.theme.AdventureColors

/**
 * Friendly child-safe screen displayed when the daily playtime limit set by a parent is reached.
 */
@Composable
fun PlaytimeBreakScreen(
    dailyLimitMinutes: Int,
    onOpenParentSettings: () -> Unit,
) {
    AdventureSkyBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            AdventureMascot(size = 136.dp)

            Spacer(modifier = Modifier.height(18.dp))

            KidCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = AdventureColors.SunGold,
            ) {
                Text(
                    text = "Time for a Break!",
                    style = MaterialTheme.typography.headlineLarge,
                    color = AdventureColors.InkDark,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Awesome job exploring today! You reached your $dailyLimitMinutes-minute daily playtime limit.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = AdventureColors.InkMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Come back tomorrow for more learning fun, or ask a parent to adjust the daily timer.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AdventureColors.OceanBlueShadow,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Chunky3DButton(
                text = "Parent Settings",
                icon = Icons.Rounded.Settings,
                containerColor = AdventureColors.OceanBlue,
                shadowColor = AdventureColors.OceanBlueShadow,
                onClick = onOpenParentSettings,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
