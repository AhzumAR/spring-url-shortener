package com.ahzum.urlshortener.url;

import java.security.SecureRandom;
import org.springframework.stereotype.Component;

@Component
public class Base62CodeGenerator {

    private static final char[] ALPHABET = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz".toCharArray();
    private static final int DEFAULT_LENGTH = 7;

    private final SecureRandom secureRandom;

    public Base62CodeGenerator() {
        this(new SecureRandom());
    }

    Base62CodeGenerator(SecureRandom secureRandom) {
        this.secureRandom = secureRandom;
    }

    public String generate() {
        return generate(DEFAULT_LENGTH);
    }

    public String generate(int length) {
        if (length < 4 || length > 16) {
            throw new IllegalArgumentException("length must be between 4 and 16");
        }

        StringBuilder value = new StringBuilder(length);
        for (int index = 0; index < length; index++) {
            value.append(ALPHABET[secureRandom.nextInt(ALPHABET.length)]);
        }
        return value.toString();
    }
}
