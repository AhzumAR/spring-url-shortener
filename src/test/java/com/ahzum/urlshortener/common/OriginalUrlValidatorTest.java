package com.ahzum.urlshortener.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class OriginalUrlValidatorTest {

    @Test
    void acceptsHttpAndHttpsUrls() {
        assertThat(OriginalUrlValidator.normalize(" https://example.com/path?q=1 "))
                .isEqualTo("https://example.com/path?q=1");
        assertThat(OriginalUrlValidator.normalize("http://example.com")).isEqualTo("http://example.com");
    }

    @Test
    void rejectsUnsupportedUrls() {
        assertThatThrownBy(() -> OriginalUrlValidator.normalize("ftp://example.com"))
                .isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> OriginalUrlValidator.normalize("not a url"))
                .isInstanceOf(ApiException.class);
    }
}
