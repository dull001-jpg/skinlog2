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
fun ProfilesScreen(app: AppViewModel, back: () -> Unit, open: (String) -> Unit) {
    val profiles by app.profiles.collectAsStateWithLifecycle()
    val settings by app.settings.collectAsStateWithLifecycle()
    Screen("Skin profiles", back) {
        item { Button(onClick = { open("profile/0") }) { Text("Add profile") } }
        items(profiles.orEmpty(), key = { it.id }) { p ->
            SectionCard(p.name, onClick = { app.select(p.id) }) {
                Muted("${p.skinType.label} skin" + if (p.id == settings.activeProfileId) " · Active" else " · Tap to use")
                TextButton(onClick = { open("profile/${p.id}") }) { Text("Edit") }
            }
        }
    }
}

@Composable
fun ProfileEditor(app: AppViewModel, id: Long, back: () -> Unit) {
    val profiles by app.profiles.collectAsStateWithLifecycle()
    val existing = profiles?.firstOrNull { it.id == id }
    if (profiles == null || (id != 0L && existing == null)) {
        Screen("Profile", back) { item { Muted("Loading…") } }
        return
    }
    var name by rememberSaveable { mutableStateOf(existing?.name.orEmpty()) }
    var type by rememberSaveable { mutableStateOf(existing?.skinType ?: SkinType.NORMAL) }
    var concerns by rememberSaveable { mutableStateOf(existing?.concerns.orEmpty()) }
    var sensitivities by rememberSaveable { mutableStateOf(existing?.sensitivities.orEmpty()) }
    var notes by rememberSaveable { mutableStateOf(existing?.notes.orEmpty()) }
    var submitted by rememberSaveable { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }
    val nameError = Validation.name(name)

    Screen(if (id == 0L) "New profile" else "Edit profile", back) {
        item { Field(name, { name = it }, "Name", if (submitted) nameError else null) }
        item { Text("Skin type"); Chips(SkinType.values().toList(), { it.label }, { it == type }) { type = it } }
        item {
            Text("Concerns")
            val chosen = concerns.split(',').filter { it.isNotEmpty() }.toSet()
            Chips(Concern.values().toList(), { it.label }, { it.name in chosen }) {
                concerns = (if (it.name in chosen) chosen - it.name else chosen + it.name).joinToString(",")
            }
        }
        item { Field(sensitivities, { sensitivities = it.take(500) }, "Sensitivities (ingredients, comma separated)") }
        item { Field(notes, { notes = it.take(2000) }, "Notes", singleLine = false) }
        item {
            Button(onClick = {
                submitted = true
                if (nameError == null) {
                    app.saveProfile(ProfileEntity(id, name.trim(), type, concerns, sensitivities.trim(), notes.trim()))
                    back()
                }
            }) { Text("Save") }
            if (existing != null) TextButton(onClick = { confirm = true }) { Text("Delete profile") }
        }
    }
    if (confirm && existing != null) ConfirmDialog(
        "Delete profile?", "Its routines, journal, history and photos will be permanently removed.", "Delete",
        { app.deleteProfile(existing); back() }, { confirm = false }
    )
}

@Composable
fun ProductsScreen(products: ProductViewModel, open: (String) -> Unit) {
    val all by products.products.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    val shown = all.filter {
        it.name.contains(query, true) || it.brand.contains(query, true) || it.ingredientsText.contains(query, true)
    }
    Screen("Products") {
        item { Button(onClick = { products.draft = null; open("product/0") }) { Text("Add product") } }
        item { Field(query, { query = it }, "Filter by name, brand or ingredient") }
        if (shown.isEmpty()) item { Muted(if (all.isEmpty()) "No products yet." else "No matches.") }
        items(shown, key = { it.id }) { p ->
            SectionCard(p.name, onClick = { open("product/${p.id}") }) {
                Muted(listOf(p.brand, p.category.label, if (p.archived) "Archived" else "").filter { it.isNotBlank() }.joinToString(" · "))
            }
        }
    }
}

@Composable
fun ProductEditor(products: ProductViewModel, insights: InsightsViewModel, id: Long, back: () -> Unit) {
    val all by products.products.collectAsStateWithLifecycle()
    val data by insights.insights.collectAsStateWithLifecycle()
    val existing = all.firstOrNull { it.id == id }
    if (id != 0L && existing == null) {
        Screen("Product", back) { item { Muted("Loading…") } }
        return
    }
    val initial = existing ?: products.draft
    var name by rememberSaveable { mutableStateOf(initial?.name.orEmpty()) }
    var brand by rememberSaveable { mutableStateOf(initial?.brand.orEmpty()) }
    var category by rememberSaveable { mutableStateOf(initial?.category ?: ProductCategory.OTHER) }
    var ingredients by rememberSaveable { mutableStateOf(initial?.ingredientsText.orEmpty()) }
    var notes by rememberSaveable { mutableStateOf(initial?.notes.orEmpty()) }
    var barcode by rememberSaveable { mutableStateOf(initial?.barcode.orEmpty()) }
    var archived by rememberSaveable { mutableStateOf(initial?.archived ?: false) }
    var submitted by rememberSaveable { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }
    val nameError = Validation.name(name)
    val recognised = data.index.recognised(ingredients)

    Screen(if (id == 0L) "New product" else "Edit product", back) {
        item { Field(name, { name = it }, "Product name", if (submitted) nameError else null) }
        item { Field(brand, { brand = it.take(80) }, "Brand") }
        item { Chips(ProductCategory.values().toList(), { it.label }, { it == category }) { category = it } }
        item { Field(ingredients, { ingredients = it.take(4000) }, "Ingredients (from the label)", singleLine = false) }
        if (recognised.isNotEmpty()) item {
            SectionCard("Recognised ingredients") {
                recognised.forEach { Text("${it.name} · ${it.group.label}", style = MaterialTheme.typography.bodyMedium) }
            }
        }
        item { Field(barcode, { barcode = it.take(32) }, "Barcode (optional)") }
        item { Field(notes, { notes = it.take(2000) }, "Notes", singleLine = false) }
        item { Chips(listOf("Archived"), { it }, { archived }) { archived = !archived } }
        item {
            Button(onClick = {
                submitted = true
                if (nameError == null) {
                    products.save(ProductEntity(id, name.trim(), brand.trim(), category, ingredients.trim(), notes.trim(), barcode.trim(), archived))
                    products.draft = null
                    back()
                }
            }) { Text("Save") }
            if (existing != null) TextButton(onClick = { confirm = true }) { Text("Delete product") }
        }
    }
    if (confirm && existing != null) ConfirmDialog(
        "Delete product?", "This also removes its usage history. Archive it instead to keep the history.", "Delete",
        { products.delete(existing); back() }, { confirm = false }
    )
}

@Composable
fun IngredientsScreen(app: AppViewModel, back: () -> Unit) {
    val all by app.ingredients.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var editing by remember { mutableStateOf<IngredientEntity?>(null) }
    val shown = all.filter {
        it.name.contains(query, true) || it.aliases.contains(query, true) || it.group.label.contains(query, true)
    }
    Screen("Ingredients", back) {
        item { Muted("General cosmetic information, not medical advice.") }
        item { Field(query, { query = it }, "Search name, alias or group") }
        item { Button(onClick = { editing = IngredientEntity(name = "", custom = true) }) { Text("Add ingredient") } }
        items(shown, key = { it.id }) { item ->
            SectionCard(item.name, onClick = if (item.custom) ({ editing = item }) else null) {
                Muted(item.group.label + if (item.custom) " · Added by you (tap to edit)" else "")
                if (item.description.isNotBlank()) Text(item.description)
                if (item.caution.isNotBlank()) Muted("Caution: ${item.caution}")
            }
        }
    }
    editing?.let { item ->
        var name by remember(item) { mutableStateOf(item.name) }
        var group by remember(item) { mutableStateOf(item.group) }
        var description by remember(item) { mutableStateOf(item.description) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text("Ingredient") },
            text = {
                androidx.compose.foundation.lazy.LazyColumn {
                    item {
                        Field(name, { name = it.take(80) }, "Name", Validation.name(name))
                        Chips(IngredientGroup.values().toList(), { it.label }, { it == group }) { group = it }
                        Field(description, { description = it.take(500) }, "Description", singleLine = false)
                        if (item.id != 0L) TextButton(onClick = { app.deleteIngredient(item); editing = null }) { Text("Delete") }
                    }
                }
            },
            confirmButton = {
                TextButton(enabled = Validation.name(name) == null, onClick = {
                    app.saveIngredient(item.copy(name = name.trim(), group = group, description = description.trim()))
                    editing = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun SearchScreen(app: AppViewModel, products: ProductViewModel, back: () -> Unit, open: (String) -> Unit) {
    val settings by app.settings.collectAsStateWithLifecycle()
    val state by products.search.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    fun use(r: SearchResult) {
        products.draft = ProductEntity(name = r.name, brand = r.brand, ingredientsText = r.ingredientsText, barcode = r.barcode)
        open("product/0")
    }
    Screen("Product search", back) {
        item { Field(query, { query = it }, "Name, brand, ingredient or barcode") }
        item {
            Button(onClick = { products.search(query) }, enabled = !state.loading) { Text("Search") }
            Muted(
                if (settings.onlineSearch) "Online search is on: your search text is sent to Open Beauty Facts."
                else "Searching this device only. Turn on online search in Settings."
            )
        }
        if (state.loading) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
        state.error?.let { item { Text(it, color = MaterialTheme.colorScheme.error) } }
        if (state.searched && state.local.isEmpty() && state.online.isEmpty()) item { Muted("No results.") }
        items(state.local) { r -> SectionCard(r.name) { Muted("${r.brand} · ${r.source}") } }
        items(state.online) { r ->
            SectionCard(r.name) {
                Muted("${r.brand} · ${r.source} (community data, check the label)")
                if (r.ingredientsText.isNotBlank()) Muted(r.ingredientsText.take(160))
                TextButton(onClick = { use(r) }) { Text("Review and add") }
            }
        }
    }
}
