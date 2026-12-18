package com.akilligezi.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Spring yalnızca kök dizinde index.html'i otomatik sunar; panel klasörü için yönlendirme gerekir. */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addViewController("/panel").setViewName("redirect:/panel/");
        registry.addViewController("/panel/").setViewName("forward:/panel/index.html");
    }
}
