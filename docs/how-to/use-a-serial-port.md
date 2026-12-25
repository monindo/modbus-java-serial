# Use a serial port

This guide shows how to use a serial port of the computer.

1. Add `com.monindo.protocol:modbus-serial-jserialcomm` to your project.

2. Find the name of the port, such as `/dev/ttyUSB0` or `COM3`. Give your user the right to open it.

3. Give a source of channels to the client or the server.

   ```java
   ModbusClient client = ModbusClient.serial(() -> JSerialCommChannel.of("/dev/ttyUSB0"),
           SerialMode.RTU, SerialSettings.of(19200, Parity.EVEN)).anomalyReports(true).build();
   ```

4. For a two-wire RS-485 adapter that does not switch the direction itself, choose a mode:

   ```java
   JSerialCommChannel.of("/dev/ttyUSB0", HalfDuplex.DRIVER);
   ```

5. Start Java with `--enable-native-access=ALL-UNNAMED` (class path) to permit the native library.

If frames are lost, raise `frameSilence` in the builder.
