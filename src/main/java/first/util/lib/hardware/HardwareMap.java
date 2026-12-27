package first.util.lib.hardware;

import org.wpilib.hardware.bus.CANPort;

import java.util.HashMap;
import java.util.Map;

public abstract class HardwareMap {
    private record HardwareRecord<T, S>(Hardware<T, S> hardware, S port) {
        T create() {
            return hardware.create(port);
        }
    }
    private final Map<String, HardwareRecord<?, ?>> mappings = new HashMap<>();


    protected <T, S> void register(String name, Hardware<T, S> hardware, S port) {
        mappings.put(name, new HardwareRecord<>(hardware, port));
    }


    public <T> T get(Class<? extends T> classOrInterface, String name) {
        return classOrInterface.cast(mappings.get(name).create());
    }

    public <T> T tryGet(Class<? extends T> classOrInterface, String name) {
        HardwareRecord<?, ?> record = mappings.get(name);
        if (record == null) {
            return null;
        }
        return classOrInterface.cast(record.create());
    }





    protected void registerA301(String name, CANPort port) {
        register(name, Hardware.REV_A301, port);
    }
}
