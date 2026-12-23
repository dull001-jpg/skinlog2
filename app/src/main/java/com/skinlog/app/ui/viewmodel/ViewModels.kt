package com.skinlog.app.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.skinlog.app.SkinLogApp
import com.skinlog.app.data.local.IngredientEntity
import com.skinlog.app.data.local.JournalEntity
import com.skinlog.app.data.local.PhotoEntity
import com.skinlog.app.data.local.ProductEntity
import com.skinlog.app.data.local.ProfileEntity
import com.skinlog.app.data.local.RoutineStepEntity
import com.skinlog.app.data.local.UsageEntity
import com.skinlog.app.data.prefs.Settings
import com.skinlog.app.data.remote.CommunityPost
import com.skinlog.app.data.remote.LocalProductSearch
import com.skinlog.app.data.remote.SearchResult
import com.skinlog.app.domain.Concern
import com.skinlog.app.domain.DayLog
import com.skinlog.app.domain.IngredientCatalog
import com.skinlog.app.domain.IngredientIndex
import com.skinlog.app.domain.Period
import com.skinlog.app.domain.ReactionAnalyzer
import com.skinlog.app.domain.ReactionReport
import com.skinlog.app.domain.Recommendation
import com.skinlog.app.domain.RecommendationInput
import com.skinlog.app.domain.Recommender
import com.skinlog.app.domain.Usage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

fun today(): Long = LocalDate.now().toEpochDay()

/** Shared plumbing: error reporting and profile-scoped flows. */
abstract class BaseViewModel(protected val app: SkinLogApp) : ViewModel() {
    protected val repo = app.repository

    protected fun <T> Flow<T>.state(initial: T): StateFlow<T> =
        stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initial)

    @OptIn(ExperimentalCoroutinesApi::class)
    protected fun <T> forProfile(block: (Long) -> Flow<T>): Flow<T> =
        app.settings.settings.map { it.activeProfileId }.distinctUntilChanged().flatMapLatest(block)

    protected val profileId: Long get() = app.settings.settings.value.activeProfileId

    protected fun attempt(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                app.messages.tryEmit(e.message ?: "Something went wrong")
            }
        }
    }
}

class AppViewModel(app: SkinLogApp) : BaseViewModel(app) {
    val settings: StateFlow<Settings> = app.settings.settings
    /** Null while loading. */
    val profiles: StateFlow<List<ProfileEntity>?> =
        repo.profiles().map<List<ProfileEntity>, List<ProfileEntity>?> { it }.state(null)
    val ingredients = repo.ingredients().state(emptyList())

    init {
        attempt { repo.seedIngredients() }
        attempt {
            repo.profiles().collect { list ->
                if (list.isNotEmpty() && list.none { it.id == profileId }) select(list.first().id)
            }
        }
    }

    fun updateSettings(change: (Settings) -> Settings) = app.settings.update(change)
    fun select(id: Long) = updateSettings { it.copy(activeProfileId = id) }

    fun saveProfile(profile: ProfileEntity) = attempt {
        val id = repo.saveProfile(profile)
        if (profile.id == 0L) select(id)
    }

    fun deleteProfile(profile: ProfileEntity) = attempt { repo.deleteProfile(profile) }

    fun saveIngredient(item: IngredientEntity) = attempt {
        val clash = ingredients.value.any { it.id != item.id && it.name.equals(item.name, ignoreCase = true) }
        require(!clash) { "An ingredient named ${item.name} already exists" }
        repo.saveIngredient(item)
    }

    fun deleteIngredient(item: IngredientEntity) = attempt { repo.deleteIngredient(item) }

    fun export(uri: Uri) = attempt {
        val json = repo.exportJson()
        withContext(Dispatchers.IO) {
            val stream = app.contentResolver.openOutputStream(uri, "wt") ?: error("Cannot write that file")
            stream.use { it.write(json.toByteArray()) }
        }
        app.messages.tryEmit("Data exported")
    }

    fun eraseEverything() = attempt {
        repo.eraseAll()
        app.supabase.signOut()
        app.settings.reset()
        app.messages.tryEmit("All local data erased")
    }
}

class ProductViewModel(app: SkinLogApp) : BaseViewModel(app) {
    val products = repo.products().state(emptyList())

    /** Prefill for a new product chosen from search results. */
    var draft: ProductEntity? = null

    private val local = LocalProductSearch { repo.allProducts() }
    private val _search = MutableStateFlow(SearchState())
    val search = _search.asStateFlow()

    fun save(product: ProductEntity) = attempt { repo.saveProduct(product) }
    fun delete(product: ProductEntity) = attempt { repo.deleteProduct(product) }

    fun search(query: String) {
        if (query.trim().length < 2) {
            app.messages.tryEmit("Enter at least 2 characters")
            return
        }
        viewModelScope.launch {
            _search.value = SearchState(loading = true)
            val mine = runCatching { local.search(query) }.getOrDefault(emptyList())
            var online = emptyList<SearchResult>()
            var error: String? = null
            if (app.settings.settings.value.onlineSearch) {
                try {
                    online = app.onlineSearch.search(query)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    error = "Online search failed: ${e.message}"
                }
            }
            _search.value = SearchState(searched = true, local = mine, online = online, error = error)
        }
    }
}

data class SearchState(
    val loading: Boolean = false,
    val searched: Boolean = false,
    val local: List<SearchResult> = emptyList(),
    val online: List<SearchResult> = emptyList(),
    val error: String? = null
)

class RoutineViewModel(app: SkinLogApp) : BaseViewModel(app) {
    val steps: StateFlow<List<RoutineStepEntity>> = forProfile { repo.routine(it) }.state(emptyList())
    val usage: StateFlow<List<UsageEntity>> = forProfile { repo.usage(it) }.state(emptyList())

    fun add(productId: Long, period: Period) = attempt { repo.addStep(profileId, productId, period) }
    fun remove(step: RoutineStepEntity) = attempt { repo.removeStep(step) }

    fun move(step: RoutineStepEntity, offset: Int) = attempt {
        val list = steps.value.filter { it.period == step.period }.toMutableList()
        val from = list.indexOfFirst { it.id == step.id }
        val to = from + offset
        if (from >= 0 && to in list.indices) {
            list.add(to, list.removeAt(from))
            repo.reorder(list)
        }
    }

    fun setUsed(productId: Long, date: Long, period: Period, used: Boolean) =
        attempt { repo.setUsed(profileId, productId, date, period, used) }
}

class JournalViewModel(app: SkinLogApp) : BaseViewModel(app) {
    val entries: StateFlow<List<JournalEntity>> = forProfile { repo.journal(it) }.state(emptyList())
    val photos: StateFlow<List<PhotoEntity>> = forProfile { repo.photos(it) }.state(emptyList())
    val photoStore get() = repo.photoStore

    fun save(entry: JournalEntity) = attempt {
        repo.saveJournal(entry.copy(profileId = profileId))
        app.messages.tryEmit("Journal saved")
    }

    fun delete(entry: JournalEntity) = attempt { repo.deleteJournal(entry) }

    fun importPhoto(uri: Uri, area: String) {
        val owner = profileId
        attempt {
            val name = repo.photoStore.import(uri)
            repo.addPhoto(PhotoEntity(profileId = owner, date = today(), fileName = name, area = area))
        }
    }

    fun importCapture(area: String) {
        val owner = profileId
        attempt {
            val name = repo.photoStore.importCapture()
            repo.addPhoto(PhotoEntity(profileId = owner, date = today(), fileName = name, area = area))
        }
    }

    fun deletePhoto(photo: PhotoEntity) = attempt { repo.deletePhoto(photo) }
}

data class Insights(
    val logs: List<DayLog> = emptyList(),
    val usage: List<Usage> = emptyList(),
    val reactions: ReactionReport = ReactionReport(0, false, emptyList(), emptyList()),
    val recommendations: List<Recommendation> = emptyList(),
    val index: IngredientIndex = IngredientIndex(IngredientCatalog.entries)
)

class InsightsViewModel(app: SkinLogApp) : BaseViewModel(app) {
    private data class Records(
        val profile: ProfileEntity?,
        val logs: List<DayLog>,
        val usage: List<Usage>,
        val steps: List<RoutineStepEntity>
    )

    private val records = forProfile { id ->
        combine(repo.profiles(), repo.journal(id), repo.usage(id), repo.routine(id)) { profiles, journal, usage, steps ->
            Records(
                profiles.firstOrNull { it.id == id },
                journal.map { it.toLog() },
                usage.map { it.toUsage() },
                steps
            )
        }
    }

    val insights: StateFlow<Insights> = combine(records, repo.products(), repo.ingredients()) { r, products, ingredients ->
        val index = IngredientIndex(
            if (ingredients.isEmpty()) IngredientCatalog.entries else ingredients.map { it.toDomain() }
        )
        val byId = products.associateBy { it.id }
        fun routine(period: Period) = r.steps.filter { it.period == period }.mapNotNull { byId[it.productId]?.toInfo() }
        val profile = r.profile
        val recommendations = if (profile == null) emptyList() else Recommender.recommend(
            RecommendationInput(
                today = today(),
                skinType = profile.skinType,
                concerns = Concern.values().filter { it.name in profile.concerns.split(',') }.toSet(),
                sensitivities = profile.sensitivities.split(',').map { it.trim() }.filter { it.isNotEmpty() },
                morning = routine(Period.MORNING),
                evening = routine(Period.EVENING),
                logs = r.logs
            ),
            index
        )
        Insights(
            logs = r.logs,
            usage = r.usage,
            reactions = ReactionAnalyzer.analyse(r.logs, r.usage, products.map { it.toInfo() }, index),
            recommendations = recommendations,
            index = index
        )
    }.flowOn(Dispatchers.Default).state(Insights())
}

data class CommunityState(
    val signedInEmail: String? = null,
    val userId: String = "",
    val posts: List<CommunityPost> = emptyList(),
    val busy: Boolean = false
)

class CommunityViewModel(app: SkinLogApp) : BaseViewModel(app) {
    private val client get() = app.supabase
    val configured: Boolean get() = app.supabase.configured
    private val _state = MutableStateFlow(CommunityState())
    val state = _state.asStateFlow()

    private fun run(block: suspend () -> Unit) = attempt {
        _state.update { it.copy(busy = true) }
        try {
            block()
        } finally {
            _state.update {
                it.copy(busy = false, signedInEmail = client.session?.email, userId = client.session?.userId.orEmpty())
            }
        }
    }

    private suspend fun reload() {
        val posts = if (client.session == null) emptyList() else client.posts()
        _state.update { it.copy(posts = posts) }
    }

    fun refresh() = run { reload() }
    fun signIn(email: String, password: String) = run { client.signIn(email.trim(), password); reload() }

    fun signUp(email: String, password: String) = run {
        if (client.signUp(email.trim(), password)) reload()
        else app.messages.tryEmit("Check your email to confirm, then sign in")
    }

    fun signOut() = run { client.signOut(); reload() }
    fun post(author: String, body: String) = run { client.createPost(author.trim(), body.trim()); reload() }
    fun delete(id: String) = run { client.deletePost(id); reload() }
    fun report(id: String) = run { client.report(id); app.messages.tryEmit("Report sent") }
}
