package com.monindo.protocol.modbus.serial.jserialcomm;

/** How the direction of a two-wire RS-485 line is switched. */
public enum HalfDuplex {

    /** The hardware switches, or the line is full duplex. */
    AUTOMATIC,

    /** The driver of the operating system switches, where it can. */
    DRIVER,

    /** This channel sets RTS while it sends. The switching time depends on the system. */
    RTS
}
