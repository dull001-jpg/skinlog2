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
fun RoutinesScreen(routines: RoutineViewModel, products: ProductViewModel, insights: InsightsViewModel, app: AppViewModel) {
    val steps by routines.steps.collectAsStateWithLifecycle()
    val usage by routines.usage.collectAsStateWithLifecycle()
    val all by products.products.collectAsStateWithLifecycle()
    val data by insights.insights.collectAsStateWithLifecycle()
    val profiles by app.profiles.collectAsStateWithLifecycle()
    val settings by app.settings.collectAsStateWithLifecycle()
    var period by rememberSaveable { mutableStateOf(Period.MORNING) }
    var date by rememberSaveable { mutableStateOf(today()) }
    var picking by remember { mutableStateOf(false) }

    val profile = profiles?.firstOrNull { it.id == settings.activeProfileId }
    val byId = all.associateBy { it.id }
    val list = steps.filter { it.period == period }
    val findings = OverlapDetector.analyse(
        list.mapNotNull { byId[it.productId]?.toInfo() }, data.index,
        profile?.sensitivities?.split(',').orEmpty()
    )

    Screen("Routine") {
        if (profile == null) {
            item { Muted("Create a profile on the Home tab first.") }
            return@Screen
        }
        item { Chips(Period.values().toList(), { it.label }, { it == period }) { period = it } }
        item { DateStepper(date, today()) { date = it } }
        if (list.isEmpty()) item { Muted("No steps in this routine yet.") }
        items(list, key = { it.id }) { step ->
            val product = byId[step.productId] ?: return@items
            val done = usage.any { it.date == date && it.period == period && it.productId == product.id }
            SectionCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(done, { routines.setUsed(product.id, date, period, it) })
                    Column(Modifier.weight(1f)) {
                        Text(product.name)
                        Muted(product.category.label)
                    }
                }
                Row {
                    TextButton(onClick = { routines.move(step, -1) }) { Text("Up") }
                    TextButton(onClick = { routines.move(step, 1) }) { Text("Down") }
                    TextButton(onClick = { routines.remove(step) }) { Text("Remove") }
                }
            }
        }
        item { OutlinedButton(onClick = { picking = true }) { Text("Add step") } }
        if (list.size > 1 || findings.isNotEmpty()) item {
            SectionCard("Ingredient overlap check") {
                if (findings.isEmpty()) Muted("No overlaps found among recognised ingredients. Unlisted or unrecognised ones are not checked.")
                findings.forEach {
                    Text(it.title, color = if (it.severity == Severity.WARNING) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
                    Muted("${it.detail} (${it.products.joinToString()})")
                }
            }
        }
    }
    if (picking) {
        val available = all.filter { p -> !p.archived && list.none { it.productId == p.id } }
        AlertDialog(
            onDismissRequest = { picking = false },
            title = { Text("Add to ${period.label.lowercase()} routine") },
            text = {
                if (available.isEmpty()) Text("No more products to add. Create one on the Products tab.")
                else androidx.compose.foundation.lazy.LazyColumn {
                    items(available, key = { it.id }) { p ->
                        Text(p.name, Modifier.fillMaxWidth().clickable { routines.add(p.id, period); picking = false }.padding(12.dp))
                    }
                }
            },
            confirmButton = { TextButton(onClick = { picking = false }) { Text("Close") } }
        )
    }
}

@Composable
fun JournalScreen(journal: JournalViewModel, app: AppViewModel, open: (String) -> Unit) {
    val entries by journal.entries.collectAsStateWithLifecycle()
    val settings by app.settings.collectAsStateWithLifecycle()
    var date by rememberSaveable { mutableStateOf(today()) }
    val entry = entries.firstOrNull { it.date == date }
    // Form state resets when the day, profile or stored entry changes.
    var acne by remember(date, settings.activeProfileId, entry) { mutableStateOf(entry?.acne ?: 0) }
    var irritation by remember(date, settings.activeProfileId, entry) { mutableStateOf(entry?.irritation ?: 0) }
    var dryness by remember(date, settings.activeProfileId, entry) { mutableStateOf(entry?.dryness ?: 0) }
    var oiliness by remember(date, settings.activeProfileId, entry) { mutableStateOf(entry?.oiliness ?: 0) }
    var notes by remember(date, settings.activeProfileId, entry) { mutableStateOf(entry?.notes.orEmpty()) }
    var confirm by remember { mutableStateOf(false) }

    Screen("Journal") {
        if (settings.activeProfileId == 0L) {
            item { Muted("Create a profile on the Home tab first.") }
            return@Screen
        }
        item { DateStepper(date, today()) { date = it } }
        item {
            SectionCard(if (entry == null) "New entry" else "Saved entry") {
                ScoreSlider("Breakouts", acne) { acne = it }
                ScoreSlider("Irritation", irritation) { irritation = it }
                ScoreSlider("Dryness", dryness) { dryness = it }
                ScoreSlider("Oiliness", oiliness) { oiliness = it }
                Field(notes, { notes = it.take(2000) }, "Notes", singleLine = false)
                Button(onClick = {
                    journal.save(JournalEntity(profileId = 0, date = date, acne = acne, irritation = irritation, dryness = dryness, oiliness = oiliness, notes = notes.trim()))
                }) { Text("Save entry") }
                if (entry != null) TextButton(onClick = { confirm = true }) { Text("Delete entry") }
            }
        }
        item { OutlinedButton(onClick = { open("photos") }) { Text("Progress photos") } }
        items(entries, key = { it.id }) { e ->
            SectionCard(formatDate(e.date), onClick = { date = e.date }) {
                Muted("Breakouts ${e.acne} · Irritation ${e.irritation} · Dryness ${e.dryness} · Oiliness ${e.oiliness}")
                if (e.notes.isNotBlank()) Muted(e.notes.take(120))
            }
        }
    }
    if (confirm && entry != null) ConfirmDialog(
        "Delete entry?", formatDate(entry.date), "Delete", { journal.delete(entry) }, { confirm = false }
    )
}

@Composable
fun PhotosScreen(journal: JournalViewModel, app: AppViewModel, back: () -> Unit) {
    val photos by journal.photos.collectAsStateWithLifecycle()
    val settings by app.settings.collectAsStateWithLifecycle()
    var area by rememberSaveable { mutableStateOf("Face") }
    var selected by remember { mutableStateOf(listOf<Long>()) }
    var viewing by remember { mutableStateOf<PhotoEntity?>(null) }
    var problem by remember { mutableStateOf<String?>(null) }

    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) journal.importPhoto(uri, area)
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) journal.importCapture(area)
    }
    val compare = selected.mapNotNull { id -> photos.firstOrNull { it.id == id } }

    Screen("Progress photos", back) {
        if (settings.activeProfileId == 0L) {
            item { Muted("Create a profile on the Home tab first.") }
            return@Screen
        }
        item { Muted("Stored privately inside the app. Use the same lighting and angle for fair comparison.") }
        item { Chips(listOf("Face", "Left cheek", "Right cheek", "Forehead", "Chin", "Other"), { it }, { it == area }) { area = it } }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    try {
                        camera.launch(journal.photoStore.captureUri())
                    } catch (e: Exception) {
                        problem = "No camera app is available"
                    }
                }) { Text("Take photo") }
                OutlinedButton(onClick = {
                    pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }) { Text("Choose photo") }
            }
            problem?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
        if (compare.size == 2) item {
            SectionCard("Comparison") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    compare.sortedBy { it.date }.forEach { p ->
                        Column(Modifier.weight(1f)) {
                            StoredPhoto(journal.photoStore, p.fileName, 700, Modifier.fillMaxWidth().height(220.dp), ContentScale.Fit)
                            Muted(formatDate(p.date))
                        }
                    }
                }
            }
        }
        if (photos.isEmpty()) item { Muted("No photos yet.") }
        items(photos, key = { it.id }) { p ->
            SectionCard("${p.area} · ${formatDate(p.date)}") {
                StoredPhoto(journal.photoStore, p.fileName, 600, Modifier.fillMaxWidth().height(200.dp).clickable { viewing = p })
                Row {
                    TextButton(onClick = {
                        selected = if (p.id in selected) selected - p.id else (selected + p.id).takeLast(2)
                    }) { Text(if (p.id in selected) "Unselect" else "Compare") }
                }
            }
        }
    }
    viewing?.let { p ->
        AlertDialog(
            onDismissRequest = { viewing = null },
            text = { StoredPhoto(journal.photoStore, p.fileName, 1200, Modifier.fillMaxWidth().height(420.dp), ContentScale.Fit) },
            confirmButton = { TextButton(onClick = { viewing = null }) { Text("Close") } },
            dismissButton = { TextButton(onClick = { journal.deletePhoto(p); selected = selected - p.id; viewing = null }) { Text("Delete photo") } }
        )
    }
}
