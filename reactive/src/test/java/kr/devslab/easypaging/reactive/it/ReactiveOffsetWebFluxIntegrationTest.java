package kr.devslab.easypaging.reactive.it;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.test.web.reactive.server.WebTestClient;

/** The {@code easy-paging.*} page settings on a WebFlux + R2DBC offset endpoint (10 rows). */
@SpringBootTest(classes = ReactiveTestApplication.class, properties = {
        "easy-paging.default-page-size=3",
        "easy-paging.max-page-size=4",
        "easy-paging.one-indexed-pages=true"})
@AutoConfigureWebTestClient
class ReactiveOffsetWebFluxIntegrationTest {

    @Autowired private WebTestClient client;

    @Test
    void defaultSizeAndFirstPage() {
        get("sort=id").jsonPath("$.size").isEqualTo(3)
                .jsonPath("$.page").isEqualTo(1)
                .jsonPath("$.content[0].id").isEqualTo(1);
    }

    @Test
    void sizeIsLimitedByMaxPageSize() {
        get("size=2000").jsonPath("$.size").isEqualTo(4)
                .jsonPath("$.content.length()").isEqualTo(4);
    }

    @Test
    void pagesAreOneIndexedInRequestAndResponse() {
        get("page=1&size=4&sort=id").jsonPath("$.content[0].id").isEqualTo(1)
                .jsonPath("$.page").isEqualTo(1)
                .jsonPath("$.first").isEqualTo(true);
        get("page=2&size=4&sort=id").jsonPath("$.content[0].id").isEqualTo(5)
                .jsonPath("$.page").isEqualTo(2);
    }

    private WebTestClient.BodyContentSpec get(String query) {
        return client.get().uri("/test/events?" + query).exchange()
                .expectStatus().isOk()
                .expectBody();
    }
}
