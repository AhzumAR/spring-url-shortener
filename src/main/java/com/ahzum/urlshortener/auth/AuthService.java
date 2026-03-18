package com.ahzum.urlshortener.auth;

import com.ahzum.urlshortener.auth.dto.AuthTokenResponse;
import com.ahzum.urlshortener.auth.dto.LoginRequest;
import com.ahzum.urlshortener.auth.dto.RegisterRequest;
import com.ahzum.urlshortener.auth.dto.UserResponse;
import com.ahzum.urlshortener.common.ApiException;
import com.ahzum.urlshortener.security.JwtTokenService;
import com.ahzum.urlshortener.user.User;
import com.ahzum.urlshortener.user.UserRepository;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenService jwtTokenService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenService = jwtTokenService;
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {
        String email = canonicalEmail(request.email());
        if (userRepository.existsByEmail(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "Email is already registered");
        }

        User user = userRepository.save(new User(email, passwordEncoder.encode(request.password())));
        return UserResponse.from(user);
    }

    @Transactional(readOnly = true)
    public AuthTokenResponse login(LoginRequest request) {
        String email = canonicalEmail(request.email());
        User user = userRepository
                .findByEmail(email)
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));

        if (!passwordEncoder.matches(request.password(), user.getHashedPassword())) {
            throw new BadCredentialsException("Invalid email or password");
        }

        return jwtTokenService.createToken(user);
    }

    private String canonicalEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
