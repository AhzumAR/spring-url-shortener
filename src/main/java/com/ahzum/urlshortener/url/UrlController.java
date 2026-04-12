package com.ahzum.urlshortener.url;

import com.ahzum.urlshortener.common.ApiException;
import com.ahzum.urlshortener.common.ClientIpExtractor;
import com.ahzum.urlshortener.ratelimit.RateLimitService;
import com.ahzum.urlshortener.url.dto.CreateShortUrlRequest;
import com.ahzum.urlshortener.url.dto.ShortUrlResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/v1/urls")
public class UrlController {

    private final ShortUrlService shortUrlService;
    private final RateLimitService rateLimitService;

    public UrlController(ShortUrlService shortUrlService, RateLimitService rateLimitService) {
        this.shortUrlService = shortUrlService;
        this.rateLimitService = rateLimitService;
    }

    @PostMapping
    public ResponseEntity<ShortUrlResponse> create(
            @Valid @RequestBody CreateShortUrlRequest request,
            @AuthenticationPrincipal Jwt jwt,
            HttpServletRequest servletRequest) {
        if (!rateLimitService.allowCreate(ClientIpExtractor.extract(servletRequest))) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Rate limit exceeded for URL creation");
        }
        ShortUrl shortUrl = shortUrlService.create(request, UUID.fromString(jwt.getSubject()));
        ShortUrlResponse response = ShortUrlResponse.from(shortUrl, publicShortUrl(servletRequest, shortUrl.getShortCode()));
        return ResponseEntity.created(URI.create(response.shortUrl())).body(response);
    }

    @GetMapping("/me")
    public List<ShortUrlResponse> mine(@AuthenticationPrincipal Jwt jwt, HttpServletRequest servletRequest) {
        return shortUrlService.listMine(UUID.fromString(jwt.getSubject())).stream()
                .map(shortUrl -> ShortUrlResponse.from(shortUrl, publicShortUrl(servletRequest, shortUrl.getShortCode())))
                .toList();
    }

    @GetMapping("/{shortCode:[A-Za-z0-9]{4,16}}")
    public ShortUrlResponse get(@PathVariable String shortCode, HttpServletRequest servletRequest) {
        ShortUrl shortUrl = shortUrlService.getActive(shortCode);
        return ShortUrlResponse.from(shortUrl, publicShortUrl(servletRequest, shortUrl.getShortCode()));
    }

    @DeleteMapping("/{shortCode:[A-Za-z0-9]{4,16}}")
    public ResponseEntity<Void> delete(@PathVariable String shortCode, @AuthenticationPrincipal Jwt jwt) {
        shortUrlService.deleteOwned(shortCode, UUID.fromString(jwt.getSubject()));
        return ResponseEntity.noContent().build();
    }

    private String publicShortUrl(HttpServletRequest request, String shortCode) {
        return ServletUriComponentsBuilder.fromRequestUri(request)
                .replacePath("/" + shortCode)
                .replaceQuery(null)
                .build()
                .toUriString();
    }
}
