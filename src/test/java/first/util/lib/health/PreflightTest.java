package first.util.lib.health;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PreflightTest {

    @Test
    void reportSeparatesFailuresAndWarnings() {
        Preflight.Report report = new Preflight()
                .check("battery", () -> false, "battery low")
                .warn("camera", () -> false, "no camera")
                .check("imu", () -> true, "imu dead")
                .run();
        assertFalse(report.ok());
        assertEquals(1, report.failures().size());
        assertEquals(1, report.warnings().size());
        assertTrue(report.summary().contains("FAIL battery: battery low"));
    }

    @Test
    void throwingCheckFailsInsteadOfHidingTheRest() {
        Preflight.Report report = new Preflight()
                .check("boom", () -> {
                    throw new IllegalStateException("nope");
                }, "unused")
                .check("fine", () -> true, "unused")
                .run();
        assertFalse(report.ok());
        assertEquals(2, report.results().size());
        assertTrue(report.summary().contains("threw IllegalStateException"));
    }

    @Test
    void allPassIsOk() {
        Preflight.Report report = new Preflight()
                .check("battery", () -> true, "battery low")
                .run();
        assertTrue(report.ok());
        assertEquals("Preflight OK (1 checks)", report.summary());
    }

    @Test
    void duplicateCheckNamesAreRejected() {
        Preflight preflight = new Preflight().check("battery", () -> true, "low");
        org.junit.jupiter.api.Assertions.assertThrows(
                IllegalArgumentException.class,
                () -> preflight.warn("battery", () -> true, "low"));
    }
}
