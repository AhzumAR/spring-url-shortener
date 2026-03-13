package com.ahzum.urlshortener.common;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;
import org.springframework.http.HttpStatus;

public final class OriginalUrlValidator {

    private OriginalUrlValidator() {
    }

    public static String normalize(String value) {
        if (value == null || value.isBlank()) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "originalUrl is required");
        }

        String trimmed = value.trim();
        if (trimmed.length() > 2048) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "originalUrl must be 2048 characters or fewer");
        }

        URI uri;
        try {
            uri = new URI(trimmed);
        } catch (URISyntaxException exception) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "originalUrl must be a valid URL");
        }

        String scheme = uri.getScheme();
        String host = uri.getHost();
        if (scheme == null || host == null) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "originalUrl must include a scheme and host");
        }

        String normalizedScheme = scheme.toLowerCase(Locale.ROOT);
        if (!normalizedScheme.equals("http") && !normalizedScheme.equals("https")) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "originalUrl must use http or https");
        }

        return uri.toString();
    }
}
