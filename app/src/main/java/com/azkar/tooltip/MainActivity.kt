package com.azkar.tooltip

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                TooltipPlayground()
            }
        }
    }
}

@Composable
fun TooltipPlayground() {
    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            item {
                Text(
                    "Tooltip Playground",
                    style = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold)
                )
                Text(
                    "Tap each button to show its tooltip.",
                    style = TextStyle(fontSize = 14.sp, color = Color(0xFF64748B))
                )
            }

            // Demo 1: Top tooltip (default)
            item { DemoLabel("1. Top Tooltip (default)") }
            item { TopTooltipDemo() }

            // Demo 2: Bottom tooltip
            item { DemoLabel("2. Bottom Tooltip") }
            item { BottomTooltipDemo() }

            // Demo 3: Start & End tooltips
            item { DemoLabel("3. Start & End Tooltips") }
            item { StartEndTooltipDemo() }

            // Demo 4: Auto-positioning (near top edge → flips to bottom)
            item { DemoLabel("4. Auto-Flip (button is at top — tooltip goes below)") }
            item { AutoFlipDemo() }

            // Demo 5: Spotlight mode
            item { DemoLabel("5. Onboarding Spotlight") }
            item { SpotlightDemo() }

            // Demo 6: Custom theme
            item { DemoLabel("6. Custom Themed Tooltip") }
            item { CustomThemeDemo() }


            item { Spacer(Modifier.height(64.dp)) }
        }
    }
}

@Composable
private fun DemoLabel(text: String) {
    Text(text, style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Color(0xFF6750A4)))
}

// ── Demo 1: Top Tooltip ──

@Composable
private fun TopTooltipDemo() {
    var show by remember { mutableStateOf(false) }

    TooltipAnchor(
        tooltip = { Text("Add a new item to your list", color = Color.White, fontSize = 13.sp) },
        visible = show,
        onDismiss = { show = false },
        preferredPlacement = TooltipPlacement.Top
    ) {
        IconButton(onClick = { show = !show }) {
            Icon(Icons.Default.Add, contentDescription = "Add", tint = Color(0xFF6750A4))
        }
    }
}

// ── Demo 2: Bottom Tooltip ──

@Composable
private fun BottomTooltipDemo() {
    var show by remember { mutableStateOf(false) }

    TooltipAnchor(
        tooltip = { Text("Share this page with friends", color = Color.White, fontSize = 13.sp) },
        visible = show,
        onDismiss = { show = false },
        preferredPlacement = TooltipPlacement.Bottom
    ) {
        IconButton(onClick = { show = !show }) {
            Icon(Icons.Default.Share, contentDescription = "Share", tint = Color(0xFF009688))
        }
    }
}

// ── Demo 3: Start & End ──

@Composable
private fun StartEndTooltipDemo() {
    var showStart by remember { mutableStateOf(false) }
    var showEnd by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        TooltipAnchor(
            tooltip = { Text("Edit profile", color = Color.White, fontSize = 13.sp) },
            visible = showStart,
            onDismiss = { showStart = false },
            preferredPlacement = TooltipPlacement.End
        ) {
            IconButton(onClick = { showStart = !showStart }) {
                Icon(Icons.Default.Edit, contentDescription = "Edit", tint = Color(0xFF1976D2))
            }
        }

        TooltipAnchor(
            tooltip = { Text("Remove from favorites", color = Color.White, fontSize = 13.sp) },
            visible = showEnd,
            onDismiss = { showEnd = false },
            preferredPlacement = TooltipPlacement.Start
        ) {
            IconButton(onClick = { showEnd = !showEnd }) {
                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFF44336))
            }
        }
    }
}

// ── Demo 4: Auto-Flip ──

@Composable
private fun AutoFlipDemo() {
    var show by remember { mutableStateOf(false) }

    Text(
        "This button prefers Top, but the tooltip auto-flips to Bottom since we're near the top.",
        fontSize = 12.sp, color = Color.Gray
    )

    TooltipAnchor(
        tooltip = {
            Text(
                "I wanted to go above, but there's no space! So I flipped below automatically.",
                color = Color.White, fontSize = 13.sp
            )
        },
        visible = show,
        onDismiss = { show = false },
        preferredPlacement = TooltipPlacement.Top
    ) {
        Button(onClick = { show = !show }) {
            Text("Tap me (prefers Top)")
        }
    }
}

// ── Demo 5: Spotlight ──

@Composable
private fun SpotlightDemo() {
    var show by remember { mutableStateOf(false) }

    TooltipAnchor(
        tooltip = {
            Text(
                "⭐ This is a featured action!\nTap it to add to favorites.",
                color = Color.White, fontSize = 13.sp
            )
        },
        visible = show,
        onDismiss = { show = false },
        showSpotlight = true,
        preferredPlacement = TooltipPlacement.Bottom
    ) {
        IconButton(onClick = { show = !show }) {
            Icon(Icons.Default.Star, contentDescription = "Feature", tint = Color(0xFFFFA726))
        }
    }
}

// ── Demo 6: Custom Theme ──

@Composable
private fun CustomThemeDemo() {
    var show by remember { mutableStateOf(false) }

    val warmColors = TooltipDefaults.colors(
        background = Color(0xFFFF5722),
        arrowColor = Color(0xFFFF5722),
        text = Color.White
    )

    val largeStyle = TooltipDefaults.style(
        cornerRadius = 16.dp,
        padding = PaddingValues(16.dp),
        arrowWidth = 18.dp,
        arrowHeight = 10.dp,
        maxWidth = 280.dp
    )

    TooltipAnchor(
        tooltip = { Text("🎨 Custom orange theme with larger padding and arrow!", color = Color.White, fontSize = 14.sp) },
        visible = show,
        onDismiss = { show = false },
        colors = warmColors,
        style = largeStyle,
        preferredPlacement = TooltipPlacement.Bottom
    ) {
        Button(onClick = { show = !show }) {
            Text("Custom Theme")
        }
    }
}

