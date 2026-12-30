package kr.devslab.easypaging.reactive.it;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.web.ReactivePageableHandlerMethodArgumentResolver;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.reactive.config.WebFluxConfigurer;
import org.springframework.web.reactive.result.method.annotation.ArgumentResolverConfigurer;

/**
 * Before the starter registered a {@code Pageable} resolver on this line, WebFlux
 * apps had to bring their own. Those apps must keep the page size they chose.
 */
@SpringBootTest(
        classes = {ReactiveTestApplication.class, ReactiveOwnPageableResolverTest.OwnResolver.class},
        properties = "easy-paging.default-page-size=3")
@AutoConfigureWebTestClient
class ReactiveOwnPageableResolverTest {

    @Autowired private WebTestClient client;

    @Test
    void theResolverOfTheApplicationWins() {
        client.get().uri("/test/events?sort=id").exchange()
                .expectStatus().isOk()
                .expectBody().jsonPath("$.size").isEqualTo(6);
    }

    @Configuration(proxyBeanMethods = false)
    static class OwnResolver {
        @Bean
        WebFluxConfigurer ownPageableConfigurer() {
            return new WebFluxConfigurer() {
                @Override
                public void configureArgumentResolvers(ArgumentResolverConfigurer configurer) {
                    ReactivePageableHandlerMethodArgumentResolver resolver =
                            new ReactivePageableHandlerMethodArgumentResolver();
                    resolver.setFallbackPageable(PageRequest.of(0, 6));
                    configurer.addCustomResolver(resolver);
                }
            };
        }
    }
}
