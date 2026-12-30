package kr.devslab.easypaging.autoconfigure;

import java.util.List;
import kr.devslab.easypaging.core.CursorCodec;
import kr.devslab.easypaging.support.KeysetRequestArgumentResolver;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigureAfter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Servlet-MVC side configuration: registers the
 * {@link KeysetRequestArgumentResolver} that injects
 * {@link kr.devslab.easypaging.core.KeysetRequest} into controller methods.
 *
 * <p>Activated only when this is a Servlet web application AND a
 * {@link CursorCodec} bean is already in the context (which the main
 * {@link EasyPagingAutoConfiguration} provides when Jackson is present).
 */
@AutoConfiguration(after = EasyPagingAutoConfiguration.class)
@AutoConfigureAfter(EasyPagingAutoConfiguration.class)
@ConditionalOnClass(WebMvcConfigurer.class)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnBean(CursorCodec.class)
@ConditionalOnProperty(prefix = "easy-paging", name = "enabled", havingValue = "true", matchIfMissing = true)
public class EasyPagingWebMvcConfiguration {

    /** The fallback of Spring Data Web, and of Boot's customizer when nothing is configured. */
    private static final Pageable SPRING_DEFAULT_FALLBACK = PageRequest.of(0, 20);

    @Bean
    public WebMvcConfigurer easyPagingWebMvcConfigurer(CursorCodec codec, EasyPagingProperties properties) {
        return new WebMvcConfigurer() {
            @Override
            public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
                resolvers.add(new KeysetRequestArgumentResolver(codec, properties));
            }
        };
    }

    /**
     * Applies {@code easy-paging.default-page-size} to the {@code Pageable}
     * resolver that Spring Boot registers.
     *
     * <p>A {@code PageableHandlerMethodArgumentResolverCustomizer} bean would be
     * simpler, but Spring Boot 3 drops its own customizer, and with it every
     * {@code spring.data.web.pageable.*} setting, as soon as another one exists.
     * A post-processor also sees the resolver after all customizers ran.
     */
    @Bean
    static BeanPostProcessor easyPagingDefaultPageSizePostProcessor(
            ObjectProvider<EasyPagingProperties> properties) {
        return new BeanPostProcessor() {
            @Override
            public Object postProcessAfterInitialization(Object bean, String beanName) {
                if (bean instanceof PageableHandlerMethodArgumentResolver resolver) {
                    properties.ifAvailable(p -> applyDefaultPageSize(resolver, p));
                }
                return bean;
            }
        };
    }

    private static void applyDefaultPageSize(PageableHandlerMethodArgumentResolver resolver,
                                             EasyPagingProperties properties) {
        // A fallback chosen by the application (its own customizer, or
        // spring.data.web.pageable.default-page-size) stays in charge.
        int defaultSize = Math.min(properties.getDefaultPageSize(), properties.getMaxPageSize());
        if (defaultSize > 0 && resolver.isFallbackPageable(SPRING_DEFAULT_FALLBACK)) {
            resolver.setFallbackPageable(PageRequest.of(0, defaultSize));
        }
    }
}
