package first.util.lib.hardware;

import com.revrobotics.spark.A301;

import org.wpilib.hardware.bus.CANPort;
import org.wpilib.hardware.imu.OnboardIMU;

public interface Hardware<HARDWARE, PORT> {
    HARDWARE create(PORT port);

    Hardware<A301, CANPort> REV_A301 = A301::new;
    Hardware<OnboardIMU, OnboardIMU.MountOrientation> ONBOARD_IMU = OnboardIMU::new;
}
