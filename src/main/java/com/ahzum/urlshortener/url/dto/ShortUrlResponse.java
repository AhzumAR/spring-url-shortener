package com.ahzum.urlshortener.url.dto;

import com.ahzum.urlshortener.url.ShortUrl;
import java.time.Instant;

public record ShortUrlResponse(
        String shortCode,
        String shortUrl,
        String originalUrl,
        Instant createdAt,
        Instant expiresAt,
        String ownerEmail) {

    public static ShortUrlResponse from(ShortUrl shortUrl, String publicShortUrl) {
        String ownerEmail = shortUrl.getUser() == null ? null : shortUrl.getUser().getEmail();
        return new ShortUrlResponse(
                shortUrl.getShortCode(),
                publicShortUrl,
                shortUrl.getOriginalUrl(),
                shortUrl.getCreatedAt(),
                shortUrl.getExpiresAt(),
                ownerEmail);
    }
}
