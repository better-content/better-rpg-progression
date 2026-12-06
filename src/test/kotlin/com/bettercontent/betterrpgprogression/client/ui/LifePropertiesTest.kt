package com.bettercontent.betterrpgprogression.client.ui

import com.bettercontent.betterrpgprogression.client.cache.ClientCurveDef
import com.bettercontent.betterrpgprogression.client.cache.ClientEffectDef
import com.bettercontent.betterrpgprogression.client.cache.ClientStatDef
import com.google.gson.JsonParser
import kotlin.test.*

class LifePropertiesTest {
    private fun json(path: String) = requireNotNull(javaClass.getResourceAsStream(path)).bufferedReader().use {
        JsonParser.parseReader(it).asJsonObject
    }
    private val curve = ClientCurveDef("linear", 0.0, 1.0, 0.1, 0.0, 10.0)

    @Test fun `three named outcomes cover each shipped effect exactly once regardless of installed providers`() {
        val language = json("/assets/better_rpg_progression/lang/en_us.json")
        for (id in listOf("power", "motion", "endurance", "renewal", "control")) {
            val effects = json("/data/better_rpg_progression/stats/$id.json")["effects"].asJsonArray.map {
                ClientEffectDef(it.asJsonObject["attribute"].asString, 0, curve, available = false)
            }
            val def = ClientStatDef("better_rpg_progression:$id", "", -1, effects)
            val groups = assertNotNull(LifeProperties.forStat(def))
            assertEquals(3, groups.size)
            assertEquals(effects.map { it.attributeId }.sorted(), groups.flatMap { it.ids }.sorted())
            assertTrue(groups.all { language.has(it.key) })
            assertEquals(groups, LifeProperties.forStat(def.copy(effects = emptyList())))
            assertNull(LifeProperties.forStat(def.copy(effects = effects + ClientEffectDef("pack:custom", 0, curve))))
        }
    }

    @Test fun `compact overview leaves room for three readings controls and footer actions`() {
        val cards = List(5) { StatsScreenLayoutPolicy.MIN_CARD_HEIGHT }
        for ((w, h) in listOf(320 to 180, 427 to 240, 640 to 360, 960 to 540)) {
            val layout = StatsScreenLayoutPolicy.calculate(w, h, cards, overview = true)
            assertEquals(5, layout.columns)
            assertEquals(1, cards.indices.map(layout::cardY).distinct().size)
            assertEquals(1, cards.indices.map(layout::controlsY).distinct().size)
            assertTrue(layout.footerTop + StatsScreenLayoutPolicy.FOOTER_HEIGHT <= layout.height)
            for (i in cards.indices) {
                if (i > 0) assertTrue(layout.cardX(i - 1) + layout.cardWidth < layout.cardX(i))
                assertTrue(layout.cardX(i) + layout.cardWidth <= layout.width)
                assertTrue(layout.cardY(i) + 34 + 17 + 2 * 25 + 11 + 9 < layout.controlsY(i) - 6)
                assertTrue(layout.controlsY(i) + 18 < layout.footerTop)
            }
            assertTrue(312 < layout.width - 204)
        }
    }
}
