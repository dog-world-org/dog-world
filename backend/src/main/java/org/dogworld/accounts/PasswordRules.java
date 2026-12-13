package org.dogworld.accounts;

import java.util.Arrays;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.springframework.stereotype.Component;

/**
 * What a new password must look like. Easy ones are recognised by pattern, not from a downloaded list.
 * The patterns are part of the code (not settings) so that each one is covered by a test.
 */
@Component
class PasswordRules {

    static final int MIN_LENGTH = 10;
    static final int MAX_LENGTH = 128;

    // Longer words come before the words they contain.
    private static final Pattern COMMON_WORDS = Pattern.compile(
            "password|passwd|pass|qwertyuiop|qwerty|asdfghjkl|asdf|zxcvbnm|zxcv|qazwsxedcrfv|qazwsx|qaz|wsx|edc|rfv"
            + "|administrator|admin|welcome|letmein|login|secret|changeme|default|master|trustno|whatever"
            + "|iloveyou|ilove|lover|love|hello|my|test|user|root|abc"
            + "|sunshine|princess|superman|batman|dragon|monkey|shadow|michael|football|baseball|cricket"
            + "|computer|internet|sachin|tendulkar|jesus|krishna|ganesha"
            + "|dogworld|doggy|doggie|dogs|dog|puppies|puppy"
            + "|bharat|indian|india|bangalore|bengaluru|karnataka|mumbai|delhi");

    /** Up to this many common words, with nothing but numbers and symbols around them, is still easy. */
    private static final int MOST_WORDS = 3;

    private static final Pattern LETTER = Pattern.compile("\\p{L}");
    private static final Pattern NOT_LETTER = Pattern.compile("[^\\p{L}]+");
    private static final Pattern NOT_LETTER_AT_AN_END = Pattern.compile("^[^\\p{L}]++|(?<![^\\p{L}])[^\\p{L}]++$");

    // Up to four characters said over and over: "aaaaaaaaaa", "abcabcabcabc", "121212121212".
    private static final Pattern REPEATED = Pattern.compile("^(.{1,4})\\1++.{0,3}$");

    private static final String ALPHABET = "abcdefghijklmnopqrstuvwxyz";

    /** Throws "400 Bad Request" when the password is not allowed. */
    void check(String password, String email, String displayName) {
        if (password.length() < MIN_LENGTH) {
            throw ApiError.badRequest("password.too_short", "Use at least 10 characters.");
        }
        if (password.length() > MAX_LENGTH) {
            throw ApiError.badRequest("password.too_long", "Use at most 128 characters.");
        }
        if (containsOwnName(password, email, displayName)) {
            throw ApiError.badRequest("password.own_name", "Do not use your name or email address in the password.");
        }
        if (isEasyToGuess(password.toLowerCase(Locale.ROOT))) {
            throw ApiError.badRequest("password.too_common", "This password is too easy to guess.");
        }
    }

    private static boolean isEasyToGuess(String password) {
        // No letters at all covers number runs, phone numbers and dates.
        if (!LETTER.matcher(password).find() || REPEATED.matcher(password).matches()) {
            return true;
        }
        // Three readings: the letters alone ("1qaz2wsx"), then numbers read as letters after dropping those at
        // the ends ("p4ssw0rd123"), then without dropping them, for a word that ends in one ("hell0").
        String middle = NOT_LETTER_AT_AN_END.matcher(password).replaceAll("");
        return Stream.concat(Stream.of(NOT_LETTER.matcher(password).replaceAll("")),
                        Stream.of(middle, password).flatMap(text -> Stream.of(plain(text, 'i'), plain(text, 'l'))))
                .anyMatch(text -> isOnlyCommonWords(text) || isAlphabetRun(text));
    }

    /** Undoes the usual letter swaps, then keeps the letters only. "1" can stand for "i" or "l". */
    private static String plain(String text, char one) {
        String swapped = text.replace('0', 'o').replace('1', one).replace('3', 'e').replace('4', 'a')
                .replace('5', 's').replace('@', 'a').replace('$', 's');
        return NOT_LETTER.matcher(swapped).replaceAll("");
    }

    private static boolean isOnlyCommonWords(String letters) {
        long words = COMMON_WORDS.matcher(letters).results().count();
        return words >= 1 && words <= MOST_WORDS && COMMON_WORDS.matcher(letters).replaceAll("").isEmpty();
    }

    /** "abcdefghij", "zyxwvutsrq". */
    private static boolean isAlphabetRun(String letters) {
        return letters.length() >= 4
                && (ALPHABET.contains(letters) || new StringBuilder(ALPHABET).reverse().indexOf(letters) >= 0);
    }

    /** The part of the email before "@", and each part of the name. Very short ones would block too much. */
    private static boolean containsOwnName(String password, String email, String displayName) {
        String lower = password.toLowerCase(Locale.ROOT);
        String mailbox = email.substring(0, Math.max(email.indexOf('@'), 0));
        return Stream.concat(Stream.of(mailbox, displayName.replace(" ", "")), Arrays.stream(displayName.split(" ")))
                .map(part -> part.toLowerCase(Locale.ROOT))
                .anyMatch(part -> part.length() >= 4 && lower.contains(part));
    }
}
