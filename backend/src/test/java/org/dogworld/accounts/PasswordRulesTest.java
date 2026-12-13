package org.dogworld.accounts;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class PasswordRulesTest {

    private final PasswordRules rules = new PasswordRules();

    @ParameterizedTest
    @ValueSource(strings = {
            // a common word with numbers or symbols around it
            "password123", "PASSWORD2026!", "welcome@123", "iloveyou!!!!", "Bengaluru#1", "dogworld2026",
            "123456monkey", "my puppy 123",
            // letters swapped for numbers and symbols
            "p4ssw0rd123", "P@$$w0rd!!", "adm1n123456", "l3tm31n2026", "d0gw0rld!!",
            // two or three common words
            "monkeydragon", "ilovemydogs1", "welcomeindia",
            // keyboard runs
            "qwerty123456", "asdfghjkl;'", "1qaz2wsx3edc", "qazwsxedcrfv",
            // only numbers and symbols: sequences, phone numbers, dates
            "1234567890", "9876543210", "9845012345", "13-12-2026!!", "!@#$%^&*()",
            // the alphabet, forwards or backwards
            "abcdefghij", "zyxwvutsrqpo",
            // repeats
            "zzzzzzzzzzzz", "abcabcabcabc", "k9k9k9k9k9k9"})
    void anEasyPasswordIsRefused(String password) {
        refused(password, "password.too_common");
    }

    @ParameterizedTest
    @ValueSource(strings = {"ten-chars!", "purple-kettle-runs-far", "Tr4vel!ng-0tter", "correct horse battery staple",
            // a common word inside a clearly stronger password is fine
            "my-dog-likes-blue-rivers", "dragon-teapot-orbit", "welcome to the jungle gym",
            "password of a thousand owls",
            // four or more words together are long enough, even common ones
            "sunshine dragon monkey cricket"})
    void aStrongPasswordIsAllowed(String password) {
        assertThatCode(() -> check(password)).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @CsvSource({"Someone@Example.org", "xx-someone-xx", "Priya!river-stone", "river-SHARMA-stone",
            "priyasharma-2026"})
    void thePersonsOwnEmailOrNameIsRefused(String password) {
        refused(password, "password.own_name");
    }

    @Test
    void veryShortNamePartsDoNotBlockEverything() {
        assertThatCode(() -> rules.check("an-old-banyan-tree", "an@example.org", "An")).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @CsvSource({"nine-char, password.too_short", "'', password.too_short"})
    void tooShortIsRefused(String password, String code) {
        refused(password, code);
    }

    @ParameterizedTest
    @CsvSource({"128, true", "129, false"})
    void passwordMayBeAtMost128Characters(int length, boolean allowed) {
        String password = "Kingfisher over Ulsoor lake, then a long quiet walk home. ".repeat(3).substring(0, length);

        if (allowed) {
            assertThatCode(() -> check(password)).doesNotThrowAnyException();
        } else {
            refused(password, "password.too_long");
        }
    }

    @Test
    void aLongAwkwardPasswordIsCheckedQuickly() {
        // Patterns that back-track badly would take minutes on these.
        Assertions.assertTimeoutPreemptively(Duration.ofSeconds(2), () -> {
            for (String start : new String[] {"a", "ab", "pass", "1", "!", "dog"}) {
                String password = start.repeat(128).substring(0, 127) + "Z";
                try {
                    check(password);
                } catch (ApiError refused) {
                    // Either answer is fine here; only the time matters.
                }
            }
        });
    }

    private void check(String password) {
        rules.check(password, "someone@example.org", "Priya Sharma");
    }

    private void refused(String password, String code) {
        assertThatThrownBy(() -> check(password)).extracting("body.properties.code").isEqualTo(code);
    }
}
