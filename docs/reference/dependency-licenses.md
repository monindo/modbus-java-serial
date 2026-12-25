# Dependency licences

Reference.

## In the library

The adapter needs the JDK, modbus-common (same licence) and jSerialComm at run time.

| Library | Version | Licence |
|---|---|---|
| jSerialComm | 2.11.4 | Apache License 2.0 (it is offered under Apache-2.0 or LGPL-3.0) |

The adapter jar contains no third-party code. jSerialComm contains native code.

## In tests

These libraries are used to test the library. The library jar does not contain them.

| Library | Version | Licence |
|---|---|---|
| JUnit Jupiter | 6.0.3 | Eclipse Public License 2.0 |
| AssertJ | 3.27.7 | Apache License 2.0 |
| jqwik | 1.9.2 | Eclipse Public License 2.0 |

## In the build

The Maven plugins of the build keep their own licences. Their versions are in `pom.xml`.

## Licence of this library

AGPL-3.0-only. Read [LICENSE](../../LICENSE) and [NOTICE](../../NOTICE).
