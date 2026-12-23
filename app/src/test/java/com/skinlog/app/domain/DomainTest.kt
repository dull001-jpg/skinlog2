package com.skinlog.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainTest {
    private val index = IngredientIndex(IngredientCatalog.entries)

    private fun product(id: Long, ingredients: String, category: ProductCategory = ProductCategory.SERUM) =
        ProductInfo(id, "P$id", category, ingredients)

    @Test fun parserNormalisesLabelText() {
        assertEquals(
            listOf("aqua", "niacinamide", "1,2-hexanediol", "glycerin"),
            IngredientParser.parse("Aqua (Water), Niacinamide 5%, 1,2-Hexanediol; GLYCERIN*, niacinamide.")
        )
    }

    @Test fun aliasesResolve() {
        assertEquals("Hyaluronic Acid", index.canonical("sodium hyaluronate"))
        assertEquals("Fragrance", index.canonical("Parfum"))
    }

    @Test fun catalogueNamesAndAliasesAreUnique() {
        val keys = IngredientCatalog.entries.flatMap { it.aliases + it.name }.map(IngredientParser::normalise)
        val duplicates = keys.groupingBy { it }.eachCount().filterValues { it > 1 }.keys
        assertEquals(emptySet<String>(), duplicates)
    }

    @Test fun detectsRetinoidWithAcid() {
        val findings = OverlapDetector.analyse(listOf(product(1, "Retinol"), product(2, "Glycolic Acid")), index)
        assertTrue(findings.any { it.title == "Retinoid with exfoliating acid" && it.severity == Severity.WARNING })
    }

    @Test fun detectsRepeatedActiveAndSensitivity() {
        val findings = OverlapDetector.analyse(
            listOf(product(1, "Salicylic Acid, Parfum"), product(2, "salicylic acid")), index, listOf("Fragrance")
        )
        assertTrue(findings.any { it.title == "Salicylic Acid appears 2 times" })
        assertTrue(findings.any { it.title.startsWith("Contains your listed sensitivity") })
    }

    @Test fun sharedHumectantIsNotFlagged() {
        assertTrue(OverlapDetector.analyse(listOf(product(1, "Glycerin"), product(2, "Glycerin")), index).isEmpty())
    }

    @Test fun reactionNeedsEnoughData() {
        val report = ReactionAnalyzer.analyse(listOf(DayLog(1, 0, 0)), emptyList(), emptyList(), index)
        assertFalse(report.enoughData)
    }

    @Test fun reactionFindsAssociatedProduct() {
        val logs = (1L..20L).map { DayLog(it, acne = 0, irritation = if (it >= 11) 4 else 0) }
        val usage = (11L..20L).map { Usage(1, it, Period.EVENING) }
        val report = ReactionAnalyzer.analyse(logs, usage, listOf(product(1, "Retinol")), index)
        val suspect = report.suspects.single()
        assertEquals(Symptom.IRRITATION, suspect.symptom)
        assertEquals(10, suspect.exposedDays)
        assertEquals(Confidence.MODERATE, suspect.confidence)
    }

    @Test fun reactionIgnoresStableSkin() {
        val logs = (1L..20L).map { DayLog(it, 1, 1) }
        val usage = (11L..20L).map { Usage(1, it, Period.EVENING) }
        assertTrue(ReactionAnalyzer.analyse(logs, usage, listOf(product(1, "Retinol")), index).suspects.isEmpty())
    }

    @Test fun recommendsSunscreenAndMovingRetinoid() {
        val input = RecommendationInput(
            today = 100, skinType = SkinType.NORMAL, concerns = emptySet(), sensitivities = emptyList(),
            morning = listOf(product(1, "Retinol")), evening = emptyList(), logs = emptyList()
        )
        val titles = Recommender.recommend(input, index).map { it.title }
        assertTrue("Add a morning sunscreen" in titles)
        assertTrue("Move retinoids to the evening" in titles)
    }

    @Test fun streakAllowsTodayToBePending() {
        assertEquals(3, Analytics.streak(setOf(7, 8, 9), today = 10))
        assertEquals(1, Analytics.streak(setOf(10, 8), today = 10))
        assertEquals(0, Analytics.streak(setOf(5), today = 10))
    }

    @Test fun seriesKeepsGaps() {
        val values = Analytics.series(listOf(DayLog(8, 2, 0), DayLog(10, 4, 0)), 10, 3) { it.acne }
        assertEquals(listOf(2f, null, 4f), values)
        assertEquals(3f, Analytics.average(values)!!, 0.001f)
    }

    @Test fun validation() {
        assertNotNull(Validation.name("  "))
        assertNull(Validation.email("a@b.co"))
        assertNotNull(Validation.email("a@b"))
        assertNotNull(Validation.password("short"))
        assertNotNull(Validation.postBody("x".repeat(1001)))
    }
}
