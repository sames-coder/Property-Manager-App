package dev.samandar.propertymanager.ui.screens.dashboard.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.debugInspectorInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import dev.samandar.propertymanager.R

@Composable
fun CustomBackIcon(
    modifier: Modifier = Modifier,
    painter: Painter = painterResource(id = R.drawable.back_ic), // O'zingizning icon
    onClick: () -> Unit,
) {
    // Bosilgandagi animatsiya holati
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.85f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "scale"
    )

    Box(
        modifier = modifier
            .size(48.dp) // Professional touch target
            .scale(scale)
            .clip(CircleShape)
            .clickableSingle(
                interactionSource = interactionSource, // InteractionSource ni uzatamiz
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painter,
            contentDescription = "Back",
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(22.dp)
        )
    }
}



fun Modifier.clickableSingle(
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource = MutableInteractionSource(),
    indication: androidx.compose.foundation.Indication? = null,
    onClick: () -> Unit,
): Modifier = composed(
    inspectorInfo = debugInspectorInfo {
        name = "clickableSingle"
        properties["onClick"] = onClick
    }
) {
    // Har bir komponent o'zining "lastClickTime" holatini saqlaydi
    var lastClickTime by remember { mutableLongStateOf(0L) }

    Modifier.clickable(
        enabled = enabled,
        interactionSource = interactionSource,
        indication = indication,
        onClick = {
            val currentTime = System.currentTimeMillis()
            if (currentTime - lastClickTime >= 500L) {
                lastClickTime = currentTime
                onClick()
            }
        }
    )
}