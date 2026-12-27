package first.util.lib.hardware;

import org.wpilib.hardware.bus.CANPort;



@Deprecated
public interface PortConvertor<TYPE> {

    TYPE fromInt(int port);

    int toInt(TYPE port);



    PortConvertor<CANPort> CAN = new PortConvertor<CANPort>() {
        @Override
        public CANPort fromInt(int port) {
            return switch (port) {
                case 0 -> CANPort.CAN_D0;
                case 1 -> CANPort.CAN_D1;
                case 2 -> CANPort.CAN_D2;
                case 3 -> CANPort.CAN_D3;
                case 4 -> CANPort.CAN_D4;
                case 5 -> CANPort.CAN_D5;
                case 6 -> CANPort.CAN_D6;
                case 7 -> CANPort.CAN_D7;
                case 8 -> CANPort.CAN_D8;
                case 9 -> CANPort.CAN_D9;
                case 10 -> CANPort.CAN_D10;
                case 11 -> CANPort.CAN_D11;
                case 12 -> CANPort.CAN_D12;
                case 13 -> CANPort.CAN_D13;
                case 14 -> CANPort.CAN_D14;
                case 15 -> CANPort.CAN_D15;
                case 16 -> CANPort.CAN_D16;
                case 17 -> CANPort.CAN_D17;
                case 18 -> CANPort.CAN_D18;
                case 19 -> CANPort.CAN_D19;
                case 20 -> CANPort.CAN_S0;
                case 21 -> CANPort.CAN_S1;
                case 22 -> CANPort.CAN_S2;
                case 23 -> CANPort.CAN_S3;
                case 24 -> CANPort.CAN_S4;
                default -> throw new IllegalArgumentException("Invalid port: " + port);
            };
        }

        @Override
        public int toInt(CANPort port) {
            return switch (port) {
                case CAN_D0 -> 0;
                case CAN_D1 -> 1;
                case CAN_D2 -> 2;
                case CAN_D3 -> 3;
                case CAN_D4 -> 4;
                case CAN_D5 -> 5;
                case CAN_D6 -> 6;
                case CAN_D7 -> 7;
                case CAN_D8 -> 8;
                case CAN_D9 -> 9;
                case CAN_D10 -> 10;
                case CAN_D11 -> 11;
                case CAN_D12 -> 12;
                case CAN_D13 -> 13;
                case CAN_D14 -> 14;
                case CAN_D15 -> 15;
                case CAN_D16 -> 16;
                case CAN_D17 -> 17;
                case CAN_D18 -> 18;
                case CAN_D19 -> 19;
                case CAN_S0 -> 20;
                case CAN_S1 -> 21;
                case CAN_S2 -> 22;
                case CAN_S3 -> 23;
                case CAN_S4 -> 24;
            };
        }
    };

    PortConvertor<Integer> INT = new PortConvertor<Integer>() {
        @Override
        public Integer fromInt(int port) {
            return port;
        }

        @Override
        public int toInt(Integer port) {
            return port;
        }
    };
}
