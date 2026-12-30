package kr.devslab.easypaging.reactive;

import com.github.pagehelper.PageHelper;
import java.util.List;
import java.util.function.Supplier;
import kr.devslab.easypaging.core.PageResponse;
import kr.devslab.easypaging.support.SortConverter;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Scheduler;
import reactor.core.scheduler.Schedulers;

/**
 * Bridge helpers for using PageHelper from reactive (Project Reactor) code.
 *
 * <p>PageHelper relies on {@link ThreadLocal}, which does not propagate across
 * Reactor scheduler hops. The pattern below wraps the entire startPage →
 * mapper-call → clearPage triple inside a single {@link Mono#fromCallable}
 * subscribed on a blocking-IO scheduler, ensuring ThreadLocal consistency.
 *
 * <pre>{@code
 * @GetMapping("/reports")
 * public Mono<PageResponse<Report>> list(Pageable pageable) {
 *     return ReactivePagingSupport.paginate(
 *         pageable,
 *         () -> reportMapper.findAll(),
 *         100,
 *         true);
 * }
 * }</pre>
 *
 * <p>A sort property that fails validation ends the {@code Mono} with a
 * {@link ResponseStatusException} (HTTP 400), as on the {@code @AutoPaginate} path.
 *
 * <p>Loaded only when {@code reactor-core} is on the classpath (see
 * {@link kr.devslab.easypaging.autoconfigure.ReactiveEasyPagingAutoConfiguration}).
 */
public final class ReactivePagingSupport {

    /**
     * Reactor Context key. When it holds {@code true}, the {@code page} field of
     * the response is shifted to 1-based numbering. The reactive starter writes
     * it for every WebFlux request if {@code easy-paging.one-indexed-pages} is on.
     */
    public static final String ONE_INDEXED_PAGES_CONTEXT_KEY = "kr.devslab.easypaging.one-indexed-pages";

    private ReactivePagingSupport() {}

    public static <T> Mono<PageResponse<T>> paginate(Pageable pageable,
                                                      Supplier<List<T>> mapperCall,
                                                      int maxSize,
                                                      boolean count) {
        return paginate(pageable, mapperCall, maxSize, count, Schedulers.boundedElastic());
    }

    public static <T> Mono<PageResponse<T>> paginate(Pageable pageable,
                                                      Supplier<List<T>> mapperCall,
                                                      int maxSize,
                                                      boolean count,
                                                      Scheduler scheduler) {
        return Mono.fromCallable(() -> {
                    // Validate the sort before startPage: a failure after it would leave
                    // the page parked on this pooled thread for the next, unrelated query.
                    String orderBy = toOrderBy(pageable);
                    int pageNum = Math.max(0, pageable.getPageNumber()) + 1;
                    int size = Math.min(Math.max(1, pageable.getPageSize()), maxSize);
                    try {
                        PageHelper.startPage(pageNum, size, count, /* reasonable */ Boolean.TRUE, Boolean.FALSE);
                        if (!orderBy.isEmpty()) {
                            PageHelper.orderBy(orderBy);
                        }
                        List<T> list = mapperCall.get();
                        return PageResponse.from(list, pageable);
                    } finally {
                        PageHelper.clearPage();
                    }
                })
                .subscribeOn(scheduler)
                .transformDeferredContextual((response, context) ->
                        context.getOrDefault(ONE_INDEXED_PAGES_CONTEXT_KEY, false)
                                ? response.map(PageResponse::withOneIndexedPages)
                                : response);
    }

    private static String toOrderBy(Pageable pageable) {
        try {
            return SortConverter.toOrderBy(pageable.getSort());
        } catch (IllegalArgumentException invalidSort) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, invalidSort.getMessage(), invalidSort);
        }
    }
}
