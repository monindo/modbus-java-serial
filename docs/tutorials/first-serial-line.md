# Read a value over your first serial line

In this tutorial you join two virtual serial ports on your computer. A small program puts a Modbus server on one port
and a client on the other port, and the client reads a temperature. You need no adapter and no device.

You need:

- a computer with macOS or Linux, and `python3`;
- JDK 21 or later and Maven 3.9 or later;
- two terminal windows.

## 1. Join two virtual ports

1. Save this text as `ports.py`:

```python
import os
import pty
import select
import tty

first, first_port = pty.openpty()
second, second_port = pty.openpty()
tty.setraw(first_port)
tty.setraw(second_port)
print(os.ttyname(first_port), os.ttyname(second_port), flush=True)
other = {first: second, second: first}
while True:
    for source in select.select(list(other), [], [])[0]:
        os.write(other[source], os.read(source, 1024))
```

2. In the first terminal, run `python3 ports.py`. It prints the names of two ports, for example
   `/dev/ttys004 /dev/ttys005`. What goes into one port comes out of the other port.

Keep this terminal open.

## 2. Make a project

Make a Maven project and [add the dependency](../../README.md#add-the-dependency) `modbus-serial-jserialcomm`. Then
add `modbus-client` and `modbus-server`, from the same repository.

## 3. Write the program

Save this text as `FirstSerialLine.java`, in the Java source directory of the project:

```java
import com.monindo.protocol.modbus.RegisterValues;
import com.monindo.protocol.modbus.UnitId;
import com.monindo.protocol.modbus.client.ModbusClient;
import com.monindo.protocol.modbus.serial.Parity;
import com.monindo.protocol.modbus.serial.SerialMode;
import com.monindo.protocol.modbus.serial.SerialSettings;
import com.monindo.protocol.modbus.serial.jserialcomm.JSerialCommChannel;
import com.monindo.protocol.modbus.server.InMemoryDataModel;
import com.monindo.protocol.modbus.server.ModbusServer;

public final class FirstSerialLine {

    public static void main(String[] args) throws Exception {
        SerialSettings settings = SerialSettings.of(19200, Parity.NONE);
        UnitId unit = new UnitId(1);
        InMemoryDataModel data = new InMemoryDataModel(100);
        data.setInputRegister(0, 215);

        try (ModbusServer server = ModbusServer.serial(() -> JSerialCommChannel.of(args[0]),
                        SerialMode.RTU, settings, unit, data).anomalyReports(true).build();
                ModbusClient client = ModbusClient.serial(() -> JSerialCommChannel.of(args[1]),
                        SerialMode.RTU, settings).anomalyReports(true).build()) {
            server.start();
            client.connect().toCompletableFuture().join();
            RegisterValues read = client.readInputRegisters(unit, 0, 1).toCompletableFuture().join();
            System.out.println("temperature: " + read.get(0) / 10.0);
        }
    }
}
```

The program gets the names of the two ports as arguments.

## 4. Run it

Run the program in the second terminal, or in your development environment. Give it:

- the Java option `--enable-native-access=ALL-UNNAMED`, because jSerialComm contains native code;
- the two port names of step 1 as arguments.

It prints:

```text
temperature: 21.5
```

The request and the answer went through the two ports as Modbus RTU frames.

## 5. See a missing device

1. Change `client.readInputRegisters(unit, 0, 1)` to `client.readInputRegisters(new UnitId(2), 0, 1)`.
2. Run the program again. After the timeout of the client, it stops with an exception.

No device on the line has the unit 2, so nobody answers. A serial line gives no other sign of a wrong unit, of wrong
settings or of a cable that is not connected.

3. Press Ctrl+C in the first terminal to close the ports.

## Next steps

- [Use a serial port](../how-to/use-a-serial-port.md) with a real adapter. Use the speed and the parity of your
  device in `SerialSettings`.
- [Adapter reference](../reference/adapter.md): the direction modes of an RS-485 line and the limits.
