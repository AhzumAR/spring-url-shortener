package com.ahzum.urlshortener.url;

import com.ahzum.urlshortener.url.dto.CreateShortUrlRequest;
import com.ahzum.urlshortener.url.dto.ShortUrlResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.ResponseEntity;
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

    public UrlController(ShortUrlService shortUrlService) {
        this.shortUrlService = shortUrlService;
    }

    @PostMapping
    public ResponseEntity<ShortUrlResponse> create(
            @Valid @RequestBody CreateShortUrlRequest request,
            HttpServletRequest servletRequest) {
        ShortUrl shortUrl = shortUrlService.create(request);
        ShortUrlResponse response = ShortUrlResponse.from(shortUrl, publicShortUrl(servletRequest, shortUrl.getShortCode()));
        return ResponseEntity.created(URI.create(response.shortUrl())).body(response);
    }

    @GetMapping("/{shortCode:[A-Za-z0-9]{4,16}}")
    public ShortUrlResponse get(@PathVariable String shortCode, HttpServletRequest servletRequest) {
        ShortUrl shortUrl = shortUrlService.getActive(shortCode);
        return ShortUrlResponse.from(shortUrl, publicShortUrl(servletRequest, shortUrl.getShortCode()));
    }

    private String publicShortUrl(HttpServletRequest request, String shortCode) {
        return ServletUriComponentsBuilder.fromRequestUri(request)
                .replacePath("/" + shortCode)
                .replaceQuery(null)
                .build()
                .toUriString();
    }
}
