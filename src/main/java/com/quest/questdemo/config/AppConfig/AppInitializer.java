package com.quest.questdemo.config.AppConfig;

import org.springframework.web.WebApplicationInitializer;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.DispatcherServlet;

import jakarta.servlet.MultipartConfigElement;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRegistration;

public class AppInitializer implements WebApplicationInitializer {

    @Override
    public void onStartup(ServletContext servletContext) throws ServletException {
        // Create the Spring application context
        AnnotationConfigWebApplicationContext context = new AnnotationConfigWebApplicationContext();
        context.register(AppConfig.class);

        // Create and register the DispatcherServlet
        DispatcherServlet dispatcherServlet = new DispatcherServlet(context);
        ServletRegistration.Dynamic registration = servletContext.addServlet("dispatcher", dispatcherServlet);
        registration.setLoadOnStartup(1);
        registration.addMapping("/");
        
        // Configure multipart support
        MultipartConfigElement multipartConfig = new MultipartConfigElement(
            System.getProperty("java.io.tmpdir"), // temp directory
            10 * 1024 * 1024, // max file size (10MB)
            20 * 1024 * 1024, // max request size (20MB)
            1024 * 1024 // file size threshold (1MB)
        );
        registration.setMultipartConfig(multipartConfig);
        

    }
}
