package com.ahzum.urlshortener.click;

import com.ahzum.urlshortener.url.ShortUrl;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "clicks")
public class Click {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "url_id", nullable = false)
    private ShortUrl shortUrl;

    @Column(name = "clicked_at", nullable = false)
    private Instant clickedAt;

    @Column(name = "ip_address", length = 45)
    private String ipAddress;

    @Column(name = "user_agent")
    private String userAgent;

    private String referrer;

    @Column(length = 2)
    private String country;

    @Column(length = 64)
    private String device;

    @Column(length = 64)
    private String browser;

    protected Click() {
    }

    public Click(
            ShortUrl shortUrl,
            String ipAddress,
            String userAgent,
            String referrer,
            String country,
            String device,
            String browser) {
        this.shortUrl = shortUrl;
        this.ipAddress = ipAddress;
        this.userAgent = userAgent;
        this.referrer = referrer;
        this.country = country;
        this.device = device;
        this.browser = browser;
    }

    public static Click captured(ShortUrl shortUrl, String ipAddress, String userAgent, String referrer) {
        return new Click(shortUrl, ipAddress, userAgent, referrer, null, null, null);
    }

    public static Click captured(
            ShortUrl shortUrl,
            String ipAddress,
            String userAgent,
            String referrer,
            String country,
            String device,
            String browser) {
        return new Click(shortUrl, ipAddress, userAgent, referrer, country, device, browser);
    }

    @PrePersist
    void prePersist() {
        if (clickedAt == null) {
            clickedAt = Instant.now();
        }
    }

    public UUID getId() {
        return id;
    }

    public ShortUrl getShortUrl() {
        return shortUrl;
    }

    public Instant getClickedAt() {
        return clickedAt;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public String getUserAgent() {
        return userAgent;
    }

    public String getReferrer() {
        return referrer;
    }

    public String getCountry() {
        return country;
    }

    public String getDevice() {
        return device;
    }

    public String getBrowser() {
        return browser;
    }
}
