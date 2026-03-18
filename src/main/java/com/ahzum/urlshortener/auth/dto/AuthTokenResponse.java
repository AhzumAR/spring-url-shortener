package com.ahzum.urlshortener.auth.dto;

public record AuthTokenResponse(String accessToken, String tokenType, long expiresInSeconds) {
}
