/**
 * Serial port adapter on jSerialComm. No other Modbus module depends on this one.
 */
module com.monindo.protocol.modbus.serial.jserialcomm {
    requires transitive com.monindo.protocol.modbus.common;
    requires com.fazecast.jSerialComm;

    exports com.monindo.protocol.modbus.serial.jserialcomm;
}
