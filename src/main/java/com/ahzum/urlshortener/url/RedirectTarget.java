package com.ahzum.urlshortener.url;

import java.time.Instant;
import java.util.UUID;

public record RedirectTarget(UUID id, String originalUrl, Instant expiresAt) {
}
