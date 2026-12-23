package com.skinlog.app.data.remote

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class CommunityPost(val id: String, val userId: String, val author: String, val body: String, val createdAt: String)

data class Session(val accessToken: String, val refreshToken: String, val userId: String, val email: String)

/** Minimal Supabase Auth and PostgREST client. Only community data is ever sent. */
class SupabaseClient(context: Context, baseUrl: String, private val anonKey: String) {
    private val url = baseUrl.trim().trimEnd('/')
    private val prefs = context.getSharedPreferences("supabase", Context.MODE_PRIVATE)

    val configured: Boolean get() = url.startsWith("https://") && anonKey.isNotBlank()

    var session: Session? = load()
        private set

    private fun load(): Session? {
        val access = prefs.getString("access", null) ?: return null
        return Session(
            access,
            prefs.getString("refresh", "").orEmpty(),
            prefs.getString("user", "").orEmpty(),
            prefs.getString("email", "").orEmpty()
        )
    }

    private fun store(value: Session?) {
        session = value
        val editor = prefs.edit().clear()
        if (value != null) editor
            .putString("access", value.accessToken)
            .putString("refresh", value.refreshToken)
            .putString("user", value.userId)
            .putString("email", value.email)
        editor.apply()
    }

    private fun headers(token: String?) = buildMap {
        put("apikey", anonKey)
        if (token != null) put("Authorization", "Bearer $token")
    }

    private fun parseSession(body: String): Session? {
        val json = JSONObject(body)
        val access = json.optString("access_token")
        if (access.isEmpty()) return null
        val user = json.getJSONObject("user")
        return Session(access, json.optString("refresh_token"), user.getString("id"), user.optString("email"))
    }

    private suspend fun auth(path: String, payload: JSONObject): Session? =
        parseSession(Http.request("POST", "$url/auth/v1/$path", headers(null), payload.toString()))

    /** Returns false when the project requires email confirmation before sign-in. */
    suspend fun signUp(email: String, password: String): Boolean {
        val result = auth("signup", JSONObject().put("email", email).put("password", password))
        if (result != null) store(result)
        return result != null
    }

    suspend fun signIn(email: String, password: String) {
        store(auth("token?grant_type=password", JSONObject().put("email", email).put("password", password))
            ?: error("Sign-in failed"))
    }

    fun signOut() = store(null)

    private suspend fun authorised(method: String, path: String, body: String? = null): String {
        val current = session ?: error("Sign in first")
        return try {
            Http.request(method, "$url/rest/v1/$path", headers(current.accessToken), body)
        } catch (e: HttpException) {
            if (e.code != 401) throw e
            val renewed = auth("token?grant_type=refresh_token", JSONObject().put("refresh_token", current.refreshToken))
            store(renewed)
            if (renewed == null) error("Session expired. Sign in again.")
            Http.request(method, "$url/rest/v1/$path", headers(renewed.accessToken), body)
        }
    }

    suspend fun posts(): List<CommunityPost> {
        val array = JSONArray(authorised("GET", "community_posts?select=id,user_id,author_name,body,created_at&order=created_at.desc&limit=50"))
        return (0 until array.length()).map { i ->
            val o = array.getJSONObject(i)
            CommunityPost(o.getString("id"), o.getString("user_id"), o.getString("author_name"), o.getString("body"), o.getString("created_at"))
        }
    }

    suspend fun createPost(author: String, body: String) {
        authorised("POST", "community_posts", JSONObject().put("author_name", author).put("body", body).toString())
    }

    suspend fun deletePost(id: String) { authorised("DELETE", "community_posts?id=eq.$id") }

    suspend fun report(id: String) {
        authorised("POST", "post_reports", JSONObject().put("post_id", id).toString())
    }
}
