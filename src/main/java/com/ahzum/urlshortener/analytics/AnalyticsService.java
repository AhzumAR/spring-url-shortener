package com.ahzum.urlshortener.analytics;

import com.ahzum.urlshortener.analytics.dto.AnalyticsBucket;
import com.ahzum.urlshortener.analytics.dto.UrlAnalyticsResponse;
import com.ahzum.urlshortener.click.ClickRepository;
import com.ahzum.urlshortener.common.ApiException;
import com.ahzum.urlshortener.url.ShortUrl;
import com.ahzum.urlshortener.url.ShortUrlService;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AnalyticsService {

    private static final int TOP_REFERRER_LIMIT = 10;

    private final ShortUrlService shortUrlService;
    private final ClickRepository clickRepository;
    private final Clock clock;

    public AnalyticsService(ShortUrlService shortUrlService, ClickRepository clickRepository, Clock clock) {
        this.shortUrlService = shortUrlService;
        this.clickRepository = clickRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public UrlAnalyticsResponse analytics(String shortCode, UUID ownerId) {
        ShortUrl shortUrl = shortUrlService.getActive(shortCode);
        if (shortUrl.getUser() == null || !shortUrl.getUser().getId().equals(ownerId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only the owner can view analytics for this short URL");
        }

        UUID shortUrlId = shortUrl.getId();
        Instant since = Instant.now(clock).minus(30, ChronoUnit.DAYS);
        return new UrlAnalyticsResponse(
                shortUrl.getShortCode(),
                clickRepository.countByShortUrlId(shortUrlId),
                buckets(clickRepository.countByDaySince(shortUrlId, since)),
                buckets(clickRepository.topReferrers(shortUrlId, TOP_REFERRER_LIMIT)),
                buckets(clickRepository.countryDistribution(shortUrlId)),
                buckets(clickRepository.deviceDistribution(shortUrlId)),
                buckets(clickRepository.browserDistribution(shortUrlId)));
    }

    private List<AnalyticsBucket> buckets(List<ClickRepository.ClickAggregate> aggregates) {
        return aggregates.stream()
                .map(aggregate -> new AnalyticsBucket(aggregate.getLabel(), aggregate.getClicks()))
                .toList();
    }
}
