package first.util.lib.a301;

import com.revrobotics.spark.A301;

public record A301Config(
        boolean isInverted,
        A301.IdleMode zeroPowerBehavior
) {
    public A301 apply(A301 toApplyTo) {
        toApplyTo.setInverted(isInverted);
        toApplyTo.setIdleMode(zeroPowerBehavior);
        return toApplyTo;
    }
}
