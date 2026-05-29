package org.example.redirect;

import org.example.redirect.config.CacheProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(CacheProperties.class)
public class RedirectPropertiesConfiguration {
}
