package com.ahzum.urlshortener.analytics;

import com.ahzum.urlshortener.analytics.dto.UrlAnalyticsResponse;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/urls")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/{shortCode:[A-Za-z0-9]{4,16}}/analytics")
    public UrlAnalyticsResponse analytics(@PathVariable String shortCode, @AuthenticationPrincipal Jwt jwt) {
        return analyticsService.analytics(shortCode, UUID.fromString(jwt.getSubject()));
    }
}
