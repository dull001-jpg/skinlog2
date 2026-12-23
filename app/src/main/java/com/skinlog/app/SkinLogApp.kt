package com.skinlog.app

import android.app.Application
import com.skinlog.app.data.SkinRepository
import com.skinlog.app.data.local.SkinDatabase
import com.skinlog.app.data.photo.PhotoStore
import com.skinlog.app.data.prefs.SettingsStore
import com.skinlog.app.data.remote.OpenBeautyFactsSearch
import com.skinlog.app.data.remote.SupabaseClient
import kotlinx.coroutines.flow.MutableSharedFlow

/** Manual dependency container. */
class SkinLogApp : Application() {
    /** One-off user-facing messages, shown as snackbars. */
    val messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val repository by lazy { SkinRepository(SkinDatabase.create(this), PhotoStore(this)) }
    val settings by lazy { SettingsStore(this) }
    val supabase by lazy { SupabaseClient(this, BuildConfig.SUPABASE_URL, BuildConfig.SUPABASE_ANON_KEY) }
    val onlineSearch by lazy { OpenBeautyFactsSearch() }
}
