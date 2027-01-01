package com.email.recon;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.fail;

/** Deliberate CI probe. Delete this class once failure reporting has been verified. */
@Tag("ci-probe")
class CiFailureTest {
    @Test
    void intentionalFailureVerifiesCiReportsFailedTests() {
        fail("Intentional CI failure for recon-email-service. Remove CiFailureTest after verifying GitHub Actions.");
    }
}
