package com.ahzum.urlshortener.analytics.dto;

import java.util.List;

public record UrlAnalyticsResponse(
        String shortCode,
        long totalClicks,
        List<AnalyticsBucket> clicksByDay,
        List<AnalyticsBucket> topReferrers,
        List<AnalyticsBucket> countries,
        List<AnalyticsBucket> devices,
        List<AnalyticsBucket> browsers) {
}
