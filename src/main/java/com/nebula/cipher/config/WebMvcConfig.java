package com.nebula.cipher.config;

import org.springframework.context.annotation.*;
import org.springframework.web.servlet.config.annotation.*;
import org.thymeleaf.extras.springsecurity6.dialect.SpringSecurityDialect;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.spring6.templateresolver.SpringResourceTemplateResolver;
import org.thymeleaf.spring6.view.ThymeleafViewResolver;
import org.thymeleaf.templatemode.TemplateMode;

/**
 * Configuration Spring MVC : DispatcherServlet, Thymeleaf, ressources statiques.
 * Sans Spring Boot — tout est explicite.
 */
@Configuration
@EnableWebMvc
@ComponentScan(basePackages = "com.nebula.cipher.controller")
public class WebMvcConfig implements WebMvcConfigurer {

    // -------------------------------------------------------
    // Résoluteur de templates Thymeleaf
    // -------------------------------------------------------
    @Bean
    public SpringResourceTemplateResolver templateResolver() {
        SpringResourceTemplateResolver resolver =
                new SpringResourceTemplateResolver();
        resolver.setPrefix("/WEB-INF/views/");
        resolver.setSuffix(".html");
        resolver.setTemplateMode(TemplateMode.HTML);
        resolver.setCharacterEncoding("UTF-8");
        resolver.setCacheable(false); // false en dev
        return resolver;
    }

    // -------------------------------------------------------
    // Moteur de templates Thymeleaf + dialecte Spring Security
    // -------------------------------------------------------
    @Bean
    public SpringTemplateEngine templateEngine() {
        SpringTemplateEngine engine = new SpringTemplateEngine();
        engine.setTemplateResolver(templateResolver());
        engine.setEnableSpringELCompiler(true);
        // Ajouter le dialecte Spring Security (th:sec:...)
        engine.addDialect(new SpringSecurityDialect());
        return engine;
    }

    // -------------------------------------------------------
    // Résolveur de vues Thymeleaf
    // -------------------------------------------------------
    @Bean
    public ThymeleafViewResolver viewResolver() {
        ThymeleafViewResolver vr = new ThymeleafViewResolver();
        vr.setTemplateEngine(templateEngine());
        vr.setCharacterEncoding("UTF-8");
        vr.setOrder(1);
        return vr;
    }

    // -------------------------------------------------------
    // Ressources statiques (CSS, JS, images)
    // -------------------------------------------------------
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/resources/**")
                .addResourceLocations("/WEB-INF/resources/");
    }

    // -------------------------------------------------------
    // Rediriger "/" vers le contrôleur (pas de fichier statique)
    // -------------------------------------------------------
    @Override
    public void configureDefaultServletHandling(
            DefaultServletHandlerConfigurer configurer) {
        configurer.enable();
    }
}
