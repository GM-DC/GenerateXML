package com.owlcode.generatorxml.core.layout

class LayoutEngineTB : LayoutEngine {
    override fun computePositions(
        nodes: List<Map<String, Any?>>,
        edges: List<Map<String, Any?>>,
        cfg: LayoutConfig
    ): Map<String, Pair<Int, Int>> {
        val nodeById = nodes.associateBy { it["id"] as? String ?: "" }
        val pos = mutableMapOf<String, Pair<Int, Int>>()
        var level = 0
        nodes.firstOrNull()?.let { n -> (n["id"] as? String)?.let { pos[it] = cfg.padX to cfg.padY } }
        edges.forEach { e ->
            val fromId = e["from"] as? String ?: return@forEach
            val toId = e["to"] as? String ?: return@forEach
            val fromNode = nodeById[fromId]
            val fromPos = pos[fromId] ?: run {
                val p = cfg.padX to (cfg.padY + level * (cfg.nodeH + cfg.spaceY))
                pos[fromId] = p; p
            }
            val (fx, fy) = fromPos
            if ((fromNode?.get("kind") as? String) == "decision") {
                val outs = edges.filter { it["from"] == fromId }.mapNotNull { it["to"] as? String }
                val nextY = fy + cfg.nodeH + cfg.spaceY
                val leftX = fx - (cfg.nodeW + cfg.spaceX)
                val rightX = fx + (cfg.nodeW + cfg.spaceX)
                outs.forEachIndexed { idx, tid ->
                    val x = if (idx == 0) leftX else rightX + (idx - 1) * (cfg.nodeW + cfg.spaceX)
                    pos[tid] = x to nextY
                }
            } else {
                val nextY = fy + cfg.nodeH + cfg.spaceY
                val nextX = fx
                if (pos[toId] == null) pos[toId] = nextX to nextY
            }
            level = ((pos[fromId]?.second ?: cfg.padY) - cfg.padY) / (cfg.nodeH + cfg.spaceY)
        }
        return pos
    }
}
