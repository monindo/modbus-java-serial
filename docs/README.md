# Documentation of modbus-serial-jserialcomm

| Page | Content |
|---|---|
| [Use a serial port](modbus/use-a-serial-port.md) | how to add the adapter and open a port |
| [Adapter reference](modbus/adapter-reference.md) | class, modes and limits |
| [Dependency licences](modbus/dependency-licenses.md) | licences of what the adapter uses |

The adapter uses jSerialComm 2.11.4 under the Apache License 2.0. jSerialComm contains native code.

The client and the server use the adapter through the `SerialChannel` interface of modbus-common. Their own
documentation explains how to read and write.

Failures of the line reach the application as the failures of the client or server.
