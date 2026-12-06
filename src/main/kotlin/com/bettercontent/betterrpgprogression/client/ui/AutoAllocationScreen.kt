package com.bettercontent.betterrpgprogression.client.ui

import com.bettercontent.betterrpgprogression.client.cache.ClientCache
import com.bettercontent.betterrpgprogression.common.network.Network
import com.bettercontent.betterrpgprogression.common.network.packets.C2SAutoAllocationPlan
import com.bettercontent.betterrpgprogression.common.points.AutoAllocationPlan
import com.bettercontent.gameplaynotices.BetterUiTheme
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.screens.Screen
import net.minecraft.network.chat.Component
import kotlin.math.roundToInt

/** One planned attribute for each earned Minecraft experience level. */
class AutoAllocationScreen(private val returnTo: Screen) : Screen(Component.translatable("screen.better_rpg_progression.auto_plan")) {
    private val plan = ClientCache.stats.autoAllocationPlan.toMutableList()
    private var enabled = ClientCache.stats.autoAllocationEnabled
    private var centeredLevel = (ClientCache.stats.lifePeak + 1).coerceIn(1, AutoAllocationPlan.MAX_ENTRIES)
    private var dragX: Double? = null
    private var dragRemainder = 0.0
    private val pageWidth get() = minOf(600, width - 16)
    private val pageHeight get() = minOf(330, height - 16)
    private val left get() = (width - pageWidth) / 2
    private val top get() = (height - pageHeight) / 2
    private val cardWidth = 48

    override fun init() {
        super.init()
        val x = left + 12
        val y = top + 27
        addRenderableWidget(planButton(x, y, 95, 19, enabledLabel()) { button ->
            enabled = !enabled
            button.message = enabledLabel()
        })
        addRenderableWidget(planButton(x + 101, y, 80, 19, Component.translatable("screen.better_rpg_progression.clear_plan")) {
            plan.clear()
        })
        addRenderableWidget(planButton(left + pageWidth - 92, y, 80, 19, Component.translatable("screen.better_rpg_progression.done")) {
            trimTail()
            val availableIds = ClientCache.defs.mapTo(mutableSetOf()) { it.id }
            if (plan.all { it.isEmpty() || it in availableIds }) {
                Network.sendToServer(C2SAutoAllocationPlan(enabled, plan.toList()))
                minecraft?.setScreen(returnTo)
            }
            // Keep the editor open for an obsolete slot; never submit a partial plan.
        })
        val definitions = ClientCache.defs
        val buttonWidth = minOf(450, pageWidth - 24)
        val stride = minOf(28, (timelineY - (top + 65)) / definitions.size.coerceAtLeast(1)).coerceAtLeast(1)
        val xButton = width / 2 - buttonWidth / 2
        definitions.forEachIndexed { index, def ->
            val name = Component.translatable(def.nameKey)
            val properties = LifeProperties.forStat(def)?.map { property ->
                val available = def.effects.any { it.available && it.attributeId in property.ids }
                Component.translatable(property.key).withStyle { it.withStrikethrough(!available) }
            }
            val label = properties?.let { Component.translatable("screen.better_rpg_progression.plan_choice", name,
                it[0], it[1], it[2]) } ?: name
            addRenderableWidget(planButton(xButton, top + 60 + index * stride, buttonWidth, minOf(stride, 24),
                label, properties?.let { listOf(name) + it }, def.id) {
                val slot = centeredLevel - 1
                while (plan.size <= slot) plan.add("")
                plan[slot] = def.id
            })
        }
    }

    private val timelineY get() = top + pageHeight - 53

    private fun trimTail() {
        while (plan.lastOrNull().isNullOrEmpty() && plan.isNotEmpty()) plan.removeAt(plan.lastIndex)
    }

    private fun enabledLabel() = Component.translatable(if (enabled) "screen.better_rpg_progression.auto_enabled" else "screen.better_rpg_progression.auto_paused")

    override fun render(graphics: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float) {
        val x = left; val y = top
        val border = BetterUiTheme.color(0xFFAA8E62.toInt(), 0xFF987750.toInt())
        val paper = BetterUiTheme.color(0xFFECDFBD.toInt(), 0xFF182B26.toInt())
        val ink = BetterUiTheme.color(0xFF30483E.toInt(), 0xFFF4E6C7.toInt())
        val muted = BetterUiTheme.color(0xFF776C55.toInt(), 0xFFC4B99E.toInt())
        graphics.fill(x, y, x + pageWidth, y + pageHeight, border)
        graphics.fill(x + 2, y + 2, x + pageWidth - 2, y + pageHeight - 2, paper)
        centered(graphics, "RECORD / LEVEL PLAN", width / 2, y + 8, ink)
        centered(graphics, "Level $centeredLevel: choose an attribute", width / 2, y + 48, ink)
        graphics.fill(x + 10, timelineY - 5, x + pageWidth - 10, timelineY - 4, border)
        val mid = width / 2
        val visible = (pageWidth - 24) / cardWidth
        val half = visible / 2
        var hoveredEntry: Component? = null
        for (offset in -half..half) {
            val level = centeredLevel + offset
            if (level !in 1..AutoAllocationPlan.MAX_ENTRIES) continue
            val cardX = mid + offset * cardWidth - (cardWidth - 3) / 2
            if (cardX < x + 10 || cardX + cardWidth - 3 > x + pageWidth - 10) continue
            val assigned = plan.getOrNull(level - 1).orEmpty()
            graphics.fill(cardX, timelineY, cardX + cardWidth - 3, timelineY + 34,
                if (level == centeredLevel) BetterUiTheme.color(0xFFBCCDAF.toInt(), 0xFF547B61.toInt())
                else BetterUiTheme.color(0xFFD7C8A7.toInt(), 0xFF2D4237.toInt()))
            centered(graphics, "Lv $level", cardX + 22, timelineY + 4, ink)
            val definition = ClientCache.defs.firstOrNull { it.id == assigned }
            val entryLabel = definition?.let { Component.translatable(it.nameKey) }
            val obsolete = assigned.isNotEmpty() && definition == null
            val name = if (obsolete) Component.translatable("screen.better_rpg_progression.obsolete_plan").string else entryLabel?.string
            if (mouseX in cardX until (cardX + cardWidth - 3) && mouseY in timelineY until (timelineY + 34)) {
                hoveredEntry = if (obsolete) Component.translatable("screen.better_rpg_progression.obsolete_plan_hint", assigned) else entryLabel
            }
            val entryColor = definition?.let { it.color or 0xFF000000.toInt() } ?: ink
            centered(graphics, font.plainSubstrByWidth(name ?: "—", 41), cardX + 22, timelineY + 22, entryColor)
        }
        centered(graphics, if (plan.any { it.isNotEmpty() && ClientCache.defs.none { def -> def.id == it } })
            Component.translatable("screen.better_rpg_progression.obsolete_plan_hint_short").string
            else "DRAG OR SCROLL LEVELS", width / 2, y + pageHeight - 14, muted)
        super.render(graphics, mouseX, mouseY, partialTick)
        hoveredEntry?.let { graphics.renderTooltip(font, it, mouseX, mouseY) }
    }

    // Draw the native focusable widget once: painting over a vanilla label can leave ghost text.
    private fun planButton(bx: Int, by: Int, bw: Int, bh: Int, label: Component,
                           cells: List<Component>? = null, statId: String? = null, action: (Button) -> Unit): Button =
        object : Button(bx, by, bw, bh, label, OnPress { action(it) }, { narration -> narration.get() }) {
            override fun renderWidget(g: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float) {
                val fg = 0xFFF9EFD7.toInt()
                val cy = y + (height - font.lineHeight) / 2
                g.fill(x, y, x + width, y + height, if (isHoveredOrFocused) 0xFF59755C.toInt() else 0xFF405D49.toInt())
                g.fill(x, y, x + width, y + 1, 0xFFAA8E62.toInt())
                if (statId != null && plan.getOrNull(centeredLevel - 1) == statId) g.drawString(font, ">", x + 2, cy, fg, false)
                if (cells == null) {
                    g.drawString(font, message, x + (width - font.width(message)) / 2, cy, fg, false)
                    return
                }
                val nameWidth = minOf(72, width / 5)
                val colWidth = (width - nameWidth - 12) / 3
                cells.forEachIndexed { i, cell ->
                    val left = x + 10 + if (i == 0) 0 else nameWidth + (i - 1) * colWidth
                    val space = (if (i == 0) nameWidth else colWidth) - 4
                    val lines = font.split(cell, space)
                    if (lines.size * font.lineHeight <= height - 2) {
                        lines.forEachIndexed { j, line -> g.drawString(font, line, left,
                            y + (height - lines.size * font.lineHeight) / 2 + j * font.lineHeight, fg, false) }
                    } else {
                        g.pose().pushPose()
                        g.pose().translate(left.toDouble(), cy.toDouble(), 0.0)
                        g.pose().scale(minOf(1f, space.toFloat() / font.width(cell).coerceAtLeast(1)), 1f, 1f)
                        g.drawString(font, cell, 0, 0, fg, false)
                        g.pose().popPose()
                    }
                }
            }
        }

    private fun centered(graphics: GuiGraphics, label: String, x: Int, y: Int, color: Int) {
        graphics.drawString(font, label, x - font.width(label) / 2, y, color, false)
    }

    override fun mouseClicked(mouseX: Double, mouseY: Double, button: Int): Boolean {
        if (button == 0 && mouseY in timelineY.toDouble()..(timelineY + 34).toDouble()) {
            dragX = mouseX
            dragRemainder = 0.0
            val offset = ((mouseX - width / 2) / cardWidth).roundToInt()
            centeredLevel = (centeredLevel + offset).coerceIn(1, AutoAllocationPlan.MAX_ENTRIES)
            return true
        }
        return super.mouseClicked(mouseX, mouseY, button)
    }

    override fun mouseDragged(mouseX: Double, mouseY: Double, button: Int, dragX: Double, dragY: Double): Boolean {
        val oldX = this.dragX ?: return super.mouseDragged(mouseX, mouseY, button, dragX, dragY)
        dragRemainder += oldX - mouseX
        val steps = (dragRemainder / cardWidth).toInt()
        if (steps != 0) {
            centeredLevel = (centeredLevel + steps).coerceIn(1, AutoAllocationPlan.MAX_ENTRIES)
            dragRemainder -= steps * cardWidth
        }
        this.dragX = mouseX
        return true
    }

    override fun mouseReleased(mouseX: Double, mouseY: Double, button: Int): Boolean {
        dragX = null
        return super.mouseReleased(mouseX, mouseY, button)
    }

    override fun mouseScrolled(mouseX: Double, mouseY: Double, scrollDelta: Double): Boolean {
        centeredLevel = (centeredLevel - scrollDelta.toInt()).coerceIn(1, AutoAllocationPlan.MAX_ENTRIES)
        return true
    }

    override fun onClose() { minecraft?.setScreen(returnTo) }
}
