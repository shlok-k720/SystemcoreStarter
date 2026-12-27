// Copyright (c) FIRST and other WPILib contributors.
// Open Source Software; you can modify and/or share it under the terms of
// the WPILib BSD license file in the root directory of this project.

package first.util.robot;

import org.wpilib.command3.Scheduler;
import org.wpilib.driverstation.DriverStationErrors;
import org.wpilib.epilogue.Epilogue;
import org.wpilib.framework.OpModeRobot;
import org.wpilib.telemetry.Telemetry;
import org.wpilib.telemetry.TelemetryTable;
import first.robot.mechanism.Module;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

import first.robot.MainRobot;
import first.util.context.Context;

/**
 * The methods in this class are called automatically as described in the OpModeRobot documentation.
 * OpMode classes anywhere in the package (or sub-packages) where this class is located are
 * automatically registered to display in the Driver Station. If you change the name of this class
 * or the package after creating this project, you must also update the Main.java file in the
 * project.
 */
public abstract class Robot extends OpModeRobot {

  public static final String TELEMETRY_ROOT = "Modules";

  public static Robot createCurrent() {
    return new MainRobot();
  }

  /**
   * This function is run when the robot is first started up and should be used for any
   * initialization code.
   */
  public Robot() {
    this(0.01); //todo constantanize
  }

  public Robot(double period) {
    super(period);
  }

  /** This function is called exactly once when the DS first connects. */
  @Override
  public void driverStationConnected() {}

  /**
   * This function is called periodically anytime when no opmode is selected, including when the
   * Driver Station is disconnected.
   */
  @Override
  public void nonePeriodic() {}

  @Override
  public void robotPeriodic() {
    Scheduler.getDefault().run();
    log();
    Epilogue.update(this);
  }

  private final List<Entry> entries = new CopyOnWriteArrayList<>();
  private boolean loggingEnabled = true;

  /** Registers a module and returns it. Modules are logged in registration order. */
  public <T extends Module> T register(T module) {
    Objects.requireNonNull(module, "module");
    for (Entry entry : entries) {
      if (entry.module == module) {
        throw new IllegalArgumentException(module.getName() + " is already registered");
      }
    }
    entries.add(new Entry(module));
    return module;
  }

  /** Logs every module. A module whose {@code log} throws is reported once and skipped afterwards. */
  public void log() {
    if (!loggingEnabled) {
      return;
    }
    for (Entry entry : entries) {
      if (entry.table == null) {
        continue;
      }
      try {
        entry.module.log(entry.table);
      } catch (RuntimeException e) {
        entry.table = null;
        DriverStationErrors.reportError(
                "Logging disabled for " + entry.module.getName() + " after exception: " + e, e.getStackTrace());
      }
    }
  }


  private static class Entry {
    final Module module;
    // Cleared if log() throws, so one bad module can't spam errors every loop.
    TelemetryTable table;

    Entry(Module module) {
      this.module = module;
      table = Telemetry.getTable(TELEMETRY_ROOT).getTable(module.getName());
    }
  }

  public void stopAll() {
    RuntimeException failure = null;
    for (Entry entry : entries) {
      try {
        entry.module.stop();
      } catch (RuntimeException e) {
        if (failure == null) {
          failure = e;
        } else {
          failure.addSuppressed(e);
        }
      }
    }
    if (failure != null) {
      throw failure;
    }
  }

  public void setLoggingEnabled(boolean enabled) {
    loggingEnabled = enabled;
  }

  public List<Module> getModules() {
    List<Module> out = new ArrayList<>(entries.size());
    for (Entry entry : entries) {
      out.add(entry.module);
    }
    return List.copyOf(out);
  }

  /** Returns the first registered module of the given type, if any. */
  public <T extends Module> Optional<T> getModule(Class<T> type) {
    for (Entry entry : entries) {
      if (type.isInstance(entry.module)) {
        return Optional.of(type.cast(entry.module));
      }
    }
    return Optional.empty();
  }
}
