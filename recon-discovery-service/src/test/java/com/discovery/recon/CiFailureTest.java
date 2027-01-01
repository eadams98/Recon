package com.discovery.recon;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.fail;

/** Deliberate CI probe. Delete this class once failure reporting has been verified. */
@Tag("ci-probe")
class CiFailureTest {
    @Test
    void intentionalFailureVerifiesCiReportsFailedTests() {
        fail("Intentional CI failure for recon-discovery-service. Remove CiFailureTest after verifying GitHub Actions.");
    }
}
