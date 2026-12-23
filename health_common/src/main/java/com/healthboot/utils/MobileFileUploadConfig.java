package com.healthboot.utils;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;


@Configuration
public class MobileFileUploadConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String path = GetImagesPathUtils.getPath();
        registry.addResourceHandler("/static/images/**").addResourceLocations("file:" + path);
        String staticPagesPath = GetFreeMarkerOutPath.outPutPath();
        registry.addResourceHandler("/staticPages/**").addResourceLocations("file:" + staticPagesPath);
    }
}
