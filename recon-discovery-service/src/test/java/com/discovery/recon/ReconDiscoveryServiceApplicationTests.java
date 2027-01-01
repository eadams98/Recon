package com.discovery.recon;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.cloud.netflix.eureka.EurekaClientConfigBean;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import com.fasterxml.jackson.databind.JsonNode;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "logging.file.name=target/discovery-test.log")
class ReconDiscoveryServiceApplicationTests {

    @Autowired TestRestTemplate http;
    @Autowired EurekaClientConfigBean client;

    @Test
    void standaloneRegistryDoesNotRegisterOrFetchFromPeers() {
        assertThat(client.shouldRegisterWithEureka()).isFalse();
        assertThat(client.shouldFetchRegistry()).isFalse();
    }

    @Test
    void registryAcceptsQueriesBeforeAnyServicesRegister() {
        ResponseEntity<JsonNode> response = http.getForEntity("/eureka/apps", JsonNode.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode applications = response.getBody().at("/applications/application");
        assertThat(applications.isArray()).isTrue();
        assertThat(applications.size()).isZero();
    }

    @Test
    void unknownServiceReturnsNotFound() {
        assertThat(http.getForEntity("/eureka/apps/UNKNOWN-SERVICE", String.class).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void healthEndpointReportsUp() {
        ResponseEntity<JsonNode> response = http.getForEntity("/actuator/health", JsonNode.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().path("status").asText()).isEqualTo("UP");
    }

}
