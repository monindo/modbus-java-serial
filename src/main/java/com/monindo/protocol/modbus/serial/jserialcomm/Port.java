package com.monindo.protocol.modbus.serial.jserialcomm;

import java.io.IOException;

/**
 * What the channel needs of a serial port. It exists so that the tests can give the failures that no pseudo terminal
 * produces. {@link JSerialPort} is the only implementation that the library uses.
 */
interface Port {

    /** Finds a port by its system name. It opens nothing. */
    interface Source {
        Port find(String name) throws IOException;
    }

    /** Sets the line, with the constants of jSerialComm. */
    boolean configure(int baudRate, int dataBits, int stopBits, int parity, boolean rs485);

    boolean noFlowControl();

    boolean open();

    int lastError();

    void readTimeout(int millis);

    int read(byte[] buffer, int length, int offset);

    int write(byte[] data, int length, int offset);

    int awaitingWrite();

    int available();

    boolean rts(boolean on);

    boolean close();
}
