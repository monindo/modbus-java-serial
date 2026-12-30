package com.monindo.protocol.modbus.serial.jserialcomm;

import com.fazecast.jSerialComm.SerialPort;
import com.monindo.protocol.modbus.serial.SerialChannel;
import com.monindo.protocol.modbus.serial.SerialSettings;
import java.io.IOException;
import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.LockSupport;

/**
 * A serial port of this computer, for the Modbus client and server. Give a supplier of channels to
 * {@code ModbusClient.serial} or {@code ModbusServer.serial}:
 *
 * {@snippet class=JavadocSnippetsTest region=supplier}
 *
 * <p>Creating a channel opens nothing: {@link #open} opens and configures the port. A closed channel cannot be opened
 * again; the client and the server ask the supplier for a new one. {@link #close()} can come from another thread.
 *
 * <h2>Limits</h2>
 * <ul>
 *   <li>Flow control is off.</li>
 *   <li>A write has no time limit: a driver that does not accept bytes blocks the line until the channel closes.</li>
 *   <li>{@link #drain()} waits for the bytes to leave: at most the time that they take at the speed of the line, plus
 *       10 s.</li>
 *   <li>{@link #discardInput()} drops at most 64 KiB on each call: a line that never stops cannot hold it.</li>
 * </ul>
 *
 * <p>jSerialComm loads a native library, so the application accepts that native code with this module.
 */
public final class JSerialCommChannel implements SerialChannel {

    /** The most bytes that one {@link #discardInput} drops. */
    static final int DISCARD_MAX = 64 * 1024;

    /** What a drain can take on top of the time of the bytes on the line. */
    private static final Duration DRAIN_LIMIT = Duration.ofSeconds(10);

    private final String portName;
    private final HalfDuplex halfDuplex;
    private final Port.Source source;
    private final Duration drainLimit;
    private volatile Port port;
    private volatile boolean closed;
    private volatile int readTimeout = -1;
    private volatile long characterNanos;
    /** Bytes written since the last drain. */
    private final AtomicInteger undrained = new AtomicInteger();

    JSerialCommChannel(String portName, HalfDuplex halfDuplex, Port.Source source, Duration drainLimit) {
        this.portName = Objects.requireNonNull(portName, "portName");
        this.halfDuplex = Objects.requireNonNull(halfDuplex, "halfDuplex");
        this.source = source;
        this.drainLimit = drainLimit;
    }

    /**
     * Creates a channel for a port whose line switches its direction by itself, or that is full duplex. It opens
     * nothing.
     *
     * @param portName the system name of the port, such as {@code /dev/ttyUSB0} or {@code COM3}
     * @return a new channel, not open yet
     */
    public static JSerialCommChannel of(String portName) {
        return of(portName, HalfDuplex.AUTOMATIC);
    }

    /**
     * Creates a channel for a two-wire RS-485 line, with the way that its direction switches. It opens nothing.
     *
     * {@snippet class=JavadocSnippetsTest region=half-duplex}
     *
     * @param portName   the system name of the port, such as {@code /dev/ttyUSB0} or {@code COM3}
     * @param halfDuplex how the direction of the line switches
     * @return a new channel, not open yet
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
        characterNanos = settings.characterTime().toNanos();
        undrained.set(0);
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
            undrained.addAndGet(count);
        }
    }

    @Override
    public void drain() throws IOException {
        Port current = opened();
        long end = System.nanoTime() + drainLimit.toNanos() + undrained.get() * characterNanos;
        while (current.awaitingWrite() > 0) {
            if (System.nanoTime() > end) {
                throw new IOException("the output did not drain");
            }
            LockSupport.parkNanos(200_000);
        }
        undrained.set(0);
    }

    @Override
    public void discardInput() throws IOException {
        Port current = opened();
        byte[] sink = new byte[256];
        int dropped = 0;
        for (int left = current.available(); left > 0 && dropped < DISCARD_MAX; left = current.available()) {
            int count = current.read(sink, Math.min(left, sink.length), 0);
            if (count <= 0) {
                return;
            }
            dropped += count;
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
