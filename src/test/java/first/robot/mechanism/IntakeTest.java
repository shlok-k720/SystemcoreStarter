package first.robot.mechanism;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * Java test calling the Kotlin {@link Intake}. This is the proof that
 * joint compilation works in the Java-to-Kotlin direction: the Kotlin
 * property {@code power} is visible here as {@code getPower()}.
 */
class IntakeTest {

    @Test
    void runSetsPowerAndStopClearsIt() {
        Intake intake = new Intake(0.8);
        assertEquals(0.0, intake.getPower(), 1e-9);
        intake.run();
        assertEquals(0.8, intake.getPower(), 1e-9);
        intake.stop();
        assertEquals(0.0, intake.getPower(), 1e-9);
    }

    @Test
    void defaultMaxPowerIsFull() {
        Intake intake = new Intake();
        intake.run();
        assertEquals(1.0, intake.getPower(), 1e-9);
    }
}
