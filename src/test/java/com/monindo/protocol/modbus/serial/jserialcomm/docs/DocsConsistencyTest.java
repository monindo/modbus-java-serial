package com.monindo.protocol.modbus.serial.jserialcomm.docs;

import com.monindo.protocol.modbus.docs.DocChecks;
import java.io.IOException;
import java.net.URISyntaxException;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Documentation consistency of modbus-serial-jserialcomm (see DocChecks in the modbus-common test-jar). */
class DocsConsistencyTest {

    static final List<String> MANDATORY = List.of(
            "README.md",
            "AGENTS.md",
            "NOTICE",
            "LICENSE",
            "docs/README.md",
            "internal/README.md",
            "docs/modbus/dependency-licenses.md",
            "internal/modbus/knowledge-base-consumption.md",
            "internal/security/SECURITY_REQUIREMENTS.md",
            "internal/security/THREAT_MODEL.md",
            "internal/security/SECURITY_TEST_RESULTS.md",
            "docs/modbus/adapter-reference.md",
            "docs/modbus/use-a-serial-port.md");

    @Test
    void mandatoryDocumentsExistAndAreIndexed() throws IOException {
        DocChecks.mandatoryDocumentsExistAndAreIndexed(MANDATORY);
    }

    @Test
    void linksAndPathsResolve() throws IOException {
        DocChecks.linksAndPathsResolve();
    }

    @Test
    void securityStatusesAreKnown() throws IOException {
        DocChecks.securityStatusesAreKnown(List.of("internal/security/SECURITY_REQUIREMENTS.md"));
    }

    @Test
    void publicDocumentsStayPublic() throws IOException {
        DocChecks.publicDocumentsStayPublic();
    }

    @Test
    void changelogIsCurrent() throws IOException {
        DocChecks.changelogIsCurrent();
    }

    @Test
    void javadocSnippetsAreTested() throws IOException {
        DocChecks.javadocSnippetsAreTested();
    }

    @Test
    void javadocLinkToCommonIsCurrent() throws IOException, URISyntaxException {
        DocChecks.javadocLinkToCommonIsCurrent();
    }
}
