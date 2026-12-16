package com.monindo.protocol.modbus.serial.jserialcomm;

import com.fazecast.jSerialComm.SerialPort;
import com.fazecast.jSerialComm.SerialPortInvalidPortException;
import java.io.IOException;

/** A jSerialComm port. It only passes the calls on: the decisions are in {@link JSerialCommChannel}. */
final class JSerialPort implements Port {

    private final SerialPort port;

    private JSerialPort(SerialPort port) {
        this.port = port;
    }

    static Port find(String name) throws IOException {
        try {
            return new JSerialPort(SerialPort.getCommPort(name));
        } catch (SerialPortInvalidPortException e) {
            throw new IOException("no such serial port", e);
        }
    }

    @Override
    public boolean configure(int baudRate, int dataBits, int stopBits, int parity, boolean rs485) {
        return port.setComPortParameters(baudRate, dataBits, stopBits, parity, rs485);
    }

    @Override
    public boolean noFlowControl() {
        return port.setFlowControl(SerialPort.FLOW_CONTROL_DISABLED);
    }

    @Override
    public boolean open() {
        return port.openPort();
    }

    @Override
    public int lastError() {
        return port.getLastErrorCode();
    }

    @Override
    public void readTimeout(int millis) {
        port.setComPortTimeouts(SerialPort.TIMEOUT_READ_SEMI_BLOCKING, millis, 0);
    }

    @Override
    public int read(byte[] buffer, int length, int offset) {
        return port.readBytes(buffer, length, offset);
    }

    @Override
    public int write(byte[] data, int length, int offset) {
        return port.writeBytes(data, length, offset);
    }

    @Override
    public int awaitingWrite() {
        return port.bytesAwaitingWrite();
    }

    @Override
    public int available() {
        return port.bytesAvailable();
    }

    @Override
    public boolean rts(boolean on) {
        return on ? port.setRTS() : port.clearRTS();
    }

    @Override
    public boolean close() {
        return port.closePort();
    }
}
