package com.ian.sysinfo.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

private val shimmerGradient = listOf(Color(0xFF1A2029), Color(0xFF262D38), Color(0xFF1A2029))

@Composable
fun ShimmerLayout(screen: String = "default") {
    val shimmer = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        shimmer.animateTo(1f, infiniteRepeatable(tween(1000, easing = LinearEasing), RepeatMode.Restart))
    }
    val x = shimmer.value * 1200f - 300f

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        when (screen) {
            "dashboard" -> {
                item { SkeletonCard(x, lines = 5) }
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        SkeletonDonut(x, Modifier.weight(1f))
                        SkeletonDonut(x, Modifier.weight(1f))
                    }
                }
                item { SkeletonCard(x, lines = 4, hasIcon = true) }
                item { SkeletonCard(x, lines = 3, expandable = true) }
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        SkeletonCard(x, Modifier.weight(1f), lines = 3, hasIcon = true)
                        SkeletonCard(x, Modifier.weight(1f), lines = 3, hasIcon = true)
                    }
                }
            }
            "profile" -> {
                item { Spacer(Modifier.height(32.dp)) }
                item { SkeletonAvatar(x) }
                item { Spacer(Modifier.height(28.dp)) }
                item { SkeletonCard(x, lines = 4) }
                item { SkeletonCard(x, lines = 2) }
            }
            else -> {
                item { SkeletonCard(x, lines = 5) }
                item { SkeletonCard(x, lines = 6, hasIcon = true) }
                item { SkeletonCard(x, lines = 7, hasIcon = true) }
            }
        }
    }
}

@Composable
private fun SkeletonShimmer(x: Float) = Brush.horizontalGradient(
    shimmerGradient, startX = x * 0.5f, endX = x * 0.5f + 600f
)

@Composable
private fun SkeletonCard(x: Float, modifier: Modifier = Modifier, lines: Int, hasIcon: Boolean = false, expandable: Boolean = false) {
    Box(
        modifier.clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surface).padding(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (hasIcon) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(SkeletonShimmer(x)))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.fillMaxWidth(0.6f).height(14.dp).clip(RoundedCornerShape(4.dp)).background(SkeletonShimmer(x)))
                        Box(Modifier.fillMaxWidth(0.4f).height(10.dp).clip(RoundedCornerShape(4.dp)).background(SkeletonShimmer(x)))
                    }
                }
            } else {
                Box(Modifier.fillMaxWidth(0.35f).height(14.dp).clip(RoundedCornerShape(4.dp)).background(SkeletonShimmer(x)))
            }
            repeat(if (hasIcon) lines - 1 else lines - 1) {
                Box(Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(4.dp)).background(SkeletonShimmer(x)))
            }
            Box(Modifier.fillMaxWidth(0.75f).height(12.dp).clip(RoundedCornerShape(4.dp)).background(SkeletonShimmer(x)))
            if (expandable) {
                Spacer(Modifier.height(4.dp))
                Box(Modifier.fillMaxWidth(0.5f).height(10.dp).clip(RoundedCornerShape(4.dp)).background(SkeletonShimmer(x)))
            }
        }
    }
}

@Composable
private fun SkeletonDonut(x: Float, modifier: Modifier = Modifier) {
    Box(
        modifier.clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surface).padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(60.dp).clip(CircleShape).background(SkeletonShimmer(x)))
            Box(Modifier.width(60.dp).height(14.dp).clip(RoundedCornerShape(4.dp)).background(SkeletonShimmer(x)))
            Box(Modifier.width(80.dp).height(10.dp).clip(RoundedCornerShape(4.dp)).background(SkeletonShimmer(x)))
            Box(Modifier.width(40.dp).height(10.dp).clip(RoundedCornerShape(4.dp)).background(SkeletonShimmer(x)))
        }
    }
}

@Composable
private fun SkeletonAvatar(x: Float) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(80.dp).clip(CircleShape).background(SkeletonShimmer(x)))
        Spacer(Modifier.height(20.dp))
        Box(Modifier.width(140.dp).height(18.dp).clip(RoundedCornerShape(4.dp)).background(SkeletonShimmer(x)))
        Spacer(Modifier.height(8.dp))
        Box(Modifier.width(80.dp).height(12.dp).clip(RoundedCornerShape(4.dp)).background(SkeletonShimmer(x)))
    }
}

@Composable
fun PopupButton(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().height(52.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color),
        enabled = enabled
    ) {
        Text(text, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun PopupOption(
    title: String,
    subtitle: String = "",
    selected: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                if (subtitle.isNotEmpty()) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (selected) {
                Text("✓", color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun FullScreenTool(
    visible: Boolean,
    onDismiss: () -> Unit,
    title: String = "",
    content: @Composable () -> Unit
) {
    if (visible) {
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                Column(Modifier.fillMaxSize()) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Filled.Close, "Close", modifier = Modifier.size(20.dp))
                        }
                        if (title.isNotEmpty()) {
                            Text(
                                title,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    HorizontalDivider()
                    Box(
                        Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    ) {
                        content()
                    }
                }
            }
        }
    }
}
