package com.bettercontent.betterrpgprogression.client.ui

import com.bettercontent.betterrpgprogression.client.cache.ClientStatDef

/** Presentation groups only. Never sum bonuses to independent pools or decide availability here. */
internal object LifeProperties {
    private const val RPG = "better_rpg_progression:"
    data class Property(val key: String, val ids: List<String>)
    private fun property(name: String, vararg ids: String) = Property("property.better_rpg_progression.$name", ids.toList())
    private val roster = mapOf(
        "${RPG}power" to listOf(property("impact", "epicfight:impact"), property("mining", RPG + "mining_speed"), property("reach", "forge:block_reach")),
        "${RPG}motion" to listOf(property("fall", "tconstruct:generic.safe_fall_distance"), property("swim", "forge:swim_speed"), property("step", "forge:step_height_addition")),
        "${RPG}endurance" to listOf(property("capacity", "parcool:max_stamina", "epicfight:staminar"), property("drift", RPG + "heat_drift_reduction", RPG + "cold_drift_reduction"), property("limits", RPG + "freezing_boundary_offset", RPG + "burning_boundary_offset")),
        "${RPG}renewal" to listOf(property("recovery", "parcool:stamina_recovery", "epicfight:stamina_regen"), property("mana", "ars_nouveau:ars_nouveau.perk.mana_regen"), property("souls", "goety:soul_discount")),
        "${RPG}control" to listOf(property("spread", RPG + "arrow_spread_reduction", RPG + "dispersion_reduction"), property("recoil", RPG + "recoil_reduction"), property("cast", "goety:casting_speed"))
    )

    // A data pack can add or replace effects. Show its full table rather than hiding unknown rows.
    fun forStat(def: ClientStatDef) = roster[def.id]?.takeIf { props ->
        def.effects.all { effect -> props.any { effect.attributeId in it.ids } }
    }
}
