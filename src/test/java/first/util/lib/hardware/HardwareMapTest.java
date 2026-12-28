package first.util.lib.hardware;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

class HardwareMapTest {

    /** Test map with a fake device type; no real hardware involved. */
    private static final class TestMap extends HardwareMap {
        final AtomicInteger creations = new AtomicInteger();

        TestMap() {
            register("motor", port -> {
                creations.incrementAndGet();
                return new StringBuilder("device-on-" + port);
            }, 3);
        }

        void registerWithChangers(AtomicInteger applications) {
            register("changed", port -> new StringBuilder("device"),
                    1,
                    device -> {
                        applications.incrementAndGet();
                        device.append("-inverted");
                    },
                    device -> device.append("-coast"));
        }

        void registerMotorAgain() {
            register("motor", port -> new StringBuilder(), 4);
        }
    }

    @Test
    void getCreatesOnceAndCaches() {
        TestMap map = new TestMap();
        StringBuilder first = map.get(StringBuilder.class, "motor");
        StringBuilder second = map.get(StringBuilder.class, "motor");
        assertSame(first, second);
        assertEquals(1, map.creations.get());
        assertEquals("device-on-3", first.toString());
    }

    @Test
    void missingNameFailsWithNameInMessage() {
        TestMap map = new TestMap();
        IllegalArgumentException e = assertThrows(
                IllegalArgumentException.class,
                () -> map.get(StringBuilder.class, "frontLeft"));
        assertTrue(e.getMessage().contains("frontLeft"));
        assertNull(map.tryGet(StringBuilder.class, "frontLeft"));
    }

    @Test
    void duplicateRegistrationFails() {
        TestMap map = new TestMap();
        assertThrows(IllegalArgumentException.class, map::registerMotorAgain);
    }

    @Test
    void changersApplyOnceInOrderAtFirstGet() {
        TestMap map = new TestMap();
        AtomicInteger applications = new AtomicInteger();
        map.registerWithChangers(applications);
        assertEquals(0, applications.get());
        assertEquals("device-inverted-coast",
                map.get(StringBuilder.class, "changed").toString());
        map.get(StringBuilder.class, "changed");
        assertEquals(1, applications.get());
    }

    @Test
    void wrongTypeFails() {
        TestMap map = new TestMap();
        assertThrows(
                IllegalArgumentException.class,
                () -> map.get(Integer.class, "motor"));
    }
}
