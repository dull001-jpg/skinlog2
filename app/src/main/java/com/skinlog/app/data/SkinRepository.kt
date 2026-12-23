package com.skinlog.app.data

import androidx.room.withTransaction
import com.skinlog.app.data.local.IngredientEntity
import com.skinlog.app.data.local.JournalEntity
import com.skinlog.app.data.local.PhotoEntity
import com.skinlog.app.data.local.ProductEntity
import com.skinlog.app.data.local.ProfileEntity
import com.skinlog.app.data.local.RoutineStepEntity
import com.skinlog.app.data.local.SkinDatabase
import com.skinlog.app.data.local.UsageEntity
import com.skinlog.app.data.photo.PhotoStore
import com.skinlog.app.domain.IngredientCatalog
import com.skinlog.app.domain.Period
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class SkinRepository(private val db: SkinDatabase, val photoStore: PhotoStore) {
    fun profiles() = db.profiles().observe()
    fun products() = db.products().observe()
    fun ingredients() = db.ingredients().observe()
    fun routine(profileId: Long) = db.routines().observe(profileId)
    fun usage(profileId: Long) = db.usage().observe(profileId)
    fun journal(profileId: Long) = db.journal().observe(profileId)
    fun photos(profileId: Long) = db.photos().observe(profileId)

    suspend fun seedIngredients() {
        db.ingredients().insertAll(IngredientCatalog.entries.map {
            IngredientEntity(
                name = it.name, group = it.group, description = it.description,
                caution = it.caution, aliases = it.aliases.joinToString("\n")
            )
        })
    }

    /** Returns the id of the saved profile. */
    suspend fun saveProfile(profile: ProfileEntity): Long {
        val rowId = db.profiles().upsert(profile)
        return if (profile.id == 0L) rowId else profile.id
    }

    suspend fun deleteProfile(profile: ProfileEntity) {
        val files = db.photos().forProfile(profile.id).map { it.fileName }
        db.profiles().delete(profile)
        files.forEach(photoStore::delete)
    }

    suspend fun allProducts() = db.products().all()

    suspend fun saveProduct(product: ProductEntity) = db.withTransaction {
        db.products().upsert(product)
        if (product.archived) db.routines().deleteForProduct(product.id)
    }

    suspend fun deleteProduct(product: ProductEntity) = db.products().delete(product)

    suspend fun addStep(profileId: Long, productId: Long, period: Period) = db.withTransaction {
        val next = db.routines().maxPosition(profileId, period) + 1
        db.routines().insert(RoutineStepEntity(profileId = profileId, productId = productId, period = period, position = next))
    }

    suspend fun removeStep(step: RoutineStepEntity) = db.routines().delete(step)

    suspend fun reorder(steps: List<RoutineStepEntity>) =
        db.routines().upsertAll(steps.mapIndexed { i, step -> step.copy(position = i) })

    suspend fun setUsed(profileId: Long, productId: Long, date: Long, period: Period, used: Boolean) {
        if (used) db.usage().insert(UsageEntity(profileId = profileId, productId = productId, date = date, period = period))
        else db.usage().delete(profileId, productId, date, period)
    }

    /** One entry per profile per day: saving again for a date replaces it. */
    suspend fun saveJournal(entry: JournalEntity) = db.withTransaction {
        val existing = db.journal().find(entry.profileId, entry.date)
        db.journal().upsert(entry.copy(id = existing?.id ?: 0))
    }

    suspend fun deleteJournal(entry: JournalEntity) = db.journal().delete(entry)

    suspend fun addPhoto(photo: PhotoEntity) = db.photos().insert(photo)

    suspend fun deletePhoto(photo: PhotoEntity) {
        db.photos().delete(photo)
        photoStore.delete(photo.fileName)
    }

    suspend fun saveIngredient(item: IngredientEntity) = db.ingredients().upsert(item)
    suspend fun deleteIngredient(item: IngredientEntity) = db.ingredients().delete(item)

    /** All records as JSON. Photo files are not embedded. */
    suspend fun exportJson(): String {
        val root = JSONObject().put("app", "SkinLog").put("formatVersion", 1)
        fun <T> array(items: List<T>, map: JSONObject.(T) -> Unit) =
            JSONArray().also { out -> items.forEach { out.put(JSONObject().apply { map(it) }) } }

        root.put("profiles", array(db.profiles().all()) {
            put("id", it.id); put("name", it.name); put("skinType", it.skinType.name)
            put("concerns", it.concerns); put("sensitivities", it.sensitivities); put("notes", it.notes)
        })
        root.put("products", array(db.products().all()) {
            put("id", it.id); put("name", it.name); put("brand", it.brand); put("category", it.category.name)
            put("ingredients", it.ingredientsText); put("notes", it.notes); put("barcode", it.barcode); put("archived", it.archived)
        })
        root.put("routineSteps", array(db.routines().all()) {
            put("profileId", it.profileId); put("productId", it.productId); put("period", it.period.name); put("position", it.position)
        })
        root.put("usage", array(db.usage().all()) {
            put("profileId", it.profileId); put("productId", it.productId); put("epochDay", it.date); put("period", it.period.name)
        })
        root.put("journal", array(db.journal().all()) {
            put("profileId", it.profileId); put("epochDay", it.date); put("acne", it.acne); put("irritation", it.irritation)
            put("dryness", it.dryness); put("oiliness", it.oiliness); put("notes", it.notes)
        })
        root.put("photos", array(db.photos().all()) {
            put("profileId", it.profileId); put("epochDay", it.date); put("file", it.fileName); put("area", it.area); put("note", it.note)
        })
        root.put("customIngredients", array(db.ingredients().all().filter { it.custom }) {
            put("name", it.name); put("group", it.group.name); put("description", it.description); put("caution", it.caution)
        })
        return root.toString(2)
    }

    suspend fun eraseAll() {
        withContext(Dispatchers.IO) { db.clearAllTables() }
        photoStore.deleteAll()
        seedIngredients()
    }
}
