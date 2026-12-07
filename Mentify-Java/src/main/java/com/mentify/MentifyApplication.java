package com.mentify;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;

/**
 * Entry point of Mentify.
 * Extends SpringBootServletInitializer so the WAR can also be deployed to an external Tomcat;
 * running main() (or java -jar mentify.war) uses the embedded Tomcat with JSP support.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class MentifyApplication extends SpringBootServletInitializer {

    @Override
    protected SpringApplicationBuilder configure(SpringApplicationBuilder builder) {
        return builder.sources(MentifyApplication.class);
    }

    public static void main(String[] args) {
        SpringApplication.run(MentifyApplication.class, args);
    }
}
