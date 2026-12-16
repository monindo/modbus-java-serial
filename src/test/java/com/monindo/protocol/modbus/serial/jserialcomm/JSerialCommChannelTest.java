package com.monindo.protocol.modbus.serial.jserialcomm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.monindo.protocol.modbus.serial.Parity;
import com.monindo.protocol.modbus.serial.SerialSettings;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Arrays;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.DisabledOnOs;
import org.junit.jupiter.api.condition.OS;

/** The adapter on a pair of pseudo terminals. They do not check line speed, parity or timing. */
@Timeout(60)
@DisabledOnOs(OS.WINDOWS)
class JSerialCommChannelTest {

    private static final Duration SECOND = Duration.ofSeconds(1);

    private static Process relay;
    private static String[] ports;

    @BeforeAll
    static void startPseudoTerminals() throws IOException, URISyntaxException {
        relay = relay();
        String line = new BufferedReader(new InputStreamReader(relay.getInputStream(), StandardCharsets.UTF_8))
                .readLine();
        assumeTrue(line != null, "no pseudo terminals on this system");
        ports = line.split(" ");
    }

    private static Process relay() throws IOException, URISyntaxException {
        Path script = Path.of(JSerialCommChannelTest.class.getResource("/pty_pair.py").toURI());
        return new ProcessBuilder("python3", "-I", script.toString()).redirectError(ProcessBuilder.Redirect.INHERIT)
                .start();
    }

    @AfterAll
    static void stopPseudoTerminals() {
        relay.destroy();
    }

    private static byte[] readFully(JSerialCommChannel channel, int count) throws IOException {
        byte[] buffer = new byte[count];
        int size = 0;
        for (long end = System.nanoTime() + 5_000_000_000L; size < count && System.nanoTime() < end;) {
            size += channel.read(buffer, size, count - size, SECOND);
        }
        return Arrays.copyOf(buffer, size);
    }

    @Test
    void bytesGoBothWays() throws IOException {
        SerialSettings settings = SerialSettings.of(19200, Parity.NONE);
        try (JSerialCommChannel first = JSerialCommChannel.of(ports[0]);
                JSerialCommChannel second = JSerialCommChannel.of(ports[1], HalfDuplex.AUTOMATIC)) {
            first.open(settings);
            second.open(settings);
            // Another test may have left bytes on the line.
            while (second.read(new byte[64], 0, 64, Duration.ofMillis(100)) > 0) {
                second.discardInput();
            }
            byte[] data = new byte[300];
            for (int i = 0; i < data.length; i++) {
                data[i] = (byte) i;
            }
            first.transmit(true);
            first.write(data);
            first.drain();
            first.transmit(false);
            assertThat(readFully(second, data.length)).isEqualTo(data);
            long start = System.nanoTime();
            assertThat(second.read(new byte[8], 0, 8, Duration.ofMillis(150))).isZero();
            assertThat(Duration.ofNanos(System.nanoTime() - start)).isBetween(Duration.ofMillis(100),
                    Duration.ofSeconds(2));
            second.write(new byte[] {1, 2, 3});
            assertThat(first.read(new byte[1], 0, 1, SECOND)).isOne();
            first.discardInput();
            assertThat(first.read(new byte[8], 0, 8, Duration.ofMillis(100))).isZero();
        }
    }

    @Test
    void everySettingAndDirectionModeOpens() throws IOException {
        SerialSettings[] all = {SerialSettings.of(9600, Parity.EVEN), SerialSettings.of(9600, Parity.ODD),
            new SerialSettings(9600, 7, Parity.NONE, 2)};
        for (SerialSettings settings : all) {
            for (HalfDuplex halfDuplex : HalfDuplex.values()) {
                try (JSerialCommChannel channel = JSerialCommChannel.of(ports[0], halfDuplex)) {
                    try {
                        channel.open(settings);
                        channel.transmit(true);
                        channel.write(new byte[] {1});
                        channel.drain();
                        channel.transmit(false);
                    } catch (IOException notOnThisDevice) {
                        // A pseudo terminal has no RTS line and no RS-485 driver.
                        assertThat(halfDuplex).isNotEqualTo(HalfDuplex.AUTOMATIC);
                    }
                }
            }
        }
    }

    @Test
    void aClosedChannelDoesNothingMore() throws IOException {
        JSerialCommChannel channel = JSerialCommChannel.of(ports[0]);
        assertThatExceptionOfType(IOException.class).isThrownBy(channel::drain);
        assertThatExceptionOfType(IOException.class).isThrownBy(channel::discardInput);
        channel.open(SerialSettings.of(19200, Parity.NONE));
        channel.close();
        channel.close();
        assertThatExceptionOfType(IOException.class).isThrownBy(() -> channel.write(new byte[1]));
        assertThatExceptionOfType(IOException.class).isThrownBy(() -> channel.open(SerialSettings.DEFAULT));
    }

    @Test
    void aDeviceThatDisappearsFailsTheChannel() throws Exception {
        Process own = relay();
        String line = new BufferedReader(new InputStreamReader(own.getInputStream(), StandardCharsets.UTF_8))
                .readLine();
        assumeTrue(line != null, "no pseudo terminals on this system");
        try (JSerialCommChannel channel = JSerialCommChannel.of(line.split(" ")[0])) {
            channel.open(SerialSettings.of(19200, Parity.NONE));
            own.destroy();
            own.waitFor();
            assertThatExceptionOfType(IOException.class).isThrownBy(() -> {
                for (int i = 0; i < 200; i++) {
                    channel.write(new byte[64]);
                    channel.drain();
                    channel.read(new byte[64], 0, 64, Duration.ofMillis(10));
                    channel.discardInput();
                }
            });
        } catch (IOException atClose) {
            // The port of a removed device may not close cleanly.
        }
    }

    @Test
    void theDirectionIsReleasedOrTheFailureReported() throws IOException {
        try (JSerialCommChannel channel = JSerialCommChannel.of(ports[0], HalfDuplex.RTS)) {
            channel.open(SerialSettings.of(19200, Parity.NONE));
            for (boolean transmit : new boolean[] {true, false}) {
                try {
                    channel.transmit(transmit);
                } catch (IOException noRtsLine) {
                    assertThat(noRtsLine).hasMessageContaining("direction");
                }
            }
        }
    }

    @Test
    void aReadFromADeviceThatDisappearedFailsOrGivesNothing() throws Exception {
        Process own = relay();
        String line = new BufferedReader(new InputStreamReader(own.getInputStream(), StandardCharsets.UTF_8))
                .readLine();
        assumeTrue(line != null, "no pseudo terminals on this system");
        JSerialCommChannel channel = JSerialCommChannel.of(line.split(" ")[0]);
        channel.open(SerialSettings.of(19200, Parity.NONE));
        own.destroy();
        own.waitFor();
        // The systems differ: the read fails, or it finds nothing. It never gives data and never hangs.
        try {
            assertThat(channel.read(new byte[8], 0, 8, Duration.ofMillis(100))).isZero();
        } catch (IOException removed) {
            assertThat(removed).hasMessageContaining("read failed");
        }
        try {
            channel.close();
        } catch (IOException notCleanly) {
            assertThat(notCleanly).hasMessageContaining("close");
        }
    }

    @Test
    void aFileThatIsNotASerialPortDoesNotOpen() {
        assertThatExceptionOfType(IOException.class)
                .isThrownBy(() -> JSerialCommChannel.of("/dev/null").open(SerialSettings.DEFAULT));
    }

    @Test
    void aChannelFailsCleanly() throws IOException {
        JSerialCommChannel missing = JSerialCommChannel.of("/dev/does-not-exist");
        assertThatExceptionOfType(IOException.class).isThrownBy(() -> missing.open(SerialSettings.DEFAULT));
        assertThatExceptionOfType(IOException.class).isThrownBy(() -> missing.write(new byte[1]));
        assertThatExceptionOfType(IOException.class)
                .isThrownBy(() -> missing.read(new byte[1], 0, 1, SECOND));
        missing.close();
        assertThatExceptionOfType(IOException.class).isThrownBy(() -> missing.open(SerialSettings.DEFAULT));
    }
}
