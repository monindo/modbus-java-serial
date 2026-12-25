# Documentation of modbus-java-serial

Start with [Read a value over your first serial line](tutorials/first-serial-line.md). Then use the how-to guides for
a task, and the reference for exact names and defaults.

The client and the server use the adapter through the `SerialChannel` interface of modbus-java-common. Their own
documentation explains how to read and write. A failure of the line reaches the application as a failure of the client
or of the server.

The adapter uses jSerialComm 2.11.4 under the Apache License 2.0. jSerialComm contains native code.

## Tutorials

| Page | Content |
|---|---|
| [Read a value over your first serial line](tutorials/first-serial-line.md) | Join two virtual ports and read a value from one to the other |

## How-to guides

| Page | Content |
|---|---|
| [Use a serial port](how-to/use-a-serial-port.md) | Add the adapter and open a port |

## Reference

| Page | Content |
|---|---|
| [Adapter reference](reference/adapter.md) | Class, modes and limits |
| [Dependency licences](reference/dependency-licenses.md) | Licences of what the adapter uses |

## Maintenance

Each page describes the current code. Update a page when the public API, a default or a behaviour that it describes
changes. `DocsConsistencyTest` checks that every page is in this index and that its links resolve.
