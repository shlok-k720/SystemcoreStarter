package first.util.lib.a301;

import com.revrobotics.REVLibError;
import com.revrobotics.spark.A301;

import org.wpilib.driverstation.DriverStationErrors;

import first.util.lib.hardware.HardwareChanger;

/** Wiring configuration for one A301, declared at registration. */
public record A301Config(
        boolean isInverted,
        A301.IdleMode zeroPowerBehavior
) implements HardwareChanger<A301> {

    @Override
    public void apply(A301 toApplyTo) {
        toApplyTo.setInverted(isInverted);
        REVLibError result = toApplyTo.setIdleMode(zeroPowerBehavior);
        if (result != REVLibError.kOk) {
            DriverStationErrors.reportError("A301 " + toApplyTo.getDeviceId()
                    + " failed to set idle mode " + zeroPowerBehavior + ": " + result, false);
        }
    }
}
