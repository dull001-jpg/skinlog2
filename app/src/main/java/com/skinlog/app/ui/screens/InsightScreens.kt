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
fun HistoryScreen(routines: RoutineViewModel, products: ProductViewModel, back: () -> Unit) {
    val usage by routines.usage.collectAsStateWithLifecycle()
    val all by products.products.collectAsStateWithLifecycle()
    val byId = all.associateBy { it.id }
    Screen("Usage history", back) {
        if (usage.isEmpty()) item { Muted("Tick steps in your routine to build a history.") }
        items(usage.groupBy { it.date }.toList()) { (date, rows) ->
            SectionCard(formatDate(date)) {
                rows.forEach { Text("${it.period.label}: ${byId[it.productId]?.name ?: "Removed product"}") }
            }
        }
    }
}

@Composable
fun AnalyticsScreen(insights: InsightsViewModel, back: () -> Unit) {
    val data by insights.insights.collectAsStateWithLifecycle()
    var days by rememberSaveable { mutableStateOf(30) }
    val now = today()
    val metrics = listOf<Pair<String, (DayLog) -> Int>>(
        "Breakouts" to { it.acne }, "Irritation" to { it.irritation },
        "Dryness" to { it.dryness }, "Oiliness" to { it.oiliness }
    )
    Screen("Analytics", back) {
        item { Chips(listOf(14, 30, 90), { "$it days" }, { it == days }) { days = it } }
        if (data.logs.isEmpty()) item { Muted("No journal entries yet, so there is nothing to chart.") }
        else items(metrics) { (label, value) ->
            val series = Analytics.series(data.logs, now, days, value)
            val average = Analytics.average(series)
            SectionCard(label) {
                Muted(if (average == null) "No entries in this period" else "Average %.1f of 5".format(average))
                LineChart(series, MaterialTheme.colorScheme.secondary, "$label over $days days")
            }
        }
        item {
            val counts = Analytics.dailyUsage(data.usage, now, 14)
            SectionCard("Products applied per day, last 14 days") {
                Muted("Total: ${counts.sum()}")
                BarChart(counts, "Daily product applications for the last 14 days")
            }
        }
    }
}

@Composable
fun ReactionsScreen(insights: InsightsViewModel, back: () -> Unit) {
    val data by insights.insights.collectAsStateWithLifecycle()
    val report = data.reactions
    Screen("Reaction analysis", back) {
        item {
            Muted("Compares your scores on days after using a product with other days. A link is not proof of cause, and this is not a diagnosis. Stop using anything that causes swelling, blistering or severe pain and get medical help.")
        }
        if (!report.enoughData) item {
            SectionCard("Not enough data yet") {
                Text("${report.journalDays} of ${ReactionAnalyzer.MIN_JOURNAL_DAYS} journal days recorded.")
            }
        } else if (report.suspects.isEmpty()) item {
            SectionCard("No clear association") { Text("No product stands out in your records.") }
        }
        items(report.suspects) { s ->
            SectionCard("${s.productName}: ${s.symptom.label.lowercase()}") {
                Text(s.confidence.label)
                Muted("Average %.1f on %d days after use, %.1f on %d other days.".format(s.exposedAverage, s.exposedDays, s.unexposedAverage, s.unexposedDays))
            }
        }
        if (report.sharedIngredients.isNotEmpty()) item {
            SectionCard("Ingredients shared by flagged products") { Text(report.sharedIngredients.joinToString()) }
        }
    }
}

@Composable
fun RecommendationsScreen(insights: InsightsViewModel, back: () -> Unit) {
    val data by insights.insights.collectAsStateWithLifecycle()
    Screen("Recommendations", back) {
        item { Muted("Rule-based suggestions from your own profile, routine and journal. Not medical advice.") }
        if (data.recommendations.isEmpty()) item { Muted("Nothing to suggest right now.") }
        items(data.recommendations) { r -> SectionCard(r.title) { Muted(r.reason) } }
    }
}

@Composable
fun SettingsScreen(app: AppViewModel, back: () -> Unit) {
    val settings by app.settings.collectAsStateWithLifecycle()
    var confirm by remember { mutableStateOf(false) }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) app.export(uri)
    }
    @Composable
    fun toggle(title: String, detail: String, checked: Boolean, set: (Boolean) -> Unit) {
        SectionCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { Text(title); Muted(detail) }
                Switch(checked, set)
            }
        }
    }
    Screen("Settings and privacy", back) {
        item {
            SectionCard("Theme") {
                Chips(ThemeMode.values().toList(), { it.label }, { it == settings.theme }) { mode -> app.updateSettings { it.copy(theme = mode) } }
            }
        }
        item {
            toggle("Online product search", "Sends search text to Open Beauty Facts.", settings.onlineSearch) { on -> app.updateSettings { it.copy(onlineSearch = on) } }
        }
        item {
            toggle("Community", "Uses Supabase. Only your account and posts are sent.", settings.community) { on -> app.updateSettings { it.copy(community = on) } }
        }
        item {
            toggle("Block screenshots", "Also hides content in the recent apps view.", settings.blockScreenshots) { on -> app.updateSettings { it.copy(blockScreenshots = on) } }
        }
        item {
            SectionCard("Your data") {
                Muted("Export includes all records as JSON. Photo files are not included.")
                Button(onClick = { export.launch("skinlog-export.json") }) { Text("Export data") }
                TextButton(onClick = { confirm = true }) { Text("Erase all data") }
            }
        }
        item { Muted("SkinLog does not use analytics or advertising. Android cloud backup is disabled for this app.") }
    }
    if (confirm) ConfirmDialog(
        "Erase everything?", "All profiles, products, journal entries and photos on this device will be deleted. Community posts stay on the server.",
        "Erase", { app.eraseEverything() }, { confirm = false }
    )
}

@Composable
fun CommunityScreen(app: AppViewModel, community: CommunityViewModel, back: () -> Unit, open: (String) -> Unit) {
    val settings by app.settings.collectAsStateWithLifecycle()
    val state by community.state.collectAsStateWithLifecycle()
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var author by rememberSaveable { mutableStateOf("") }
    var body by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(settings.community) { if (settings.community && community.configured) community.refresh() }

    Screen("Community", back) {
        if (!community.configured) {
            item { SectionCard("Not configured") { Muted("This build has no Supabase credentials. See the README to enable the community. All other features work without it.") } }
            return@Screen
        }
        if (!settings.community) {
            item {
                SectionCard("Community is off") {
                    Muted("Turn it on in Settings to connect.")
                    Button(onClick = { open("settings") }) { Text("Open settings") }
                }
            }
            return@Screen
        }
        if (state.busy) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
        if (state.signedInEmail == null) {
            val valid = Validation.email(email) == null && Validation.password(password) == null
            item { OutlinedTextField(email, { email = it }, label = { Text("Email") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth()) }
            item { OutlinedTextField(password, { password = it }, label = { Text("Password (8+ characters)") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), modifier = Modifier.fillMaxWidth()) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { community.signIn(email, password) }, enabled = valid && !state.busy) { Text("Sign in") }
                    OutlinedButton(onClick = { community.signUp(email, password) }, enabled = valid && !state.busy) { Text("Create account") }
                }
            }
        } else {
            item {
                SectionCard("Share with the community") {
                    Muted("Posts are public to signed-in members. Do not include personal details.")
                    Field(author, { author = it.take(40) }, "Display name")
                    Field(body, { body = it.take(1000) }, "Post", singleLine = false)
                    Button(
                        onClick = { community.post(author, body); body = "" },
                        enabled = !state.busy && Validation.name(author, max = 40) == null && Validation.postBody(body) == null
                    ) { Text("Post") }
                }
            }
            item {
                Row {
                    TextButton(onClick = { community.refresh() }) { Text("Refresh") }
                    TextButton(onClick = { community.signOut() }) { Text("Sign out") }
                }
            }
            if (state.posts.isEmpty() && !state.busy) item { Muted("No posts to show.") }
            items(state.posts, key = { it.id }) { p ->
                SectionCard(p.author) {
                    Text(p.body)
                    Muted(p.createdAt.take(10))
                    if (p.userId == state.userId) TextButton(onClick = { community.delete(p.id) }) { Text("Delete") }
                    else TextButton(onClick = { community.report(p.id) }) { Text("Report") }
                }
            }
        }
    }
}
