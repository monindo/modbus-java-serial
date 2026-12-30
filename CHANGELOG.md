# Changelog

The changes in each released version of this library, the most recent first. Each version also has a release page on
GitHub, with how to get the files and how to verify them.

## 0.2.2 - 2026-12-30

- Security: one `discardInput()` of `JSerialCommChannel` now drops at most 64 KiB. Before, a line that did not stop could
  hold the caller.
- The adapter now brings modbus-common 0.2.2. Its
  [release notes](https://github.com/monindo/modbus-java-common/releases/tag/v0.2.2) give the changes.
- Documentation: the reference page of the adapter gives the limit.

## 0.2.1 - 2026-12-27

- The code of the adapter did not change since 0.2.0.
- The adapter now brings modbus-common 0.2.1, which corrects how an RTU slave reads a line with several slaves. Its
  [release notes](https://github.com/monindo/modbus-java-common/releases/tag/v0.2.1) give the changes.

## 0.2.0 - 2026-12-25

- Correction: after a write, `drain()` waits for the bytes to leave. Its limit is now the time of the bytes on the line
  plus 10 seconds. Before, it was 10 seconds, which is too short for a long frame on a slow line.
- The adapter now brings modbus-common 0.2.0, which permits 110 bit/s. Its
  [release notes](https://github.com/monindo/modbus-java-common/releases/tag/v0.2.0) give the changes.
- Documentation: the pages have a new structure and new addresses. There is a new tutorial for macOS and Linux.

## 0.1.3 - 2026-12-22

- No change to the code of the adapter.
- The adapter depends on modbus-common 0.1.3 now. jSerialComm stays at 2.11.4.
- The adapter is now published in the Maven repository https://maven.monindo.com. Add this repository to your build.
- Links in the API documentation to the types of modbus-common go to https://maven.monindo.com.
- The README links to the API documentation and the SBOM, and tells how to verify a file.

## 0.1.2 - 2026-12-19

- No change to the behaviour of the adapter. Only the documentation comments of its code changed.
- The adapter depends on modbus-common 0.1.2 now. jSerialComm stays at 2.11.4.
- API documentation: `JSerialCommChannel` tells how to give a port to the client or the server. It gives the limits of
  a channel: no flow control, no time limit on a write, and at most 10 s to drain.
- API documentation: the module page gives the Java option that permits the native code of jSerialComm. From Java 24,
  the JVM warns without it.
- API documentation: the examples compile with the tests. Links to the types of modbus-common go to javadoc.io. The
  footer names the AGPL licence.
- The examples of the README and of the guide "Use a serial port" turn on the anomaly reports of the client.
- Security: GitHub no longer builds the files for Maven Central and no longer records their build provenance. The
  repository has no GitHub workflow now.
- A new `CHANGELOG.md` lists the changes of each version. The README links to it.
- Build: `mvn -B verify` now also makes the API documentation. A missing or broken documentation comment fails the
  build.

## 0.1.1 - 2026-12-16

- No change to the code or the tests. The adapter behaves as in 0.1.0.
- Maven Central has the adapter. Add `com.monindo.protocol:modbus-serial-jserialcomm:0.1.1` to your build, with
  modbus-client or modbus-server. The adapter brings modbus-common and jSerialComm with it.
- The POM gives the project page and the developer, as Maven Central requires.
- The README shows the dependency for Maven and for Gradle. The quick start uses this dependency, not a local build.
- A GitHub workflow builds and tests the release tag on Java 21, and makes the files for Maven Central. GitHub records
  the build provenance of each jar.

## 0.1.0 - 2026-12-16

- First public release.
- A serial channel on a serial port of the computer, for RTU and ASCII.
