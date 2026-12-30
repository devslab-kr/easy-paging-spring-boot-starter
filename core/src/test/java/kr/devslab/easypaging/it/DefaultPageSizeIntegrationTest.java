package kr.devslab.easypaging.it;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.NestedTestConfiguration;
import org.springframework.test.context.NestedTestConfiguration.EnclosingConfiguration;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Page size of a {@code Pageable} endpoint when the request has no {@code ?size=},
 * with and without Spring Boot's Data Web auto-configuration.
 */
@NestedTestConfiguration(EnclosingConfiguration.OVERRIDE)
class DefaultPageSizeIntegrationTest {

    private static void expectSize(MockMvc mockMvc, int size) throws Exception {
        mockMvc.perform(get("/test/auto/users")).andExpect(jsonPath("$.size").value(size));
    }

    @Nested
    @SpringBootTest(classes = TestApplication.class, properties = "easy-paging.default-page-size=7")
    @AutoConfigureMockMvc
    class WithBootDataWeb {
        @Test
        void usesTheProperty(@Autowired MockMvc mockMvc) throws Exception {
            expectSize(mockMvc, 7);
        }
    }

    @Nested
    @SpringBootTest(classes = TestApplication.class, properties = {
            "easy-paging.default-page-size=7",
            "spring.autoconfigure.exclude="
                    + "org.springframework.boot.data.autoconfigure.web.DataWebAutoConfiguration"})
    @AutoConfigureMockMvc
    class WithoutBootDataWeb {
        @Test
        void usesTheProperty(@Autowired MockMvc mockMvc) throws Exception {
            expectSize(mockMvc, 7);
        }
    }

    @Nested
    @SpringBootTest(classes = TestApplication.class, properties = {
            "easy-paging.default-page-size=30",
            "easy-paging.max-page-size=9"})
    @AutoConfigureMockMvc
    @Import(PlainPageableController.class)
    class AboveTheMaximum {
        @Test
        void isLimitedByMaxPageSize(@Autowired MockMvc mockMvc) throws Exception {
            mockMvc.perform(get("/test/plain-pageable")).andExpect(content().string("9"));
        }
    }

    /** No {@code @AutoPaginate}, so nothing but the resolver decides the size. */
    @RestController
    static class PlainPageableController {
        @GetMapping("/test/plain-pageable")
        String size(Pageable pageable) {
            return String.valueOf(pageable.getPageSize());
        }
    }

    @Nested
    @SpringBootTest(classes = TestApplication.class, properties = {
            "easy-paging.default-page-size=7",
            "spring.data.web.pageable.default-page-size=4"})
    @AutoConfigureMockMvc
    class WithSpringProperty {
        @Test
        void theSpringPropertyWins(@Autowired MockMvc mockMvc) throws Exception {
            expectSize(mockMvc, 4);
        }
    }
}
