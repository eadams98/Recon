package com.discovery.recon;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.fail;

@Disabled("Enable only when testing GitHub Actions failure reporting")
@Tag("ci-probe")
class CiFailureTest {
    @Test
    void intentionalFailureVerifiesCiReportsFailedTests() {
        fail("Intentional CI failure for recon-discovery-service.");
    }
}
