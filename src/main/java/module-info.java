/**
 * Serial ports of this computer for the Modbus client and server, through the jSerialComm library.
 *
 * <p>The client and the server read and write a serial line through the {@code SerialChannel} interface of the
 * module {@code com.monindo.protocol.modbus.common}.
 * {@link com.monindo.protocol.modbus.serial.jserialcomm.JSerialCommChannel} implements it for a port of this
 * computer. Give a supplier of channels to {@code ModbusClient.serial} or {@code ModbusServer.serial}:
 *
 * {@snippet id=supplier :
 * // The client or the server asks for a new channel each time it opens the line.
 * Supplier<SerialChannel> line = () -> JSerialCommChannel.of("/dev/ttyUSB0");   // COM3 on Windows
 * }
 *
 * <h2>Native code</h2>
 * jSerialComm loads a native library. From Java 24, the JVM warns when a library loads native code without
 * permission. Start Java with {@code --enable-native-access=ALL-UNNAMED} on the class path, or with
 * {@code --enable-native-access=com.fazecast.jSerialComm} on the module path. Give your user the right to open the
 * port.
 *
 * <p>No other Modbus module depends on this one.
 */
module com.monindo.protocol.modbus.serial.jserialcomm {
    requires transitive com.monindo.protocol.modbus.common;
    requires com.fazecast.jSerialComm;

    exports com.monindo.protocol.modbus.serial.jserialcomm;
}
