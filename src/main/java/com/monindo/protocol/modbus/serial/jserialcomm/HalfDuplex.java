package com.monindo.protocol.modbus.serial.jserialcomm;

/**
 * How the direction of a two-wire RS-485 line switches between send and receive. Prefer hardware that switches by
 * itself: it is the fastest and the most reliable way.
 */
public enum HalfDuplex {

    /** The adapter switches by itself, or the line is full duplex (RS-232, four-wire RS-485). The default. */
    AUTOMATIC,

    /** The driver of the operating system switches, where it can. */
    DRIVER,

    /**
     * This channel sets RTS while it sends. The switching time depends on the operating system and the load of the
     * computer: a slow switch can cut the start of an answer.
     */
    RTS
}
