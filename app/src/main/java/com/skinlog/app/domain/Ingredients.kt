package com.skinlog.app.domain

object IngredientParser {
    private val separators = Regex("[,;\\n•·]+(?!\\d)")
    private val trailingPercent = Regex("\\s*\\d+([.,]\\d+)?\\s*%")
    private val brackets = Regex("\\([^)]*\\)")

    fun normalise(raw: String): String = raw
        .replace(brackets, " ")
        .replace(trailingPercent, " ")
        .replace('*', ' ')
        .trim()
        .trimEnd('.')
        .lowercase()
        .replace(Regex("\\s+"), " ")

    /** Splits a label-style ingredient list into normalised, distinct tokens. */
    fun parse(text: String): List<String> =
        text.split(separators).map(::normalise).filter { it.isNotEmpty() }.distinct()
}

/** Looks up ingredient tokens by name or alias. Matching is exact after normalisation. */
class IngredientIndex(ingredients: List<Ingredient>) {
    private val byKey: Map<String, Ingredient> = buildMap {
        ingredients.forEach { item ->
            (item.aliases + item.name).forEach { put(IngredientParser.normalise(it), item) }
        }
    }

    fun find(token: String): Ingredient? = byKey[IngredientParser.normalise(token)]

    /** Canonical name if known, otherwise the normalised token. */
    fun canonical(token: String): String = find(token)?.name ?: IngredientParser.normalise(token)

    fun recognised(text: String): List<Ingredient> =
        IngredientParser.parse(text).mapNotNull(::find).distinctBy { it.name }

    fun groups(text: String): Set<IngredientGroup> = recognised(text).map { it.group }.toSet()
}
