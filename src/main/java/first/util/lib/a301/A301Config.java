package first.util.lib.a301;

import com.revrobotics.REVLibError;
import com.revrobotics.spark.A301;

import org.wpilib.driverstation.DriverStationErrors;

public record A301Config(
        boolean isInverted,
        A301.IdleMode zeroPowerBehavior
) {
    public A301 apply(A301 toApplyTo) {
        toApplyTo.setInverted(isInverted);
        REVLibError result = toApplyTo.setIdleMode(zeroPowerBehavior);
        if (result != REVLibError.kOk) {
            DriverStationErrors.reportError("A301 " + toApplyTo.getDeviceId()
                    + " failed to set idle mode " + zeroPowerBehavior + ": " + result, false);
        }
        return toApplyTo;
    }
}
