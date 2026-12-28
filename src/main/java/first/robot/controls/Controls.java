package first.robot.controls;

import org.wpilib.command3.button.CommandGamepad;

import first.robot.constants.Constants;

public final class Controls {
    public final CommandGamepad driver = new CommandGamepad(Constants.DRIVER_CONTROLLER_PORT);
}
