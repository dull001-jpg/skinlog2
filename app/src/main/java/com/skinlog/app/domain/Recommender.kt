package com.skinlog.app.domain

data class Recommendation(val title: String, val reason: String, val priority: Severity)

data class RecommendationInput(
    val today: Long,
    val skinType: SkinType,
    val concerns: Set<Concern>,
    val sensitivities: List<String>,
    val morning: List<ProductInfo>,
    val evening: List<ProductInfo>,
    val logs: List<DayLog>
)

/** Transparent rules. Each result states the data that triggered it. */
object Recommender {
    fun recommend(input: RecommendationInput, index: IngredientIndex): List<Recommendation> {
        val out = mutableListOf<Recommendation>()
        fun add(priority: Severity, title: String, reason: String) {
            out += Recommendation(title, reason, priority)
        }
        val all = input.morning + input.evening
        val recent = input.logs.filter { it.date in (input.today - 6)..input.today }

        if (all.isEmpty()) {
            add(Severity.INFO, "Build your first routine", "No products are in your morning or evening routine yet.")
        } else {
            if (input.morning.none { it.category == ProductCategory.SUNSCREEN })
                add(Severity.WARNING, "Add a morning sunscreen", "Your morning routine has no product in the Sunscreen category.")
            if (all.none { it.category == ProductCategory.MOISTURISER })
                add(Severity.CAUTION, "Consider a moisturiser", "Neither routine includes a moisturiser.")
            if (input.morning.any { IngredientGroup.RETINOID in index.groups(it.ingredientsText) })
                add(Severity.CAUTION, "Move retinoids to the evening", "A retinoid is listed in your morning routine.")
            if (input.skinType == SkinType.DRY && all.none { IngredientGroup.HUMECTANT in index.groups(it.ingredientsText) })
                add(Severity.INFO, "Look for a humectant", "Your profile says dry skin and no listed product contains a recognised humectant.")
            if (input.skinType == SkinType.SENSITIVE && all.any { IngredientGroup.FRAGRANCE in index.groups(it.ingredientsText) })
                add(Severity.CAUTION, "Try fragrance-free options", "Your profile says sensitive skin and a routine product contains fragrance.")
        }

        listOf("Morning" to input.morning, "Evening" to input.evening).forEach { (label, list) ->
            OverlapDetector.analyse(list, index, input.sensitivities)
                .filter { it.severity == Severity.WARNING }
                .forEach { add(Severity.WARNING, "$label: ${it.title}", "${it.detail} (${it.products.joinToString()})") }
        }

        if (recent.size >= 3 && recent.map { it.irritation }.average() >= 2.5)
            add(Severity.WARNING, "Simplify for a few days", "Average irritation over your recent entries is 2.5 or higher. Consider pausing actives; see a clinician if it persists.")
        if (recent.size >= 3 && recent.map { it.acne }.average() >= 3.5)
            add(Severity.CAUTION, "Consider seeing a dermatologist", "Average breakout score over your recent entries is 3.5 or higher.")
        if (recent.size < 3)
            add(Severity.INFO, "Log a few more days", "Fewer than 3 journal entries in the last 7 days.")
        if (Concern.PIGMENTATION in input.concerns && input.morning.none { it.category == ProductCategory.SUNSCREEN })
            add(Severity.CAUTION, "Sun protection matters for dark spots", "You selected dark spots as a concern and have no morning sunscreen.")

        return out.distinctBy { it.title }.sortedByDescending { it.priority }
    }
}
