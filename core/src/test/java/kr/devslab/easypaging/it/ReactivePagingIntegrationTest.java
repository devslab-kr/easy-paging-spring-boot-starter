package kr.devslab.easypaging.it;

import reactor.core.scheduler.Schedulers;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.data.domain.Sort;
import com.github.pagehelper.PageHelper;
import static org.assertj.core.api.Assertions.assertThat;

import kr.devslab.easypaging.reactive.ReactivePagingSupport;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import reactor.test.StepVerifier;

@SpringBootTest(classes = TestApplication.class)
class ReactivePagingIntegrationTest {

    @Autowired
    private TestUserMapper mapper;

    @Test
    void paginateOverReactor() {
        StepVerifier.create(ReactivePagingSupport.paginate(
                        PageRequest.of(0, 5),
                        mapper::findAll,
                        50,
                        true))
                .assertNext(response -> {
                    assertThat(response.content()).hasSize(5);
                    assertThat(response.totalElements()).isEqualTo(12);
                    assertThat(response.totalPages()).isEqualTo(3);
                    assertThat(response.first()).isTrue();
                })
                .verifyComplete();
    }

    @Test
    void paginateHonorsMaxSize() {
        StepVerifier.create(ReactivePagingSupport.paginate(
                        PageRequest.of(0, 9999),  // caller asks for a huge page
                        mapper::findAll,
                        7,                          // but we cap at 7
                        true))
                .assertNext(response -> assertThat(response.size()).isEqualTo(7))
                .verifyComplete();
    }

    @Test
    void invalidSortIsBadRequestAndLeavesNoPageOnTheThread() {
        // immediate() runs on this thread, so its PageHelper state can be inspected.
        StepVerifier.create(ReactivePagingSupport.paginate(
                        PageRequest.of(0, 5, Sort.by("a-b")),
                        mapper::findAll,
                        50,
                        true,
                        Schedulers.immediate()))
                .expectErrorSatisfies(error -> assertThat(error)
                        .isInstanceOfSatisfying(ResponseStatusException.class, e ->
                                assertThat(e.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST)))
                .verify();

        try {
            assertThat(mapper.findAll()).hasSize(12);   // an unrelated query is not paginated
        } finally {
            PageHelper.clearPage();
        }
    }

    @Test
    void pageNumberIsOneBasedWhenTheContextAsksForIt() {
        StepVerifier.create(ReactivePagingSupport.paginate(PageRequest.of(1, 5), mapper::findAll, 50, true)
                        .contextWrite(c -> c.put(ReactivePagingSupport.ONE_INDEXED_PAGES_CONTEXT_KEY, true)))
                .assertNext(response -> assertThat(response.page()).isEqualTo(2))
                .verifyComplete();
    }
}
