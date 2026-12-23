package com.skinlog.app.domain

enum class SkinType(val label: String) {
    NORMAL("Normal"), DRY("Dry"), OILY("Oily"), COMBINATION("Combination"), SENSITIVE("Sensitive")
}

enum class Concern(val label: String) {
    ACNE("Acne"), REDNESS("Redness"), DRYNESS("Dryness"), PIGMENTATION("Dark spots"),
    TEXTURE("Texture"), AGEING("Fine lines"), OILINESS("Oiliness")
}

enum class ProductCategory(val label: String) {
    CLEANSER("Cleanser"), TONER("Toner"), SERUM("Serum"), TREATMENT("Treatment"),
    MOISTURISER("Moisturiser"), SUNSCREEN("Sunscreen"), MASK("Mask"), OTHER("Other")
}

enum class Period(val label: String) { MORNING("Morning"), EVENING("Evening") }

enum class IngredientGroup(val label: String) {
    RETINOID("Retinoid"), AHA("Alpha hydroxy acid"), BHA("Beta hydroxy acid"), PHA("Polyhydroxy acid"),
    BENZOYL_PEROXIDE("Benzoyl peroxide"), VITAMIN_C("Vitamin C"), HUMECTANT("Humectant"),
    BARRIER("Barrier support"), UV_FILTER("UV filter"), FRAGRANCE("Fragrance"),
    DRYING_ALCOHOL("Drying alcohol"), OTHER("Other");

    val isExfoliant: Boolean get() = this == AHA || this == BHA || this == PHA
}

data class Ingredient(
    val name: String,
    val group: IngredientGroup,
    val description: String,
    val caution: String = "",
    val aliases: List<String> = emptyList()
)

/** A product as seen by the analysis code. */
data class ProductInfo(
    val id: Long,
    val name: String,
    val category: ProductCategory,
    val ingredientsText: String
)

/** One journal day. Severity values are 0 (none) to 5 (severe). Dates are epoch days. */
data class DayLog(
    val date: Long,
    val acne: Int,
    val irritation: Int,
    val dryness: Int = 0,
    val oiliness: Int = 0
)

data class Usage(val productId: Long, val date: Long, val period: Period)
