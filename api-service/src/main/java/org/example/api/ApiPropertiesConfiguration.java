package org.example.api;

import org.example.api.config.UrlShortenerProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(UrlShortenerProperties.class)
public class ApiPropertiesConfiguration {
}
