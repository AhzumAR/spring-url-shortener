package com.ahzum.urlshortener.url;

import com.ahzum.urlshortener.click.Click;
import com.ahzum.urlshortener.click.ClickRepository;
import com.ahzum.urlshortener.common.ApiException;
import com.ahzum.urlshortener.common.OriginalUrlValidator;
import com.ahzum.urlshortener.url.dto.CreateShortUrlRequest;
import com.ahzum.urlshortener.user.User;
import com.ahzum.urlshortener.user.UserRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ShortUrlService {

    private static final int MAX_CODE_ATTEMPTS = 8;

    private final ShortUrlRepository shortUrlRepository;
    private final ClickRepository clickRepository;
    private final UserRepository userRepository;
    private final Base62CodeGenerator codeGenerator;
    private final Clock clock;

    public ShortUrlService(
            ShortUrlRepository shortUrlRepository,
            ClickRepository clickRepository,
            UserRepository userRepository,
            Base62CodeGenerator codeGenerator,
            Clock clock) {
        this.shortUrlRepository = shortUrlRepository;
        this.clickRepository = clickRepository;
        this.userRepository = userRepository;
        this.codeGenerator = codeGenerator;
        this.clock = clock;
    }

    @Transactional
    public ShortUrl create(CreateShortUrlRequest request, UUID ownerId) {
        String originalUrl = OriginalUrlValidator.normalize(request.originalUrl());
        Instant expiresAt = request.expiresAt();
        if (expiresAt != null && !expiresAt.isAfter(Instant.now(clock))) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "expiresAt must be in the future");
        }

        User owner = userRepository
                .findById(ownerId)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Authenticated user was not found"));

        for (int attempt = 0; attempt < MAX_CODE_ATTEMPTS; attempt++) {
            ShortUrl shortUrl = new ShortUrl(codeGenerator.generate(), originalUrl, owner, expiresAt);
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
    public List<ShortUrl> listMine(UUID ownerId) {
        return shortUrlRepository.findAllByUserIdAndDeletedAtIsNullOrderByCreatedAtDesc(ownerId);
    }

    @Transactional
    public void deleteOwned(String shortCode, UUID ownerId) {
        ShortUrl shortUrl = getActive(shortCode);
        if (shortUrl.getUser() == null || !shortUrl.getUser().getId().equals(ownerId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only the owner can delete this short URL");
        }
        shortUrl.markDeleted();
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
                clickMetadata.getReferrer(),
                clickMetadata.getCountry(),
                clickMetadata.getDevice(),
                clickMetadata.getBrowser()));
        return shortUrl;
    }
}
