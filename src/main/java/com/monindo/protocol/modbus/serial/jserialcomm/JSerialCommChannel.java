package com.monindo.protocol.modbus.serial.jserialcomm;

import com.fazecast.jSerialComm.SerialPort;
import com.monindo.protocol.modbus.serial.SerialChannel;
import com.monindo.protocol.modbus.serial.SerialSettings;
import java.io.IOException;
import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.locks.LockSupport;

/**
 * A serial port of this computer. jSerialComm loads a native library: the application accepts that code with this
 * module.
 */
public final class JSerialCommChannel implements SerialChannel {

    private static final Duration DRAIN_LIMIT = Duration.ofSeconds(10);

    private final String portName;
    private final HalfDuplex halfDuplex;
    private final Port.Source source;
    private final Duration drainLimit;
    private volatile Port port;
    private volatile boolean closed;
    private volatile int readTimeout = -1;

    JSerialCommChannel(String portName, HalfDuplex halfDuplex, Port.Source source, Duration drainLimit) {
        this.portName = Objects.requireNonNull(portName, "portName");
        this.halfDuplex = Objects.requireNonNull(halfDuplex, "halfDuplex");
        this.source = source;
        this.drainLimit = drainLimit;
    }

    /**
     * Creates a channel. It opens nothing.
     *
     * @param portName the system name of the port, such as {@code /dev/ttyUSB0} or {@code COM3}
     * @return the channel
     */
    public static JSerialCommChannel of(String portName) {
        return of(portName, HalfDuplex.AUTOMATIC);
    }

    /**
     * Creates a channel for a two-wire line.
     *
     * @param portName   the system name of the port
     * @param halfDuplex how the direction is switched
     * @return the channel
     */
    public static JSerialCommChannel of(String portName, HalfDuplex halfDuplex) {
        return new JSerialCommChannel(portName, halfDuplex, JSerialPort::find, DRAIN_LIMIT);
    }

    @Override
    public void open(SerialSettings settings) throws IOException {
        if (closed) {
            throw new IOException("channel closed");
        }
        Port opened = source.find(portName);
        int parity = switch (settings.parity()) {
            case EVEN -> SerialPort.EVEN_PARITY;
            case ODD -> SerialPort.ODD_PARITY;
            case NONE -> SerialPort.NO_PARITY;
        };
        boolean configured = opened.configure(settings.baudRate(), settings.dataBits(),
                settings.stopBits() == 1 ? SerialPort.ONE_STOP_BIT : SerialPort.TWO_STOP_BITS, parity,
                halfDuplex == HalfDuplex.DRIVER) && opened.noFlowControl();
        if (!configured || !opened.open()) {
            throw new IOException("cannot open the serial port, system error " + opened.lastError());
        }
        readTimeout = -1;
        port = opened;
        if (halfDuplex == HalfDuplex.RTS) {
            opened.rts(false);
        }
        if (closed) {
            opened.close();
            throw new IOException("channel closed");
        }
    }

    @Override
    public int read(byte[] buffer, int offset, int length, Duration timeout) throws IOException {
        Objects.checkFromIndexSize(offset, length, buffer.length);
        Port current = opened();
        int millis = (int) Math.max(1, Math.min(timeout.toMillis(), Integer.MAX_VALUE));
        if (millis != readTimeout) {
            current.readTimeout(millis);
            readTimeout = millis;
        }
        int count = current.read(buffer, length, offset);
        if (count < 0) {
            throw new IOException("serial read failed, system error " + current.lastError());
        }
        return count;
    }

    @Override
    public void write(byte[] data) throws IOException {
        Port current = opened();
        for (int sent = 0; sent < data.length;) {
            int count = current.write(data, data.length - sent, sent);
            if (count <= 0) {
                throw new IOException("serial write failed, system error " + current.lastError());
            }
            sent += count;
        }
    }

    @Override
    public void drain() throws IOException {
        Port current = opened();
        long end = System.nanoTime() + drainLimit.toNanos();
        while (current.awaitingWrite() > 0) {
            if (System.nanoTime() > end) {
                throw new IOException("the output did not drain");
            }
            LockSupport.parkNanos(200_000);
        }
    }

    @Override
    public void discardInput() throws IOException {
        Port current = opened();
        byte[] sink = new byte[256];
        for (int left = current.available(); left > 0; left = current.available()) {
            if (current.read(sink, Math.min(left, sink.length), 0) <= 0) {
                return;
            }
        }
    }

    @Override
    public void transmit(boolean transmit) throws IOException {
        if (halfDuplex == HalfDuplex.RTS && !opened().rts(transmit)) {
            throw new IOException("cannot switch the line direction");
        }
    }

    @Override
    public void close() throws IOException {
        closed = true;
        Port current = port;
        port = null;
        if (current != null && !current.close()) {
            throw new IOException("cannot close the serial port");
        }
    }

    private Port opened() throws IOException {
        Port current = port;
        if (current == null) {
            throw new IOException("channel not open");
        }
        return current;
    }
}
