package com.ahzum.urlshortener.analytics;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Locale;
import org.springframework.stereotype.Component;

@Component
public class ClickMetadataEnricher {

    public String country(HttpServletRequest request) {
        String explicitCountry = firstPresent(
                request.getHeader("CF-IPCountry"),
                request.getHeader("X-Country-Code"),
                request.getHeader("X-AppEngine-Country"));
        if (explicitCountry != null && explicitCountry.matches("[A-Za-z]{2}")) {
            return explicitCountry.toUpperCase(Locale.ROOT);
        }
        return null;
    }

    public String device(String userAgent) {
        String value = normalizeUserAgent(userAgent);
        if (value.contains("ipad") || value.contains("tablet")) {
            return "Tablet";
        }
        if (value.contains("mobile") || value.contains("iphone") || value.contains("android")) {
            return "Mobile";
        }
        if (value.equals("unknown")) {
            return "Unknown";
        }
        return "Desktop";
    }

    public String browser(String userAgent) {
        String value = normalizeUserAgent(userAgent);
        if (value.contains("edg/")) {
            return "Edge";
        }
        if (value.contains("chrome/") || value.contains("crios/")) {
            return "Chrome";
        }
        if (value.contains("firefox/") || value.contains("fxios/")) {
            return "Firefox";
        }
        if (value.contains("safari/")) {
            return "Safari";
        }
        return "Unknown";
    }

    private String normalizeUserAgent(String userAgent) {
        if (userAgent == null || userAgent.isBlank()) {
            return "unknown";
        }
        return userAgent.toLowerCase(Locale.ROOT);
    }

    private String firstPresent(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value.trim();
            }
        }
        return null;
    }
}
