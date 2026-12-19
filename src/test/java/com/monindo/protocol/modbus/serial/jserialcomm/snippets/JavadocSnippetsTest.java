package com.monindo.protocol.modbus.serial.jserialcomm.snippets;

import static org.assertj.core.api.Assertions.assertThat;

import com.monindo.protocol.modbus.serial.SerialChannel;
import com.monindo.protocol.modbus.serial.jserialcomm.HalfDuplex;
import com.monindo.protocol.modbus.serial.jserialcomm.JSerialCommChannel;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;

/**
 * The code examples of the Javadoc. The Javadoc shows the regions between {@code @start} and {@code @end}; the
 * assertions after a region check what its comments say. Creating a channel opens no port, so they run without one.
 */
class JavadocSnippetsTest {

    @Test
    void supplier() {
        // @start region=supplier
        // The client or the server asks for a new channel each time it opens the line.
        Supplier<SerialChannel> line = () -> JSerialCommChannel.of("/dev/ttyUSB0");   // COM3 on Windows
        // @end
        assertThat(line.get()).isNotSameAs(line.get());
    }

    @Test
    void halfDuplex() {
        // @start region=half-duplex
        // A two-wire RS-485 adapter that does not switch the direction itself.
        Supplier<SerialChannel> line = () -> JSerialCommChannel.of("/dev/ttyUSB0", HalfDuplex.DRIVER);
        // @end
        assertThat(line.get()).isInstanceOf(JSerialCommChannel.class);
    }
}
