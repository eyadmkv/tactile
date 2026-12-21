package com.eyadmkv.tactile

import androidx.compose.animation.core.SpringSpec
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Writes the spring curves the library produces, so anything else that draws a Tactile spring can be
 * checked against the library instead of against a second copy of the same equation.
 *
 * The file is committed at `docs/fixtures/springs.json`. The test regenerates it in memory and fails
 * when the committed copy differs, so the fixture cannot drift from the code. To accept a change,
 * run with `TACTILE_UPDATE_FIXTURES=1` and commit the result.
 */
class SpringFixtureTest {

    @Test
    fun theCommittedFixtureMatchesTheSpringsInTheCode() {
        val generated = buildJson()
        val file = File(FixturePath)

        if (System.getenv("TACTILE_UPDATE_FIXTURES") == "1") {
            file.parentFile?.mkdirs()
            file.writeText(generated)
            println("wrote $FixturePath")
            return
        }

        assertTrue("$FixturePath is missing. Run with TACTILE_UPDATE_FIXTURES=1 to write it.", file.exists())
        val committed = file.readText()
        if (committed != generated) {
            val firstDifference = committed.lines().zip(generated.lines())
                .indexOfFirst { (a, b) -> a != b }
            throw AssertionError(
                "$FixturePath is stale: line ${firstDifference + 1} differs from what the springs produce. " +
                    "Run with TACTILE_UPDATE_FIXTURES=1 and commit the result.",
            )
        }
    }

    private fun buildJson(): String {
        val cases = buildList {
            add(TactileSpring.Smooth to "Smooth")
            add(TactileSpring.Snappy to "Snappy")
            add(TactileSpring.Bouncy to "Bouncy")
            add(TactileSpring.Interactive to "Interactive")
            add(TactileSpring.Soft to "Soft")
            add(TactileSpring.Elastic to "Elastic")
        }
        // The ranges the motion lab lets a person explore.
        val sweep = buildList {
            for (response in Responses) {
                for (damping in DampingRatios) {
                    add(TactileSpring.of(response = response, damping = damping) to null)
                }
            }
        }

        return buildString {
            appendLine("{")
            appendLine("""  "generatedBy": "SpringFixtureTest",""")
            appendLine(
                """  "notes": "Displacement normalised to the target, sampled at 1/60 s. """ +
                    """Regenerate with TACTILE_UPDATE_FIXTURES=1.",""",
            )
            appendLine("  \"sampleRateHz\": 60,")
            appendLine("  \"sampleCount\": $SampleCount,")
            appendLine("  \"springs\": [")
            (cases + sweep).forEachIndexed { index, (spring, name) ->
                append(entry(spring, name))
                appendLine(if (index == cases.size + sweep.size - 1) "" else ",")
            }
            appendLine("  ]")
            appendLine("}")
        }
    }

    private fun entry(spring: TactileSpring, name: String?): String {
        val spec: SpringSpec<Float> = spring.spec()
        return buildString {
            appendLine("    {")
            if (name != null) appendLine("""      "preset": "$name",""")
            appendLine("      \"response\": ${num(spring.response)},")
            appendLine("      \"dampingRatio\": ${num(spring.dampingRatio)},")
            appendLine("      \"stiffness\": ${num(spring.stiffness)},")
            appendLine("      \"damping\": ${num(spring.damping)},")
            appendLine("      \"composeDampingRatio\": ${num(spec.dampingRatio)},")
            appendLine("      \"composeStiffness\": ${num(spec.stiffness)},")
            appendLine("      \"composeVisibilityThreshold\": ${spec.visibilityThreshold?.let { num(it) } ?: "null"},")
            append("      \"samples\": [")
            append(
                (0 until SampleCount).joinToString(", ") { frame ->
                    num(sample(spring, frame / 60.0))
                },
            )
            appendLine("]")
            append("    }")
        }
    }

    /**
     * Step response of a unit-mass spring released from rest at -1, normalised so 1 is the target.
     * This is the curve Compose's spring solver follows before it applies a visibility threshold.
     */
    private fun sample(spring: TactileSpring, seconds: Double): Float {
        val omega = 2.0 * PI / spring.response
        val zeta = spring.dampingRatio.toDouble()
        val y = when {
            zeta < 1.0 -> {
                val damped = omega * sqrt(1.0 - zeta * zeta)
                1.0 - exp(-zeta * omega * seconds) *
                    (cos(damped * seconds) + (zeta * omega / damped) * sin(damped * seconds))
            }

            zeta == 1.0 -> 1.0 - exp(-omega * seconds) * (1.0 + omega * seconds)

            else -> {
                val root = omega * sqrt(zeta * zeta - 1.0)
                val a = -zeta * omega + root
                val b = -zeta * omega - root
                1.0 - (b * exp(a * seconds) - a * exp(b * seconds)) / (b - a)
            }
        }
        return y.toFloat()
    }

    private fun num(value: Number): String = String.format(java.util.Locale.US, "%.6f", value.toDouble())

    private companion object {
        const val FixturePath = "docs/fixtures/springs.json"
        const val SampleCount = 61
        val Responses = listOf(0.15f, 0.25f, 0.35f, 0.5f, 0.65f, 0.8f, 1.0f)
        val DampingRatios = listOf(0.3f, 0.45f, 0.6f, 0.7f, 0.85f, 1.0f)
    }
}
