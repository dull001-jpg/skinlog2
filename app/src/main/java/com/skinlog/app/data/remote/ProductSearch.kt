package com.skinlog.app.data.remote

import com.skinlog.app.data.local.ProductEntity
import org.json.JSONObject
import java.net.URLEncoder

data class SearchResult(
    val name: String,
    val brand: String,
    val ingredientsText: String,
    val barcode: String,
    val source: String
)

/** Add another provider by implementing this interface. */
interface ProductSearchProvider {
    val sourceName: String
    suspend fun search(query: String): List<SearchResult>
}

class LocalProductSearch(private val products: suspend () -> List<ProductEntity>) : ProductSearchProvider {
    override val sourceName = "Your products"

    override suspend fun search(query: String): List<SearchResult> {
        val q = query.trim()
        return products()
            .filter { p -> listOf(p.name, p.brand, p.ingredientsText, p.barcode).any { it.contains(q, ignoreCase = true) } }
            .map { SearchResult(it.name, it.brand, it.ingredientsText, it.barcode, sourceName) }
    }
}

/** Open Beauty Facts: community-maintained open data (ODbL). Entries may be incomplete or wrong. */
class OpenBeautyFactsSearch : ProductSearchProvider {
    override val sourceName = "Open Beauty Facts"

    override suspend fun search(query: String): List<SearchResult> {
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        val url = "https://world.openbeautyfacts.org/cgi/search.pl?search_terms=$encoded" +
            "&search_simple=1&action=process&json=1&page_size=20"
        val body = Http.request("GET", url, mapOf("User-Agent" to "SkinLog-Android/1.0"))
        val items = JSONObject(body).optJSONArray("products") ?: return emptyList()
        return (0 until items.length()).mapNotNull { i ->
            val item = items.optJSONObject(i) ?: return@mapNotNull null
            val name = item.optString("product_name").trim()
            if (name.isEmpty()) null else SearchResult(
                name = name.take(80),
                brand = item.optString("brands").trim().take(80),
                ingredientsText = item.optString("ingredients_text").trim().take(4000),
                barcode = item.optString("code").trim().take(32),
                source = sourceName
            )
        }
    }
}
