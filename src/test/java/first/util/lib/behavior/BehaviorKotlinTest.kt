package first.util.lib.behavior

import first.util.lib.behavior.goap.Goap
import first.util.lib.behavior.goap.goap
import first.util.lib.behavior.stream.stream
import first.util.lib.behavior.tree.Status
import first.util.lib.behavior.tree.selector
import first.util.lib.behavior.tree.sequence
import first.util.lib.health.preflight
import first.util.lib.health.check
import first.util.lib.power.power
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class BehaviorKotlinTest {

    @Test
    fun treeDslTicks() {
        var nestedRan = false
        val tree = sequence {
            condition { true }
            selector {
                condition { false }
                action { nestedRan = true }
            }
        }
        assertEquals(Status.SUCCESS, tree.tick(null))
        // Proves the nested selector was added, not silently dropped.
        assertTrue(nestedRan)
    }

    @Test
    fun streamAndPreflightAndPowerDsl() {
        val ballLoaded = stream(false)
        ballLoaded.set(true)
        assertTrue(ballLoaded.get())

        val report = preflight {
            check("battery", "battery low") { true }
        }.run()
        assertTrue(report.ok())

        val power = power { budgetAmps = 50.0 }
        val drive = power.load("drive", 10, 40.0)
        assertEquals(40.0, drive.requestedAmps())
    }

    @Test
    fun goapDslBuildsCommand() {
        val scored = Goap.Fact.of<Boolean>("scored")
        val world = Goap.World().set(scored, true)
        // Goal already holds, so the command body would finish immediately;
        // here we only prove the DSL builds a named command.
        val command = goap("Score", { world }, Goap.condition(scored, true)) {
            action("shoot") {
                sets(scored, true)
                cost(2.0)
            }
        }
        assertTrue(command.toString().isNotEmpty())
    }
}
