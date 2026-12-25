# modbus-java-serial

[![Maven](https://img.shields.io/maven-metadata/v?metadataUrl=https%3A%2F%2Fmaven.monindo.com%2Fcom%2Fmonindo%2Fprotocol%2Fmodbus-serial-jserialcomm%2Fmaven-metadata.xml&label=maven.monindo.com)](https://maven.monindo.com/com/monindo/protocol/modbus-serial-jserialcomm/maven-metadata.xml)
[![Javadoc](https://img.shields.io/maven-metadata/v?metadataUrl=https%3A%2F%2Fmaven.monindo.com%2Fcom%2Fmonindo%2Fprotocol%2Fmodbus-serial-jserialcomm%2Fmaven-metadata.xml&label=Javadoc&color=blue)](https://maven.monindo.com/com/monindo/protocol/modbus-serial-jserialcomm/0.2.0/javadoc/index.html)
[![SBOM](https://img.shields.io/badge/SBOM-CycloneDX-blue)](https://maven.monindo.com/com/monindo/protocol/modbus-serial-jserialcomm/0.2.0/modbus-serial-jserialcomm-0.2.0-cyclonedx.json)
[![Licence](https://img.shields.io/github/license/monindo/modbus-java-serial)](LICENSE)
[![Java 21](https://img.shields.io/badge/Java-21%2B-orange)](https://openjdk.org/projects/jdk/21/)

An optional adapter that connects the Monindo Modbus client and server to a serial port of the computer, through
jSerialComm. It is part of the [Monindo protocol libraries](#monindo-protocol-libraries).

`com.monindo.protocol:modbus-serial-jserialcomm` · Java 21 or later · AGPL-3.0-only · depends on modbus-java-common
and jSerialComm, which contains native code

**Tested with pseudo terminals, not with serial hardware.**

## Good at

- One class gives the client or the server a serial port, for RTU or ASCII.
- Three ways to switch the direction of a two-wire RS-485 line: by the hardware, by the driver, or by RTS.
- After a failure, the client and the server open a new channel. A closed channel is never used again.
- Failures of the port reach the application as the failures of the client or the server.
- A separate library: only the applications that need a serial port take the native dependency.

## Good to know

- Version 0.x: the API can change before 1.0.
- The tests use pseudo terminals. They check neither speed, parity nor timing.
- jSerialComm runs native code in the Java process. Start Java with `--enable-native-access=ALL-UNNAMED` (class
  path) to permit it.
- Flow control is off.
- A write has no time limit. A driver that does not accept bytes blocks the line until the line is closed.

## Add the dependency

The library is in the Maven repository of Monindo. Add the repository to the `pom.xml` of your project:

```xml
<repositories>
    <repository>
        <id>monindo</id>
        <url>https://maven.monindo.com</url>
    </repository>
</repositories>
```

Then add the dependency:

```xml
<dependency>
    <groupId>com.monindo.protocol</groupId>
    <artifactId>modbus-serial-jserialcomm</artifactId>
    <version>0.2.0</version>
</dependency>
```

With Gradle:

```kotlin
repositories {
    mavenCentral()
    maven("https://maven.monindo.com")
}

dependencies {
    implementation("com.monindo.protocol:modbus-serial-jserialcomm:0.2.0")
}
```

The adapter brings modbus-common and jSerialComm with it. Add modbus-client or modbus-server too.

## Quick start

Add the adapter (see [Add the dependency](#add-the-dependency)) and `com.monindo.protocol:modbus-client` to your
project.

```java
try (ModbusClient client = ModbusClient.serial(() -> JSerialCommChannel.of("/dev/ttyUSB0"),
        SerialMode.RTU, SerialSettings.DEFAULT).anomalyReports(true).build()) {
    client.connect().toCompletableFuture().join();
    RegisterValues values = client.readHoldingRegisters(new UnitId(1), 0, 10).toCompletableFuture().join();
}
```

Continue with [Use a serial port](docs/how-to/use-a-serial-port.md).

## Documentation

| You want to | Read |
|---|---|
| Start from zero | [Read a value over your first serial line](docs/tutorials/first-serial-line.md) |
| Add the adapter and open a port | [Use a serial port](docs/how-to/use-a-serial-port.md) |
| Look up the class, the modes and the limits | [Adapter reference](docs/reference/adapter.md) |
| Check the licence of jSerialComm | [Dependency licences](docs/reference/dependency-licenses.md) |
| See every public class and method | [Javadoc](https://maven.monindo.com/com/monindo/protocol/modbus-serial-jserialcomm/0.2.0/javadoc/index.html) |
| See every page | [Documentation](docs/README.md) |
| See what changed in each version | [Changelog](CHANGELOG.md) |

## Tested with

The adapter 0.1.0 was tested on 2026-12-16 on macOS, with pseudo terminals and with a port that fails on demand. An
earlier run also passed on Linux. No serial hardware was tested.

## Build

To build the library from the sources, you need JDK 21 or later and Maven 3.9 or later. Clone the repositories side
by side, then install them in this order:

```bash
git clone https://github.com/monindo/modbus-java-common.git
git clone https://github.com/monindo/modbus-java-serial.git
cd modbus-java-common && mvn -B install
cd ../modbus-java-serial && mvn -B install
```

To use the adapter, also install modbus-java-client or modbus-java-server, after modbus-java-common.

## Security

A serial line has no authentication and no encryption. A person with access to the wires can read and send frames:
protect the line physically. jSerialComm runs native code in the Java process. Isolate the process, and install the
fixes of jSerialComm. The project does not claim IEC 62443 compliance or certification.

To report a vulnerability, read [SECURITY.md](SECURITY.md). To report a bug or ask for a feature, read
[CONTRIBUTING.md](CONTRIBUTING.md).

## SBOM and signatures

Each release in the Maven repository has an SBOM, in the CycloneDX format. It lists the adapter and its dependencies,
with their versions and licences. Read the
[SBOM of the latest release](https://maven.monindo.com/com/monindo/protocol/modbus-serial-jserialcomm/0.2.0/modbus-serial-jserialcomm-0.2.0-cyclonedx.json).

Monindo signs each file of a release with its release key. The signature of a file is the file with `.asc` added to
its name, in the same folder. The release key:

- User ID: `Monindo <dev@monindo.com>`
- Fingerprint: `9B89 50E0 AE27 1249 B236  D753 7F60 8781 D422 5E28`

To verify the jar of the latest release, download the jar and its signature, get the key from a key server, then
verify the signature:

```bash
URL=https://maven.monindo.com/com/monindo/protocol/modbus-serial-jserialcomm/0.2.0
curl -fsSLO "$URL/modbus-serial-jserialcomm-0.2.0.jar"
curl -fsSLO "$URL/modbus-serial-jserialcomm-0.2.0.jar.asc"
gpg --keyserver hkps://keys.openpgp.org --recv-keys 9B8950E0AE271249B236D7537F608781D4225E28
gpg --verify modbus-serial-jserialcomm-0.2.0.jar.asc modbus-serial-jserialcomm-0.2.0.jar
```

gpg must print `Good signature from "Monindo <dev@monindo.com>"`. If it warns that the key is not certified, make
sure that the fingerprint that it prints is the fingerprint above.

## Monindo protocol libraries

Monindo publishes open-source Java libraries and command-line tools for building and industrial automation protocols.
They share one design: Java 21 or later, no third-party runtime dependency in the core libraries, network writes
refused by a server until the application allows them, and tests against independent third-party implementations.

| Protocol | Shared layer | Client | Server | Command line | Other |
|---|---|---|---|---|---|
| BACnet | [bacnet-java-common](https://github.com/monindo/bacnet-java-common) | [bacnet-java-client](https://github.com/monindo/bacnet-java-client) | [bacnet-java-server](https://github.com/monindo/bacnet-java-server) | [bacnet-cli](https://github.com/monindo/bacnet-cli) (`bacnet`) | |
| EtherNet/IP and CIP | [ethip-java-common](https://github.com/monindo/ethip-java-common) | [ethip-java-client](https://github.com/monindo/ethip-java-client) | [ethip-java-server](https://github.com/monindo/ethip-java-server) | [ethip-cli](https://github.com/monindo/ethip-cli) (`ethip`) | |
| Modbus | [modbus-java-common](https://github.com/monindo/modbus-java-common) | [modbus-java-client](https://github.com/monindo/modbus-java-client) | [modbus-java-server](https://github.com/monindo/modbus-java-server) | [modbus-cli](https://github.com/monindo/modbus-cli) (`modbus`) | [modbus-java-serial](https://github.com/monindo/modbus-java-serial) (serial ports) |
| S7comm | [s7comm-java-common](https://github.com/monindo/s7comm-java-common) | [s7comm-java-client](https://github.com/monindo/s7comm-java-client) | [s7comm-java-server](https://github.com/monindo/s7comm-java-server) | [s7comm-cli](https://github.com/monindo/s7comm-cli) (`s7`) | |

## Licence

AGPL-3.0-only. See [LICENSE](LICENSE) and [NOTICE](NOTICE).

MODBUS is a registered trademark of Schneider Electric USA, Inc., used under licence by the Modbus Organization, Inc.
This project is not affiliated with or endorsed by them.
