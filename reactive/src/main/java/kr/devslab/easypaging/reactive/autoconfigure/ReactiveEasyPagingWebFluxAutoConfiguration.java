package kr.devslab.easypaging.reactive.autoconfigure;

import kr.devslab.easypaging.autoconfigure.EasyPagingAutoConfiguration;
import kr.devslab.easypaging.autoconfigure.EasyPagingProperties;
import kr.devslab.easypaging.core.CursorCodec;
import kr.devslab.easypaging.reactive.ReactivePagingSupport;
import kr.devslab.easypaging.webflux.ReactiveKeysetRequestArgumentResolver;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigureAfter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.web.ReactivePageableHandlerMethodArgumentResolver;
import org.springframework.data.web.ReactiveSortHandlerMethodArgumentResolver;
import org.springframework.web.reactive.config.WebFluxConfigurer;
import org.springframework.web.reactive.result.method.annotation.ArgumentResolverConfigurer;
import org.springframework.web.server.WebFilter;

/**
 * WebFlux-side configuration. Registers two families of argument resolvers:
 *
 * <ol>
 *   <li>Spring Data Web's {@link ReactivePageableHandlerMethodArgumentResolver}
 *       and {@link ReactiveSortHandlerMethodArgumentResolver}, so reactive
 *       controllers can declare {@code Pageable} / {@code Sort} parameters
 *       without manual wiring. Spring Boot never auto-configured these for
 *       WebFlux (the SB3 {@code SpringDataWebAutoConfiguration} was
 *       servlet-only); registering them here means consumers no longer need
 *       their own {@code WebFluxConfigurer} bean to get pagination on
 *       reactive endpoints.</li>
 *   <li>The starter's own {@link ReactiveKeysetRequestArgumentResolver} for
 *       {@code @KeysetPaginate} handler methods that declare a
 *       {@link kr.devslab.easypaging.core.KeysetRequest} parameter.</li>
 * </ol>
 *
 * <p>The {@code Pageable} resolver follows {@code easy-paging.default-page-size},
 * {@code max-page-size} and {@code one-indexed-pages}.
 *
 * <p>Activates only in a reactive web application with spring-webflux on the
 * classpath. Servlet apps that use this artifact just for R2DBC stay untouched.
 */
@AutoConfiguration
@AutoConfigureAfter(EasyPagingAutoConfiguration.class)
@ConditionalOnClass(WebFluxConfigurer.class)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.REACTIVE)
@ConditionalOnProperty(prefix = "easy-paging", name = "enabled", havingValue = "true", matchIfMissing = true)
public class ReactiveEasyPagingWebFluxAutoConfiguration {

    @Bean
    @ConditionalOnBean(CursorCodec.class)
    public ReactiveKeysetRequestArgumentResolver easyPagingReactiveKeysetRequestArgumentResolver(
            CursorCodec codec, EasyPagingProperties properties) {
        return new ReactiveKeysetRequestArgumentResolver(codec, properties);
    }

    @Bean
    public WebFluxConfigurer easyPagingReactiveWebFluxConfigurer(
            ObjectProvider<ReactiveKeysetRequestArgumentResolver> keysetResolver,
            EasyPagingProperties properties) {
        return new WebFluxConfigurer() {
            @Override
            public void configureArgumentResolvers(ArgumentResolverConfigurer configurer) {
                // Sort before Pageable — Pageable's parsing delegates to Sort.
                ReactiveSortHandlerMethodArgumentResolver sortResolver =
                        new ReactiveSortHandlerMethodArgumentResolver();
                configurer.addCustomResolver(sortResolver);
                configurer.addCustomResolver(pageableResolver(sortResolver, properties));
                keysetResolver.ifAvailable(configurer::addCustomResolver);
            }
        };
    }

    /**
     * Response half of {@code easy-paging.one-indexed-pages}: tells the static
     * paging helpers, through the Reactor Context, to number pages from 1.
     */
    @Bean
    @ConditionalOnProperty(prefix = "easy-paging", name = "one-indexed-pages", havingValue = "true")
    public WebFilter easyPagingOneIndexedPagesWebFilter() {
        return (exchange, chain) -> chain.filter(exchange)
                .contextWrite(context ->
                        context.put(ReactivePagingSupport.ONE_INDEXED_PAGES_CONTEXT_KEY, true));
    }

    private static ReactivePageableHandlerMethodArgumentResolver pageableResolver(
            ReactiveSortHandlerMethodArgumentResolver sortResolver, EasyPagingProperties properties) {
        ReactivePageableHandlerMethodArgumentResolver resolver =
                new ReactivePageableHandlerMethodArgumentResolver(sortResolver);
        int maxSize = properties.getMaxPageSize();
        int defaultSize = Math.min(properties.getDefaultPageSize(), maxSize);
        resolver.setMaxPageSize(maxSize);
        resolver.setOneIndexedParameters(properties.isOneIndexedPages());
        if (defaultSize > 0) {
            resolver.setFallbackPageable(PageRequest.of(0, defaultSize));
        }
        return resolver;
    }
}
