package com.monindo.protocol.modbus.serial.jserialcomm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIOException;

import com.fazecast.jSerialComm.SerialPort;
import com.monindo.protocol.modbus.serial.Parity;
import com.monindo.protocol.modbus.serial.SerialSettings;
import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/** What the channel does when the port fails, with a port that fails on demand. */
@Timeout(30)
class JSerialCommChannelFailureTest {

    private static final SerialSettings SETTINGS = SerialSettings.of(19200, Parity.EVEN);

    private static final class FakePort implements Port {
        boolean configures = true;
        boolean stopsFlowControl = true;
        boolean opens = true;
        boolean switches = true;
        boolean closes = true;
        Runnable whileOpening = () -> { };
        int readResult;
        int writeResult = 2;
        /** How many times the port still reports bytes that wait to go out. */
        int drainPolls;
        int available;
        /** Whether bytes still wait after each read. */
        boolean neverEmpty;
        int reads;
        final List<String> calls = new ArrayList<>();

        @Override
        public boolean configure(int baudRate, int dataBits, int stopBits, int parity, boolean rs485) {
            calls.add("configure " + baudRate + " " + dataBits + " " + stopBits + " " + parity + " " + rs485);
            return configures;
        }

        @Override
        public boolean noFlowControl() {
            return stopsFlowControl;
        }

        @Override
        public boolean open() {
            whileOpening.run();
            return opens;
        }

        @Override
        public int lastError() {
            return 42;
        }

        @Override
        public void readTimeout(int millis) {
            calls.add("timeout " + millis);
        }

        @Override
        public int read(byte[] buffer, int length, int offset) {
            reads++;
            if (!neverEmpty) {
                available = 0;
            }
            return Math.min(readResult, length);
        }

        @Override
        public int write(byte[] data, int length, int offset) {
            calls.add("write " + offset + "+" + length);
            return Math.min(writeResult, length);
        }

        @Override
        public int awaitingWrite() {
            return drainPolls-- > 0 ? 1 : 0;
        }

        @Override
        public int available() {
            return available;
        }

        @Override
        public boolean rts(boolean on) {
            calls.add("rts " + on);
            return switches;
        }

        @Override
        public boolean close() {
            calls.add("close");
            return closes;
        }
    }

    private final FakePort port = new FakePort();

    private JSerialCommChannel channel(HalfDuplex halfDuplex, Duration drainLimit) {
        return new JSerialCommChannel("fake", halfDuplex, name -> port, drainLimit);
    }

    private JSerialCommChannel opened(HalfDuplex halfDuplex) throws IOException {
        JSerialCommChannel channel = channel(halfDuplex, Duration.ofSeconds(1));
        channel.open(SETTINGS);
        return channel;
    }

    @Test
    void theSettingsReachThePort() throws IOException {
        opened(HalfDuplex.DRIVER).close();
        channel(HalfDuplex.AUTOMATIC, Duration.ofSeconds(1)).open(new SerialSettings(9600, 7, Parity.NONE, 2));
        assertThat(port.calls).contains(
                "configure 19200 8 " + SerialPort.ONE_STOP_BIT + " " + SerialPort.EVEN_PARITY + " true",
                "configure 9600 7 " + SerialPort.TWO_STOP_BITS + " " + SerialPort.NO_PARITY + " false");
    }

    @Test
    void aPortThatDoesNotConfigureOrOpenIsAFailureWithTheSystemError() {
        port.configures = false;
        assertThatIOException().isThrownBy(() -> opened(HalfDuplex.AUTOMATIC)).withMessageContaining("error 42");
        port.configures = true;
        port.stopsFlowControl = false;
        assertThatIOException().isThrownBy(() -> opened(HalfDuplex.AUTOMATIC)).withMessageContaining("error 42");
        port.stopsFlowControl = true;
        port.opens = false;
        assertThatIOException().isThrownBy(() -> opened(HalfDuplex.AUTOMATIC)).withMessageContaining("error 42");
    }

    @Test
    void aCloseDuringTheOpenClosesThePort() {
        JSerialCommChannel channel = channel(HalfDuplex.AUTOMATIC, Duration.ofSeconds(1));
        port.whileOpening = () -> {
            try {
                channel.close();
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
        };
        assertThatIOException().isThrownBy(() -> channel.open(SETTINGS)).withMessageContaining("closed");
        assertThat(port.calls).contains("close");
    }

    @Test
    void aReadSetsTheTimeLimitOnceAndReportsAFailure() throws IOException {
        JSerialCommChannel channel = opened(HalfDuplex.AUTOMATIC);
        channel.read(new byte[4], 0, 4, Duration.ofMillis(20));
        channel.read(new byte[4], 0, 4, Duration.ofMillis(20));
        assertThat(port.calls).filteredOn("timeout 20"::equals).hasSize(1);
        port.readResult = -1;
        assertThatIOException().isThrownBy(() -> channel.read(new byte[4], 0, 4, Duration.ofMillis(20)))
                .withMessageContaining("read failed");
    }

    @Test
    void aShortWriteContinuesAndAFailedWriteStops() throws IOException {
        JSerialCommChannel channel = opened(HalfDuplex.AUTOMATIC);
        channel.write(new byte[5]);
        assertThat(port.calls).containsSubsequence("write 0+5", "write 2+3", "write 4+1");
        port.writeResult = 0;
        assertThatIOException().isThrownBy(() -> channel.write(new byte[5])).withMessageContaining("write failed");
    }

    @Test
    void theDrainWaitsAndHasALimit() throws IOException {
        JSerialCommChannel channel = channel(HalfDuplex.AUTOMATIC, Duration.ofMillis(100));
        channel.open(SETTINGS);
        port.drainPolls = 3;
        channel.drain();
        assertThat(port.drainPolls).isNegative();
        port.drainPolls = Integer.MAX_VALUE;
        assertThatIOException().isThrownBy(channel::drain).withMessageContaining("did not drain");
    }

    /** 256 bytes take about 26 s at 110 bit/s: the limit follows the bytes and the speed. */
    @Test
    void theDrainLimitFollowsTheSpeedOfTheLine() throws IOException {
        JSerialCommChannel channel = channel(HalfDuplex.AUTOMATIC, Duration.ofMillis(50));
        channel.open(new SerialSettings(110, 8, Parity.EVEN, 1));
        channel.write(new byte[5]);
        port.drainPolls = Integer.MAX_VALUE;
        for (int millis : new int[] {500, 0}) {
            long start = System.nanoTime();
            if (millis == 0) {
                // The bytes of a drain that ended do not count for the next one.
                port.drainPolls = 0;
                channel.drain();
                port.drainPolls = Integer.MAX_VALUE;
                start = System.nanoTime();
            }
            assertThatIOException().isThrownBy(channel::drain);
            assertThat(Duration.ofNanos(System.nanoTime() - start)).isBetween(Duration.ofMillis(millis + 45),
                    Duration.ofMillis(millis + 450));
        }
    }

    @Test
    void theDiscardEndsAlsoWhenThePortGivesNothing() throws IOException {
        JSerialCommChannel channel = opened(HalfDuplex.AUTOMATIC);
        port.available = 3;
        port.readResult = 3;
        channel.discardInput();
        port.available = 3;
        port.readResult = 0;
        channel.discardInput();
        assertThat(port.available).isZero();
    }

    @Test
    void theDiscardEndsAlsoWhenTheLineNeverStops() throws IOException {
        JSerialCommChannel channel = opened(HalfDuplex.AUTOMATIC);
        port.available = 1000;
        port.readResult = 1000;
        port.neverEmpty = true;
        channel.discardInput();
        // Each read takes 256 bytes at most.
        assertThat(port.reads).isEqualTo(JSerialCommChannel.DISCARD_MAX / 256);
    }

    @Test
    void theDirectionIsSwitchedOnlyWithRts() throws IOException {
        JSerialCommChannel channel = opened(HalfDuplex.RTS);
        channel.transmit(true);
        channel.transmit(false);
        assertThat(port.calls).containsSubsequence("rts false", "rts true", "rts false");
        port.switches = false;
        assertThatIOException().isThrownBy(() -> channel.transmit(true)).withMessageContaining("direction");
        port.calls.clear();
        opened(HalfDuplex.AUTOMATIC).transmit(true);
        assertThat(port.calls).noneMatch(call -> call.startsWith("rts"));
    }

    @Test
    void aPortThatDoesNotCloseIsAFailureOnce() throws IOException {
        JSerialCommChannel channel = opened(HalfDuplex.AUTOMATIC);
        port.closes = false;
        assertThatExceptionOfType(IOException.class).isThrownBy(channel::close).withMessageContaining("close");
        channel.close();
    }
}
