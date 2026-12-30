# Adapter reference

`com.monindo.protocol.modbus.serial.jserialcomm`.

## JSerialCommChannel

It implements `SerialChannel`. `of(portName)` and `of(portName, halfDuplex)` open nothing; `open` does.
A closed channel cannot be opened again: the client and server ask for a new one.

## HalfDuplex

| Value | The direction is switched by |
|---|---|
| `AUTOMATIC` (default) | the hardware, or the line is full duplex |
| `DRIVER` | the driver of the operating system, where it can |
| `RTS` | the adapter sets RTS while it sends |

With `RTS`, the switching time depends on the computer. Prefer hardware that switches itself.

## Limits

- Flow control is off.
- A write has no time limit: a driver that does not accept bytes blocks the line until it is closed.
- Drain waits at most the time of the bytes on the line, plus 10 s.
- One discard of the input drops at most 64 KiB. Thus a line that does not stop cannot hold the caller.
- The tests use pseudo terminals. They check neither speed, parity nor timing.
