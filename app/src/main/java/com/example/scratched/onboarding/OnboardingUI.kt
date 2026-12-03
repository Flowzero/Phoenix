package com.example.scratched.onboarding

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.scratched.ui.phoenix.PhoenixLogo
import com.example.scratched.ui.phoenix.isWideLayout
import androidx.compose.ui.unit.sp

private val ScreenHorizontalPadding = 24.dp
private val ContentMaxWidth = 520.dp

// ==========================================
// ONBOARDING
// ==========================================

private enum class OnboardingStep(
    val number: Int,
    val total: Int
) {
    Welcome(
        number = 1,
        total = 6
    ),

    About(
        number = 2,
        total = 6
    ),

    Bluetooth(
        number = 3,
        total = 6
    ),

    Location(
        number = 4,
        total = 6
    ),

    Notifications(
        number = 5,
        total = 6
    ),

    AllSet(
        number = 6,
        total = 6
    )
}

@Composable
private fun OnboardingLayout(
    modifier: Modifier = Modifier,
    step: OnboardingStep,
    icon: ImageVector,
    title: String,
    description: String,
    actionText: String,
    onContinue: () -> Unit,
    secondaryAction: (@Composable () -> Unit)? = null,
    content: (@Composable ColumnScope.() -> Unit)? = null
) {
    SetupShell(modifier, step) {
        IconBadge(icon = icon)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(title, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
            Text(
                description,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        content?.invoke(this)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Button(
                onClick = onContinue,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                shape = MaterialTheme.shapes.medium
            ) {
                Text(actionText, textAlign = TextAlign.Center)
                Spacer(modifier = Modifier.width(8.dp))
                Icon(Icons.Default.ChevronRight, contentDescription = null, modifier = Modifier.size(20.dp))
            }
            secondaryAction?.invoke()
        }
    }
}

@Composable
private fun SetupShell(
    modifier: Modifier,
    step: OnboardingStep? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val introduction: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            PhoenixLogo(Modifier.size(147.dp, 54.dp))
            step?.let { OnboardingProgress(it) }
        }
    }
    val form: @Composable () -> Unit = {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                content = content
            )
        }
    }
    Surface(modifier = modifier.fillMaxSize(), color = colors.background) {
        BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
            if (isWideLayout(maxWidth, maxHeight)) {
                Row(
                    Modifier.widthIn(max = 850.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Box(Modifier.weight(0.7f)) { introduction() }
                    Box(Modifier.weight(1.3f)) { form() }
                }
            } else {
                Column(
                    Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth().verticalScroll(rememberScrollState())
                        .padding(horizontal = ScreenHorizontalPadding, vertical = 23.dp),
                    verticalArrangement = Arrangement.spacedBy(19.dp)
                ) {
                    introduction()
                    form()
                }
            }
        }
    }
}

@Composable
private fun OnboardingProgress(
    step: OnboardingStep
) {
    val targetFraction = (
            step.number.toFloat() / step.total.toFloat()
            ).coerceIn(0f, 1f)

    val previousFraction = (
            (step.number - 1).toFloat() / step.total.toFloat()
            ).coerceIn(0f, 1f)

    val progress = remember(step) {
        Animatable(
            initialValue = previousFraction
        )
    }

    LaunchedEffect(step) {
        progress.animateTo(
            targetValue = targetFraction,
            animationSpec = tween(
                durationMillis = 600,
                easing = FastOutSlowInEasing
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "SETUP",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                letterSpacing = 1.5.sp
            )

            Text(
                text = "${step.number} of ${step.total}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(
            modifier = Modifier.height(10.dp)
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.value)
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
            )
        }
    }
}

@Composable
private fun IconBadge(
    icon: ImageVector,
    tint: Color = MaterialTheme.colorScheme.onPrimaryContainer
) {
    Box(
        modifier = Modifier
            .size(76.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(36.dp),
            tint = tint
        )
    }
}

@Composable
private fun InfoCard(
    icon: ImageVector,
    title: String,
    description: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(23.dp),
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }

            Spacer(
                modifier = Modifier.width(14.dp)
            )

            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(
                    modifier = Modifier.height(3.dp)
                )

                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// ==========================================
// ЭКРАНЫ ОНБОРДИНГА
// ==========================================

@Composable
fun WelcomeScreen(
    modifier: Modifier = Modifier,
    onContinue: () -> Unit
) {
    OnboardingLayout(
        modifier = modifier,
        step = OnboardingStep.Welcome,
        icon = Icons.Default.ThumbUp,
        title = "Welcome!",
        description = "Let's get everything ready so you can use the app comfortably and safely.",
        actionText = "Get started",
        onContinue = onContinue
    )
}

@Composable
fun AboutScreen(
    modifier: Modifier = Modifier,
    onContinue: () -> Unit
) {
    OnboardingLayout(
        modifier = modifier,
        step = OnboardingStep.About,
        icon = Icons.Default.Info,
        title = "A little about the app",
        description = "The app connects to nearby devices and uses location-based services to provide the best experience.",
        actionText = "Continue",
        onContinue = onContinue,
        content = {
            InfoCard(
                icon = Icons.Default.Security,
                title = "Your privacy matters",
                description = "Permissions are requested only when they are needed."
            )
        }
    )
}

@Composable
fun BluetoothPermissionScreen(
    modifier: Modifier = Modifier,
    onContinue: () -> Unit
) {
    OnboardingLayout(
        modifier = modifier,
        step = OnboardingStep.Bluetooth,
        icon = Icons.Default.Bluetooth,
        title = "Connect nearby devices",
        description = "Bluetooth allows the app to discover and communicate with compatible devices around you.",
        actionText = "Allow Bluetooth",
        onContinue = onContinue,
        content = {
            InfoCard(
                icon = Icons.Default.PhoneAndroid,
                title = "Nearby device access",
                description = "Used to scan for and connect to supported devices."
            )
        }
    )
}

@Composable
fun EnableBluetoothScreen(
    modifier: Modifier = Modifier,
    onContinue: () -> Unit
) {
    OnboardingLayout(
        modifier = modifier,
        step = OnboardingStep.Bluetooth,
        icon = Icons.Default.Bluetooth,
        title = "Bluetooth is turned off",
        description = "To discover and connect to nearby devices, Bluetooth must be enabled on your device.",
        actionText = "Turn on Bluetooth",
        onContinue = onContinue,
        content = {
            InfoCard(
                icon = Icons.Default.Security,
                title = "System prompt",
                description = "Your device will ask for your confirmation to enable this feature."
            )
        }
    )
}

@Composable
fun LocationPermissionScreen(
    modifier: Modifier = Modifier,
    onContinue: () -> Unit
) {
    OnboardingLayout(
        modifier = modifier,
        step = OnboardingStep.Location,
        icon = Icons.Default.LocationOn,
        title = "Enable location access",
        description = "Location access is required for Bluetooth Low Energy scanning and location-based features.",
        actionText = "Allow location",
        onContinue = onContinue,
        content = {
            InfoCard(
                icon = Icons.Default.Wifi,
                title = "Why is this needed?",
                description = "Android requires location access for BLE discovery on supported versions."
            )
        }
    )
}

@Composable
fun EnableLocationScreen(
    modifier: Modifier = Modifier,
    onContinue: () -> Unit
) {
    OnboardingLayout(
        modifier = modifier,
        step = OnboardingStep.Location,
        icon = Icons.Default.LocationOn,
        title = "Location is turned off",
        description = "To discover nearby devices and use location-based features, location services must be enabled on your device.",
        actionText = "Turn on location",
        onContinue = onContinue,
        content = {
            InfoCard(
                icon = Icons.Default.Wifi,
                title = "System prompt",
                description = "Your device will ask for your confirmation to enable location services."
            )
        }
    )
}

@Composable
fun NotificationPermissionScreen(
    modifier: Modifier = Modifier,
    onContinue: () -> Unit,
    onSkip: () -> Unit
) {
    OnboardingLayout(
        modifier = modifier,
        step = OnboardingStep.Notifications,
        icon = Icons.Default.Notifications,
        title = "Stay informed",
        description = "Receive important alerts about your devices and changes in their status.",
        actionText = "Allow notifications",
        onContinue = onContinue,
        secondaryAction = {
            TextButton(
                onClick = onSkip,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Skip for now",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        content = {
            Text(
                text = "You can change this permission later in system settings.",
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    )
}

@Composable
fun GrantPermissionsManually(
    modifier: Modifier = Modifier,
    onContinue: () -> Unit,
    onCheck: () -> Unit
) {
    SetupShell(modifier) {
        IconBadge(icon = Icons.Default.Security, tint = MaterialTheme.colorScheme.error)
        Text(
            text = "Permission setup",
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center
        )
        Text(
            text = "Some permissions could not be granted automatically. You can open the system settings and grant them manually.",
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onContinue,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                shape = MaterialTheme.shapes.medium
            ) {
                Text("Grant permissions manually", textAlign = TextAlign.Center)
            }
            OutlinedButton(
                onClick = onCheck,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                shape = MaterialTheme.shapes.medium
            ) {
                Text("Check permissions", color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
fun AllSetScreen(
    modifier: Modifier = Modifier,
    onContinue: () -> Unit
) {
    OnboardingLayout(
        modifier = modifier,
        step = OnboardingStep.AllSet,
        icon = Icons.Default.Check,
        title = "You're all set!",
        description = "Everything is configured. You can now start using the app and connect your devices.",
        actionText = "Start using the app",
        onContinue = onContinue,
        content = {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )

                    Spacer(
                        modifier = Modifier.width(12.dp)
                    )

                    Text(
                        text = "All required permissions are ready.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
    )
}
