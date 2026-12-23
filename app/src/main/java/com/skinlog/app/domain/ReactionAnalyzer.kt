package com.skinlog.app.domain

enum class Symptom(val label: String, val lagDays: Int) {
    IRRITATION("Irritation", 2),
    ACNE("Breakouts", 7);

    fun of(log: DayLog): Int = if (this == IRRITATION) log.irritation else log.acne
}

enum class Confidence(val label: String) { LOW("Weak signal"), MODERATE("Moderate signal") }

data class Suspect(
    val productId: Long,
    val productName: String,
    val symptom: Symptom,
    val exposedAverage: Double,
    val unexposedAverage: Double,
    val exposedDays: Int,
    val unexposedDays: Int,
    val confidence: Confidence
) {
    val difference: Double get() = exposedAverage - unexposedAverage
}

data class ReactionReport(
    val journalDays: Int,
    val enoughData: Boolean,
    val suspects: List<Suspect>,
    val sharedIngredients: List<String>
)

/**
 * Compares symptom scores on days that follow use of a product with days that do not.
 * This finds associations only; it cannot show that a product caused anything.
 */
object ReactionAnalyzer {
    const val MIN_JOURNAL_DAYS = 10
    const val MIN_GROUP_DAYS = 3
    const val MIN_DIFFERENCE = 0.75

    fun analyse(
        logs: List<DayLog>,
        usage: List<Usage>,
        products: List<ProductInfo>,
        index: IngredientIndex
    ): ReactionReport {
        val days = logs.distinctBy { it.date }
        if (days.size < MIN_JOURNAL_DAYS) return ReactionReport(days.size, false, emptyList(), emptyList())

        val datesByProduct = usage.groupBy { it.productId }.mapValues { e -> e.value.map { it.date }.toSet() }
        val suspects = mutableListOf<Suspect>()
        for (product in products) {
            val used = datesByProduct[product.id] ?: continue
            for (symptom in Symptom.values()) {
                val (exposed, unexposed) = days.partition { log ->
                    (0..symptom.lagDays).any { (log.date - it) in used }
                }
                if (exposed.size < MIN_GROUP_DAYS || unexposed.size < MIN_GROUP_DAYS) continue
                val a = exposed.map { symptom.of(it) }.average()
                val b = unexposed.map { symptom.of(it) }.average()
                if (a - b < MIN_DIFFERENCE) continue
                val confidence = if (exposed.size >= 7 && unexposed.size >= 7 && a - b >= 1.25)
                    Confidence.MODERATE else Confidence.LOW
                suspects += Suspect(product.id, product.name, symptom, a, b, exposed.size, unexposed.size, confidence)
            }
        }
        suspects.sortByDescending { it.difference }

        val suspectIds = suspects.map { it.productId }.toSet()
        val shared = products.filter { it.id in suspectIds }
            .flatMap { index.recognised(it.ingredientsText).map { i -> i.name } }
            .groupingBy { it }.eachCount()
            .filterValues { it > 1 }.keys.sorted()
        return ReactionReport(days.size, true, suspects, shared)
    }
}
