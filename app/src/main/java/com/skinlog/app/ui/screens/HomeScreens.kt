package com.skinlog.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.skinlog.app.data.local.*
import com.skinlog.app.data.prefs.ThemeMode
import com.skinlog.app.data.remote.SearchResult
import com.skinlog.app.domain.*
import com.skinlog.app.ui.components.*
import com.skinlog.app.ui.viewmodel.*

@Composable
fun HomeScreen(
    app: AppViewModel, routines: RoutineViewModel, journal: JournalViewModel,
    insights: InsightsViewModel, open: (String) -> Unit
) {
    val profiles by app.profiles.collectAsStateWithLifecycle()
    val settings by app.settings.collectAsStateWithLifecycle()
    val steps by routines.steps.collectAsStateWithLifecycle()
    val usage by routines.usage.collectAsStateWithLifecycle()
    val entries by journal.entries.collectAsStateWithLifecycle()
    val data by insights.insights.collectAsStateWithLifecycle()
    val now = today()
    val profile = profiles?.firstOrNull { it.id == settings.activeProfileId }

    Screen("SkinLog") {
        if (profiles?.isEmpty() == true) item {
            SectionCard("Welcome") {
                Muted("Create a skin profile to start. Everything stays on this device unless you turn on an online feature.")
                Button(onClick = { open("profile/0") }) { Text("Create profile") }
            }
        }
        if (profile != null) {
            item {
                SectionCard(profile.name, onClick = { open("profiles") }) {
                    Muted("${profile.skinType.label} skin · ${formatDate(now)}")
                }
            }
            item {
                SectionCard("Today's routine", onClick = { open("routines") }) {
                    Period.values().forEach { period ->
                        val planned = steps.filter { it.period == period }
                        val done = planned.count { s -> usage.any { it.date == now && it.period == period && it.productId == s.productId } }
                        Text("${period.label}: " + if (planned.isEmpty()) "not set up" else "$done of ${planned.size} done")
                        if (planned.isNotEmpty()) LinearProgressIndicator(
                            progress = { done.toFloat() / planned.size }, modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Muted("Usage streak: ${Analytics.streak(usage.map { it.date }.toSet(), now)} day(s)")
                }
            }
            item {
                SectionCard("Skin journal", onClick = { open("journal") }) {
                    val entry = entries.firstOrNull { it.date == now }
                    if (entry == null) Muted("Not logged today. Tap to add an entry.")
                    else Text("Breakouts ${entry.acne}/5 · Irritation ${entry.irritation}/5")
                }
            }
            data.recommendations.firstOrNull()?.let { top ->
                item {
                    SectionCard("Suggested next step", onClick = { open("recommendations") }) {
                        Text(top.title)
                        Muted(top.reason)
                    }
                }
            }
            item {
                SectionCard("Breakouts, last 14 days", onClick = { open("analytics") }) {
                    if (data.logs.isEmpty()) Muted("Your chart appears after your first journal entry.")
                    else LineChart(
                        Analytics.series(data.logs, now, 14) { it.acne },
                        MaterialTheme.colorScheme.tertiary, "Breakout scores for the last 14 days"
                    )
                }
            }
        }
    }
}

@Composable
fun MoreScreen(open: (String) -> Unit) {
    val links = listOf(
        "profiles" to "Skin profiles", "ingredients" to "Ingredient database", "search" to "Product search",
        "photos" to "Progress photos", "history" to "Usage history", "analytics" to "Analytics",
        "reactions" to "Reaction analysis", "recommendations" to "Recommendations",
        "community" to "Community", "settings" to "Settings and privacy"
    )
    Screen("More") {
        items(links) { (route, label) -> SectionCard(label, onClick = { open(route) }) {} }
    }
}
