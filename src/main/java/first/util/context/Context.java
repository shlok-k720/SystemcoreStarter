package first.util.context;

import org.wpilib.driverstation.Alliance;
import org.wpilib.driverstation.MatchState;
import org.wpilib.driverstation.MatchType;
import org.wpilib.framework.OpModeRobot;

import java.util.Objects;
import java.util.Optional;

import first.robot.opmode.base.EnhancedOpMode;
import first.robot.opmode.base.utility.OpModeUtility;

public record Context(
        OpModeRobot robot,
        EnhancedOpMode opmode
) {
    public Context {
        Objects.requireNonNull(robot, "robot");
        Objects.requireNonNull(opmode, "opmode");
    }
    /** The nominal period of the opmode's main periodic loop, in seconds. */
    public double period() {
        return robot.getPeriod();
    }

    /** The alliance color of the opmode's match, if any. */
    public Optional<Alliance> getAllianceColor() { return MatchState.getAlliance(); }

    /** The match type (none, practice, qualifications, playoffs) */
    public MatchType getMatchType() { return MatchState.getMatchType(); }


    /** Returns the robot cast to a specific type, e.g. {@code context.robot(Robot.class)}. */
    public <R extends OpModeRobot> R robot(Class<R> type) {
        return type.cast(robot);
    }

    /** Returns the name of the opmode class. */
    public String opModeName() {
        return opmode.getClass().getSimpleName();
    }

    /** Looks up another utility registered on the same opmode. */
    public <T extends OpModeUtility> Optional<T> utility(Class<T> type) {
        return opmode.getUtility(type);
    }

    /** Looks up another utility registered on the same opmode, throwing if it is absent. */
    public <T extends OpModeUtility> T requireUtility(Class<T> type) {
        return utility(type).orElseThrow(() -> new IllegalStateException(
                type.getSimpleName() + " is not registered on " + opModeName()));
    }
}
