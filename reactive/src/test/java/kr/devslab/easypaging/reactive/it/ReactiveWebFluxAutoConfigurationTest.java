package kr.devslab.easypaging.reactive.it;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import kr.devslab.easypaging.autoconfigure.EasyPagingAutoConfiguration;
import kr.devslab.easypaging.reactive.autoconfigure.ReactiveEasyPagingWebFluxAutoConfiguration;
import kr.devslab.easypaging.webflux.ReactiveKeysetRequestArgumentResolver;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.FilteredClassLoader;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.test.context.runner.ReactiveWebApplicationContextRunner;
import org.springframework.web.reactive.config.WebFluxConfigurer;

/** Apps that add the reactive artifact without a full WebFlux + Jackson stack still start. */
class ReactiveWebFluxAutoConfigurationTest {

    private static final AutoConfigurations CONFIGURATIONS = AutoConfigurations.of(
            EasyPagingAutoConfiguration.class, ReactiveEasyPagingWebFluxAutoConfiguration.class);

    @Test
    void backsOffWithoutSpringWebFlux() {
        new ApplicationContextRunner()
                .withConfiguration(CONFIGURATIONS)
                .withClassLoader(new FilteredClassLoader("org.springframework.web.reactive"))
                .run(context -> assertThat(context)
                        .hasNotFailed()
                        .doesNotHaveBean(ReactiveKeysetRequestArgumentResolver.class));
    }

    @Test
    void registersPageableSupportWithoutCursorCodec() {
        new ReactiveWebApplicationContextRunner()
                .withConfiguration(CONFIGURATIONS)
                .withClassLoader(new FilteredClassLoader(ObjectMapper.class))
                .run(context -> assertThat(context)
                        .hasNotFailed()
                        .hasSingleBean(WebFluxConfigurer.class)
                        .doesNotHaveBean(ReactiveKeysetRequestArgumentResolver.class));
    }
}
