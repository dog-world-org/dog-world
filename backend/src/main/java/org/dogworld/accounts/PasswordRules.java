package org.dogworld.accounts;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/** What a new password must look like. The list of common passwords is in common-passwords.txt. */
@Component
class PasswordRules {

    static final int MIN_LENGTH = 10;
    static final int MAX_LENGTH = 128;

    private final Set<String> commonPasswords = readCommonPasswords();

    /** Throws "400 Bad Request" when the password is not allowed. */
    void check(String password, String email) {
        if (password.length() < MIN_LENGTH) {
            throw ApiError.badRequest("password.too_short", "Use at least 10 characters.");
        }
        if (password.length() > MAX_LENGTH) {
            throw ApiError.badRequest("password.too_long", "Use at most 128 characters.");
        }
        if (password.equalsIgnoreCase(email)) {
            throw ApiError.badRequest("password.same_as_email", "Do not use your email address as the password.");
        }
        if (commonPasswords.contains(password.toLowerCase(Locale.ROOT)) || isOneRepeatedCharacter(password)) {
            throw ApiError.badRequest("password.too_common", "This password is too easy to guess.");
        }
    }

    private static boolean isOneRepeatedCharacter(String password) {
        return password.chars().distinct().count() == 1;
    }

    private static Set<String> readCommonPasswords() {
        try (InputStream file = new ClassPathResource("common-passwords.txt").getInputStream()) {
            return new String(file.readAllBytes(), StandardCharsets.UTF_8).lines()
                    .filter(line -> !line.isBlank() && !line.startsWith("#"))
                    .map(line -> line.toLowerCase(Locale.ROOT))
                    .collect(Collectors.toSet());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
