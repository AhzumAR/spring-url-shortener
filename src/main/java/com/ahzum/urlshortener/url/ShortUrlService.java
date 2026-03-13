package com.ahzum.urlshortener.url;

import com.ahzum.urlshortener.click.Click;
import com.ahzum.urlshortener.click.ClickRepository;
import com.ahzum.urlshortener.common.ApiException;
import com.ahzum.urlshortener.common.OriginalUrlValidator;
import com.ahzum.urlshortener.url.dto.CreateShortUrlRequest;
import java.time.Clock;
import java.time.Instant;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ShortUrlService {

    private static final int MAX_CODE_ATTEMPTS = 8;

    private final ShortUrlRepository shortUrlRepository;
    private final ClickRepository clickRepository;
    private final Base62CodeGenerator codeGenerator;
    private final Clock clock;

    public ShortUrlService(
            ShortUrlRepository shortUrlRepository,
            ClickRepository clickRepository,
            Base62CodeGenerator codeGenerator,
            Clock clock) {
        this.shortUrlRepository = shortUrlRepository;
        this.clickRepository = clickRepository;
        this.codeGenerator = codeGenerator;
        this.clock = clock;
    }

    @Transactional
    public ShortUrl create(CreateShortUrlRequest request) {
        String originalUrl = OriginalUrlValidator.normalize(request.originalUrl());
        Instant expiresAt = request.expiresAt();
        if (expiresAt != null && !expiresAt.isAfter(Instant.now(clock))) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "expiresAt must be in the future");
        }

        for (int attempt = 0; attempt < MAX_CODE_ATTEMPTS; attempt++) {
            ShortUrl shortUrl = new ShortUrl(codeGenerator.generate(), originalUrl, null, expiresAt);
            try {
                return shortUrlRepository.saveAndFlush(shortUrl);
            } catch (DataIntegrityViolationException exception) {
                if (attempt == MAX_CODE_ATTEMPTS - 1) {
                    throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not generate a unique short code");
                }
            }
        }

        throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not generate a unique short code");
    }

    @Transactional(readOnly = true)
    public ShortUrl getActive(String shortCode) {
        return shortUrlRepository
                .findByShortCodeAndDeletedAtIsNull(shortCode)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Short URL was not found"));
    }

    @Transactional
    public ShortUrl resolveForRedirect(String shortCode, Click clickMetadata) {
        ShortUrl shortUrl = getActive(shortCode);
        if (shortUrl.getExpiresAt() != null && !shortUrl.getExpiresAt().isAfter(Instant.now(clock))) {
            throw new ApiException(HttpStatus.GONE, "Short URL has expired");
        }

        clickRepository.save(Click.captured(
                shortUrl,
                clickMetadata.getIpAddress(),
                clickMetadata.getUserAgent(),
                clickMetadata.getReferrer()));
        return shortUrl;
    }
}
