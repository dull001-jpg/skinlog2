package com.skinlog.app.domain

import com.skinlog.app.domain.IngredientGroup.AHA
import com.skinlog.app.domain.IngredientGroup.BARRIER
import com.skinlog.app.domain.IngredientGroup.BENZOYL_PEROXIDE
import com.skinlog.app.domain.IngredientGroup.BHA
import com.skinlog.app.domain.IngredientGroup.DRYING_ALCOHOL
import com.skinlog.app.domain.IngredientGroup.FRAGRANCE
import com.skinlog.app.domain.IngredientGroup.HUMECTANT
import com.skinlog.app.domain.IngredientGroup.OTHER
import com.skinlog.app.domain.IngredientGroup.PHA
import com.skinlog.app.domain.IngredientGroup.RETINOID
import com.skinlog.app.domain.IngredientGroup.UV_FILTER
import com.skinlog.app.domain.IngredientGroup.VITAMIN_C

/** Built-in reference list. General cosmetic information only, not medical advice. */
object IngredientCatalog {
    val entries: List<Ingredient> = listOf(
        Ingredient("Retinol", RETINOID, "Vitamin A derivative used for texture, fine lines and breakouts.", "Can irritate. Usually used at night with daily sunscreen. Avoid in pregnancy unless a clinician advises otherwise."),
        Ingredient("Retinal", RETINOID, "Vitamin A aldehyde, one step from retinoic acid.", "Same cautions as retinol.", listOf("Retinaldehyde")),
        Ingredient("Adapalene", RETINOID, "Synthetic retinoid used for acne.", "A medicine in some countries. Follow the label. Avoid in pregnancy unless advised."),
        Ingredient("Tretinoin", RETINOID, "Prescription retinoid.", "Use only as prescribed. Avoid in pregnancy unless advised.", listOf("Retinoic Acid")),
        Ingredient("Retinyl Palmitate", RETINOID, "Mild retinoid ester.", "Avoid stacking with stronger retinoids."),
        Ingredient("Glycolic Acid", AHA, "Water-soluble exfoliating acid.", "Increases sun sensitivity."),
        Ingredient("Lactic Acid", AHA, "Gentler exfoliating acid with some hydrating effect.", "Increases sun sensitivity."),
        Ingredient("Mandelic Acid", AHA, "Larger-molecule exfoliating acid.", "Increases sun sensitivity."),
        Ingredient("Salicylic Acid", BHA, "Oil-soluble acid that works inside pores.", "Can dry or sting. Ask a clinician about use in pregnancy.", listOf("BHA")),
        Ingredient("Gluconolactone", PHA, "Mild polyhydroxy exfoliant."),
        Ingredient("Lactobionic Acid", PHA, "Mild polyhydroxy acid."),
        Ingredient("Benzoyl Peroxide", BENZOYL_PEROXIDE, "Antibacterial acne ingredient.", "Can dry skin and bleach fabric."),
        Ingredient("Ascorbic Acid", VITAMIN_C, "Pure vitamin C, an antioxidant.", "Low-pH formulas may sting.", listOf("L-Ascorbic Acid", "Vitamin C")),
        Ingredient("Sodium Ascorbyl Phosphate", VITAMIN_C, "Stable vitamin C derivative."),
        Ingredient("Ascorbyl Glucoside", VITAMIN_C, "Stable vitamin C derivative."),
        Ingredient("Niacinamide", BARRIER, "Vitamin B3. Supports the barrier and helps with oiliness and uneven tone.", "", listOf("Nicotinamide")),
        Ingredient("Ceramide NP", BARRIER, "Lipid that helps hold the skin barrier together.", "", listOf("Ceramide", "Ceramides", "Ceramide AP", "Ceramide EOP")),
        Ingredient("Panthenol", BARRIER, "Soothing provitamin B5.", "", listOf("Provitamin B5")),
        Ingredient("Cholesterol", BARRIER, "Barrier lipid."),
        Ingredient("Centella Asiatica Extract", BARRIER, "Plant extract often used to calm skin.", "", listOf("Centella Asiatica", "Cica", "Madecassoside")),
        Ingredient("Hyaluronic Acid", HUMECTANT, "Draws water into the outer skin.", "", listOf("Sodium Hyaluronate")),
        Ingredient("Glycerin", HUMECTANT, "Reliable, well-tolerated humectant.", "", listOf("Glycerol", "Glycerine")),
        Ingredient("Urea", HUMECTANT, "Humectant; gently exfoliates at higher strengths.", "Higher strengths can sting."),
        Ingredient("Zinc Oxide", UV_FILTER, "Mineral UV filter."),
        Ingredient("Titanium Dioxide", UV_FILTER, "Mineral UV filter."),
        Ingredient("Avobenzone", UV_FILTER, "UVA filter.", "", listOf("Butyl Methoxydibenzoylmethane")),
        Ingredient("Octinoxate", UV_FILTER, "UVB filter.", "", listOf("Ethylhexyl Methoxycinnamate")),
        Ingredient("Octocrylene", UV_FILTER, "UVB filter."),
        Ingredient("Fragrance", FRAGRANCE, "Scent mixture.", "A common cause of sensitivity.", listOf("Parfum")),
        Ingredient("Limonene", FRAGRANCE, "Fragrance component.", "Possible allergen."),
        Ingredient("Linalool", FRAGRANCE, "Fragrance component.", "Possible allergen."),
        Ingredient("Alcohol Denat.", DRYING_ALCOHOL, "Solvent that gives a light feel.", "Can dry or irritate some skin.", listOf("Denatured Alcohol", "SD Alcohol 40")),
        Ingredient("Azelaic Acid", OTHER, "Used for breakouts, redness and dark spots.", "May tingle at first."),
        Ingredient("Tranexamic Acid", OTHER, "Used in products for uneven tone."),
        Ingredient("Squalane", OTHER, "Light emollient."),
        Ingredient("Petrolatum", OTHER, "Occlusive that reduces water loss.", "", listOf("Petroleum Jelly"))
    )
}
