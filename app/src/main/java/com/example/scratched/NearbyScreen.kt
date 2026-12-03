package com.example.scratched

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.scratched.user.UserProfile

@Composable
internal fun ProfileAvatar(profile: UserProfile, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val (surface, ink) = when (profile.id and 3) {
        0 -> colors.primaryContainer to colors.onPrimaryContainer
        1 -> colors.secondaryContainer to colors.onSecondaryContainer
        2 -> colors.tertiaryContainer to colors.onTertiaryContainer
        else -> colors.surfaceVariant to colors.onSurfaceVariant
    }
    Box(modifier.size(42.dp).background(surface, CircleShape), contentAlignment = Alignment.Center) {
        Text(profile.name.take(1).uppercase(), color = ink, style = MaterialTheme.typography.titleMedium)
    }
}
