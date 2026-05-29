package org.example.api.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "url-shortener")
public class UrlShortenerProperties {

    private String baseUrl = "http://localhost:8082";
    private String analyticsServiceUrl = "http://localhost:8083";

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String getAnalyticsServiceUrl() {
        return analyticsServiceUrl;
    }

    public void setAnalyticsServiceUrl(String analyticsServiceUrl) {
        this.analyticsServiceUrl = analyticsServiceUrl;
    }
}
