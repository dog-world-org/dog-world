package org.dogworld.accounts;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class PasswordRulesTest {

    private static final String EMAIL = "someone@example.org";

    private final PasswordRules rules = new PasswordRules();

    @ParameterizedTest
    @CsvSource({
            "nine-char, password.too_short",
            "password123, password.too_common",
            "PASSWORD123, password.too_common",
            "1234567890, password.too_common",
            "zzzzzzzzzzzz, password.too_common",
            "Someone@Example.org, password.same_as_email"
    })
    void weakPasswordIsRefusedWithItsReason(String password, String code) {
        assertThatThrownBy(() -> rules.check(password, EMAIL))
                .extracting("body.properties.code")
                .isEqualTo(code);
    }

    @ParameterizedTest
    @ValueSource(strings = {"ten-chars!", "purple-kettle-runs-far", "Tr4vel!ng-0tter"})
    void passwordOfTenOrMoreThatIsNotCommonIsAllowed(String password) {
        assertThatCode(() -> rules.check(password, EMAIL)).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @CsvSource({"128, true", "129, false"})
    void passwordMayBeAtMost128Characters(int length, boolean allowed) {
        String password = "ab".repeat(100).substring(0, length);

        if (allowed) {
            assertThatCode(() -> rules.check(password, EMAIL)).doesNotThrowAnyException();
        } else {
            assertThatThrownBy(() -> rules.check(password, EMAIL))
                    .extracting("body.properties.code")
                    .isEqualTo("password.too_long");
        }
    }
}
