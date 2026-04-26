package com.ahzum.urlshortener.redirect;

import com.ahzum.urlshortener.analytics.ClickMetadataEnricher;
import com.ahzum.urlshortener.click.Click;
import com.ahzum.urlshortener.common.ClientIpExtractor;
import com.ahzum.urlshortener.url.RedirectTarget;
import com.ahzum.urlshortener.url.ShortUrlService;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class RedirectController {

    private final ShortUrlService shortUrlService;
    private final ClickMetadataEnricher clickMetadataEnricher;

    public RedirectController(ShortUrlService shortUrlService, ClickMetadataEnricher clickMetadataEnricher) {
        this.shortUrlService = shortUrlService;
        this.clickMetadataEnricher = clickMetadataEnricher;
    }

    @GetMapping("/{shortCode:[A-Za-z0-9]{4,16}}")
    public ResponseEntity<Void> redirect(@PathVariable String shortCode, HttpServletRequest request) {
        Click clickMetadata = Click.captured(
                null,
                ClientIpExtractor.extract(request),
                request.getHeader(HttpHeaders.USER_AGENT),
                request.getHeader(HttpHeaders.REFERER),
                clickMetadataEnricher.country(request),
                clickMetadataEnricher.device(request.getHeader(HttpHeaders.USER_AGENT)),
                clickMetadataEnricher.browser(request.getHeader(HttpHeaders.USER_AGENT)));
        RedirectTarget target = HttpMethod.HEAD.matches(request.getMethod())
                ? shortUrlService.getRedirectTarget(shortCode)
                : shortUrlService.resolveForRedirect(shortCode, clickMetadata);
        return ResponseEntity.status(HttpStatus.FOUND)
                .location(URI.create(target.originalUrl()))
                .build();
    }
}
