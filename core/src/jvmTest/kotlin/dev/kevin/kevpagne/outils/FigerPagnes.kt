package dev.kevin.kevpagne.outils

import dev.kevin.kevpagne.domain.campaign.Campaign
import dev.kevin.kevpagne.domain.campaign.pagnes.Handmade
import dev.kevin.kevpagne.domain.generator.Difficulty
import dev.kevin.kevpagne.domain.generator.GenParams
import dev.kevin.kevpagne.domain.generator.LevelGenerator
import dev.kevin.kevpagne.domain.model.Dye
import dev.kevin.kevpagne.domain.model.Level
import dev.kevin.kevpagne.domain.model.PagneName
import dev.kevin.kevpagne.domain.model.Place
import java.io.File
import kotlin.test.Test

/**
 * Outil de fabrication, pas un test : avec `KEV_FIGER=1`, il génère pour chaque atelier une réserve
 * de pagnes, les classe par difficulté, en choisit dix (dents de scie qui montent, niveaux corsés au
 * 5e et au 10e rang) et réécrit les fichiers `Atelier0.kt` à `Atelier5.kt` : la route est figée.
 *
 * KEV_FIGER=1 CI=1 ./gradlew --no-daemon :core:jvmTest --tests '*FigerPagnes*'
 */
class FigerPagnes {
    @Test
    fun figer() {
        if (System.getenv("KEV_FIGER") == null) return
        val dir = File(System.getenv("KEV_FIGER_DIR") ?: DEFAULT_DIR)
        val taken = HashSet<List<Boolean>>()
        (Handmade.TUTORIAL + Handmade.FIGURES).forEach { taken += it.solution }
        for (world in 0 until Campaign.STAGES) {
            val levels = world(world, taken)
            File(dir, "Atelier$world.kt").writeText(source(world, levels))
            for ((i, level) in levels.withIndex()) {
                if (level == null) continue
                val number = world * Campaign.STAGE + i + 1
                val score = Difficulty.score(level)
                println("niveau $number ${level.width}x${level.height} « ${level.name} » score $score")
            }
        }
    }

    private fun world(
        world: Int,
        taken: MutableSet<List<Boolean>>,
    ): List<Level?> {
        val side = Campaign.SIDES[world]
        val dye = Dye.entries[world]
        val pool = ArrayList<Level>()
        var seed = SEED_BASE + world * SEED_WORLD
        while (pool.size < POOL && seed < SEED_BASE + world * SEED_WORLD + MAX_SEEDS) {
            val level = LevelGenerator.generate(GenParams(side, side, dye), seed++)
            if (taken.add(level.solution)) pool += level
        }
        val sorted = pool.sortedBy { Difficulty.score(it) }
        val used = HashSet<Int>()
        val names = HashSet<PagneName>()
        return (1..Campaign.STAGE).map { position ->
            handmade(world, position)?.let { return@map null }
            val target = (quantile(position) * (sorted.size - 1)).toInt()
            val index = sorted.indices.filter { it !in used }.minBy { kotlin.math.abs(it - target) }
            used += index
            rename(sorted[index], names)
        }
    }

    /** Dans l'atelier 1, les quatre leçons ; ailleurs, le pagne figuratif en ouverture. */
    private fun handmade(
        world: Int,
        position: Int,
    ): String? =
        when {
            world == 0 && position <= Handmade.TUTORIAL.size -> "Handmade.TUTORIAL[${position - 1}]"
            world > 0 && position == 1 -> "Handmade.FIGURES[${world - 1}]"
            else -> null
        }

    /** Rang visé dans la réserve triée : une pente douce, des pics au 5e et au 10e, un répit après. */
    private fun quantile(position: Int): Double =
        when (position) {
            5 -> 0.8
            10 -> 0.97
            6 -> 0.3
            else -> 0.08 + 0.5 * (position - 1) / 9.0
        }

    /** Deux pagnes d'un même atelier ne portent jamais le même nom. */
    private fun rename(
        level: Level,
        names: MutableSet<PagneName>,
    ): Level {
        val woven = level.name as? PagneName.Woven ?: return level
        val name =
            (listOf(woven.place) + Place.entries)
                .map { PagneName.Woven(woven.family, it) }
                .firstOrNull { it !in names } ?: woven
        names += name
        return Level(level.width, level.height, level.solution, name, level.dye)
    }

    private fun source(
        world: Int,
        levels: List<Level?>,
    ): String {
        val dye = Dye.entries[world]
        val out = StringBuilder()
        out.appendLine("package dev.kevin.kevpagne.domain.campaign.pagnes")
        out.appendLine()
        out.appendLine("import dev.kevin.kevpagne.domain.model.Dye")
        out.appendLine("import dev.kevin.kevpagne.domain.model.Family")
        out.appendLine("import dev.kevin.kevpagne.domain.model.Level")
        out.appendLine("import dev.kevin.kevpagne.domain.model.Place")
        out.appendLine()
        val tint = dye.name.lowercase()
        out.appendLine("/** Atelier ${world + 1} (teinture $tint) : figé par `outils/FigerPagnes`, ne pas modifier à la main. */")
        out.appendLine("internal val ATELIER_$world: List<Level> =")
        out.appendLine("    listOf(")
        for ((i, level) in levels.withIndex()) {
            if (level == null) {
                out.appendLine("        ${handmade(world, i + 1)},")
                continue
            }
            out.appendLine("        pagne(")
            val name = level.name as PagneName.Woven
            out.appendLine("            Family.${name.family.name},")
            out.appendLine("            Place.${name.place.name},")
            out.appendLine("            Dye.${dye.name},")
            for (y in 0 until level.height) {
                val row = (0 until level.width).joinToString("") { x -> if (level.solution[level.index(x, y)]) "#" else "." }
                out.appendLine("            \"$row\",")
            }
            out.appendLine("        ),")
        }
        out.appendLine("    )")
        return out.toString()
    }

    private companion object {
        const val DEFAULT_DIR = "src/commonMain/kotlin/dev/kevin/kevpagne/domain/campaign/pagnes"
        const val POOL = 90
        const val MAX_SEEDS = 600
        const val SEED_BASE = 31_000L
        const val SEED_WORLD = 1_000L
    }
}
