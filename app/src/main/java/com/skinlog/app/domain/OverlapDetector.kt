package com.skinlog.app.domain

enum class Severity { INFO, CAUTION, WARNING }

data class Finding(val severity: Severity, val title: String, val detail: String, val products: List<String>)

object OverlapDetector {
    /** Groups where doubling up is worth mentioning. */
    private val watched = setOf(
        IngredientGroup.RETINOID, IngredientGroup.AHA, IngredientGroup.BHA, IngredientGroup.PHA,
        IngredientGroup.BENZOYL_PEROXIDE, IngredientGroup.VITAMIN_C, IngredientGroup.FRAGRANCE,
        IngredientGroup.DRYING_ALCOHOL
    )

    fun analyse(
        products: List<ProductInfo>,
        index: IngredientIndex,
        sensitivities: List<String> = emptyList()
    ): List<Finding> {
        val findings = mutableListOf<Finding>()
        val unique = products.distinctBy { it.id }
        val parsed = unique.associateWith { p -> IngredientParser.parse(p.ingredientsText).map(index::canonical).toSet() }
        val groups = unique.associateWith { index.groups(it.ingredientsText) }

        fun namesWith(predicate: (Set<IngredientGroup>) -> Boolean) =
            unique.filter { predicate(groups.getValue(it)) }.map { it.name }

        // Same watched ingredient in two or more products.
        parsed.values.flatten().toSet().sorted().forEach { name ->
            val item = index.find(name) ?: return@forEach
            if (item.group !in watched) return@forEach
            val users = unique.filter { name in parsed.getValue(it) }.map { it.name }
            if (users.size > 1) findings += Finding(
                Severity.CAUTION, "${item.name} appears ${users.size} times",
                "Layering the same active raises the total amount on your skin.", users
            )
        }

        val retinoids = namesWith { IngredientGroup.RETINOID in it }
        val exfoliants = namesWith { g -> g.any { it.isExfoliant } }
        val peroxides = namesWith { IngredientGroup.BENZOYL_PEROXIDE in it }

        if (retinoids.isNotEmpty() && exfoliants.isNotEmpty()) findings += Finding(
            Severity.WARNING, "Retinoid with exfoliating acid",
            "Using both in one routine often irritates. Consider alternate evenings.",
            (retinoids + exfoliants).distinct()
        )
        if (retinoids.isNotEmpty() && peroxides.isNotEmpty()) findings += Finding(
            Severity.CAUTION, "Retinoid with benzoyl peroxide",
            "Can be irritating and may degrade some retinoids, unless the product is formulated for both.",
            (retinoids + peroxides).distinct()
        )
        if (exfoliants.size > 1) findings += Finding(
            Severity.CAUTION, "Several exfoliants together",
            "Multiple acid products in one routine can weaken the skin barrier.", exfoliants
        )

        sensitivities.map { it.trim() }.filter { it.isNotEmpty() }.distinct().forEach { raw ->
            val key = index.canonical(raw)
            val users = unique.filter { key in parsed.getValue(it) }.map { it.name }
            if (users.isNotEmpty()) findings += Finding(
                Severity.WARNING, "Contains your listed sensitivity: $raw",
                "You marked this ingredient as one your skin reacts to.", users
            )
        }
        return findings.sortedByDescending { it.severity }
    }
}
