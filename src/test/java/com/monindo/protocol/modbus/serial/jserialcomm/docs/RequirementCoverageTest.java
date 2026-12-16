package com.monindo.protocol.modbus.serial.jserialcomm.docs;

import com.monindo.protocol.modbus.kb.RequirementChecks;
import java.io.IOException;
import org.junit.jupiter.api.Test;

/** The security requirement list agrees with the tests. No test of the adapter carries an identifier yet. */
class RequirementCoverageTest {

    @Test
    void securityIdentifiersExistAndVerifiedOnesHaveATest() throws IOException {
        RequirementChecks.securityIdentifiersAgree();
    }
}
