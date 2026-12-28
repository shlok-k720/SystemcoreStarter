package first.util.lib.power;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;

class PowerTest {

    @Test
    void deratesAndShedsByPriority() {
        var volts = new AtomicReference<>(12.6);
        Power power = new Power(Power.Config.defaults(), volts::get);
        Power.Load drive = power.load("drive", 10, 40);
        Power.Load intake = power.load("intake", 1, 40);

        power.update();
        assertEquals(Power.State.OK, power.state());
        assertEquals(1, power.derate());
        // 60 A budget: drive fully funded, intake gets the remaining 20.
        assertEquals(40, drive.allowedAmps());
        assertEquals(20, intake.allowedAmps());
        assertEquals(0.5, intake.factor());

        volts.set(11.0);
        power.update();
        assertEquals(Power.State.WARN, power.state());
        assertEquals(0.75, power.derate());
        // Every load derates to 75% and the budget shrinks to 45 A:
        // drive gets 30, intake gets what is left.
        assertEquals(30, drive.allowedAmps());
        assertEquals(15, intake.allowedAmps());
        assertEquals(0.75, drive.factor());

        volts.set(10.0);
        power.update();
        assertEquals(Power.State.CRITICAL, power.state());
        assertEquals(0.5, power.derate());
    }

    @Test
    void hysteresisStopsFlapping() {
        var volts = new AtomicReference<>(11.4);
        Power power = new Power(Power.Config.defaults(), volts::get);
        power.update();
        assertEquals(Power.State.WARN, power.state());
        volts.set(11.6); // above warn, inside hysteresis band
        power.update();
        assertEquals(Power.State.WARN, power.state());
        volts.set(11.8);
        power.update();
        assertEquals(Power.State.OK, power.state());
    }

    @Test
    void nonFiniteVoltageFailsSafe() {
        var volts = new AtomicReference<>(Double.POSITIVE_INFINITY);
        Power power = new Power(Power.Config.defaults(), volts::get);
        power.update();
        assertEquals(Power.State.CRITICAL, power.state());
    }
}
