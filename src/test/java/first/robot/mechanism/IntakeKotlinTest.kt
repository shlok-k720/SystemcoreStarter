package first.robot.mechanism

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/**
 * Kotlin test, living in `src/test/java` next to the Java tests. JUnit 5
 * runs on the JVM and does not care which language wrote the test class,
 * so no extra test dependency is needed for Kotlin tests.
 */
class IntakeKotlinTest {

    @Test
    fun `intake reports its module name`() {
        assertEquals("Intake", Intake().name)
    }

    @Test
    fun `power starts at zero`() {
        assertEquals(0.0, Intake(0.5).power, 1e-9)
    }
}
