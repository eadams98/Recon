package com.gateway.recon.configs;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.gateway.handler.RoutePredicateHandlerMapping;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.test.context.ActiveProfiles;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.cloud.gateway.support.ServerWebExchangeUtils.GATEWAY_ROUTE_ATTR;

@SpringBootTest
@ActiveProfiles("test")
class RouteLocatorConfigTest {

    @Autowired
    private RouteLocator routeLocator;

    @Autowired
    private RoutePredicateHandlerMapping handlerMapping;

    @ParameterizedTest
    @CsvSource({
            "/api/recon/core/user/test/flaky/123, recon-core-ms-retry",
            "/api/recon/core/user/test/flaky-other, recon-core-ms",
            "/api/recon/core/user/profile, recon-core-ms"
    })
    void selectsRetryOnlyForFlakyEndpoint(String path, String expectedRoute) {
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get(path));
        handlerMapping.getHandler(exchange).block(Duration.ofSeconds(2));

        Route route = exchange.getRequiredAttribute(GATEWAY_ROUTE_ATTR);
        assertThat(route.getId()).isEqualTo(expectedRoute);
        assertThat(route.getUri().toString()).isEqualTo("lb://USER-SERVICE");
    }

    @Test
    void doesNotRouteSimilarPrefixesToCore() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/recon/core-other/user"));
        assertThat(handlerMapping.getHandler(exchange).block(Duration.ofSeconds(2))).isNull();
    }

    @Test
    void definesReconCoreRoutes() {
        List<Route> routes = routeLocator.getRoutes().collectList().block();

        assertThat(routes)
                .extracting(Route::getId)
                .contains("recon-core-ms", "recon-core-ms-retry");
    }

    @Test
    void reconCoreRouteTargetsUserService() {
        List<Route> routes = routeLocator.getRoutes().collectList().block();

        Route reconCoreRoute = routes.stream()
                .filter(route -> "recon-core-ms".equals(route.getId()))
                .findFirst()
                .orElseThrow();

        assertThat(reconCoreRoute.getUri().toString()).isEqualTo("lb://USER-SERVICE");
    }
}
