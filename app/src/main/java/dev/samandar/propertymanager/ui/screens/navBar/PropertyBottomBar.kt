package dev.samandar.propertymanager.ui.screens.navBar

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ─────────────────────────────────────────────────────────────
//  PropertyBottomBar
// ─────────────────────────────────────────────────────────────

@Composable
fun PropertyBottomBar(
    currentRoute:  String,
    onHomeClick:   () -> Unit,
    onTenantClick: () -> Unit,
    onAddClick:    () -> Unit
) {
    Surface(
        modifier        = Modifier.fillMaxWidth(),
        shape           = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        color           = MaterialTheme.colorScheme.surface,
        tonalElevation  = 0.dp,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(64.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment     = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            BottomNavItem(
                selected = currentRoute == "home",
                onClick  = onHomeClick,
                icon     = BottomDestination.Home.icon,
                label    = "Bosh sahifa",
                modifier = Modifier.weight(1f)
            )

            AddFab(onClick = onAddClick)

            BottomNavItem(
                selected = currentRoute == "tenants",
                onClick  = onTenantClick,
                icon     = BottomDestination.Tenants.icon,
                label    = "Ijarachilar",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────
//  BottomNavItem
//  — pill BG renders via separate Box BEHIND icon (z-order fix)
//  — icon + label color always driven from `selected` state
//  — haptic feedback on tap
// ─────────────────────────────────────────────────────────────

@Composable
private fun BottomNavItem(
    selected: Boolean,
    onClick:  () -> Unit,
    icon:     ImageVector,
    label:    String,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current

    // Colors
    val activeColor   = MaterialTheme.colorScheme.primary
    val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)

    val contentColor by animateColorAsState(
        targetValue   = if (selected) activeColor else inactiveColor,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label         = "itemColor"
    )

    // Subtle scale bounce on select
    val scale by animateFloatAsState(
        targetValue   = if (selected) 1.08f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness    = Spring.StiffnessMedium
        ),
        label = "itemScale"
    )

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication        = null
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            }
            .padding(vertical = 4.dp)
            .scale(scale),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Pill + icon layered correctly
        Box(
            modifier         = Modifier
                .width(52.dp)
                .height(28.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector        = icon,
                contentDescription = label,
                tint               = contentColor,
                modifier           = Modifier.size(28.dp)
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────
//  Centre FAB — haptic + scale press feedback
// ─────────────────────────────────────────────────────────────

@Composable
private fun AddFab(onClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current

    FloatingActionButton(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onClick()
        },
        modifier       = Modifier
            .padding(horizontal = 12.dp)
            .size(50.dp),
        shape          = CircleShape,
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor   = MaterialTheme.colorScheme.onPrimary,
        elevation      = FloatingActionButtonDefaults.elevation(
            defaultElevation  = 6.dp,
            pressedElevation  = 2.dp,
            focusedElevation  = 6.dp,
            hoveredElevation  = 8.dp
        )
    ) {
        Icon(
            imageVector        = BottomDestination.Add.icon,
            contentDescription = "Yangi qo'shish",
            modifier           = Modifier.size(22.dp)
        )
    }
}