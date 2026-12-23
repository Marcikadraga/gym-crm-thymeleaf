package com.gym.frontend;

import org.springframework.context.annotation.*;
import org.springframework.web.client.RestClient;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.spring6.view.ThymeleafViewResolver;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

@Configuration
@EnableWebMvc
@ComponentScan
public class WebConfig {
    @Bean
    RestClient api() {
        var factory = new org.springframework.http.client.JdkClientHttpRequestFactory();
        factory.setReadTimeout(java.time.Duration.ofSeconds(12));
        return RestClient.builder().requestFactory(factory)
                .baseUrl(System.getProperty("gym.api", "http://127.0.0.1:8080/api")).build();
    }

    @Bean
    ThymeleafViewResolver templates() {
        var resources = new ClassLoaderTemplateResolver();
        resources.setPrefix("templates/");
        resources.setSuffix(".html");
        resources.setCharacterEncoding("UTF-8");
        var engine = new SpringTemplateEngine();
        engine.setTemplateResolver(resources);
        var views = new ThymeleafViewResolver();
        views.setTemplateEngine(engine);
        views.setCharacterEncoding("UTF-8");
        return views;
    }
}