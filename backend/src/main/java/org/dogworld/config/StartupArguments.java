package org.dogworld.config;

import java.util.function.UnaryOperator;

/**
 * The only things the app is told from outside: where the database is, and the key for secret settings.
 * Each can be a VM argument (-Ddogworld.db.url=...) or an environment variable (DOGWORLD_DB_URL).
 * Environment variables are not visible to other users of the computer; VM arguments are.
 */
record StartupArguments(String url, String user, String password, String masterKey) {

    static StartupArguments read(UnaryOperator<String> systemProperty, UnaryOperator<String> environment) {
        return new StartupArguments(
                required("dogworld.db.url", "DOGWORLD_DB_URL", systemProperty, environment),
                required("dogworld.db.user", "DOGWORLD_DB_USER", systemProperty, environment),
                required("dogworld.db.password", "DOGWORLD_DB_PASSWORD", systemProperty, environment),
                required("dogworld.master-key", "DOGWORLD_MASTER_KEY", systemProperty, environment));
    }

    private static String required(String property, String variable, UnaryOperator<String> systemProperty,
            UnaryOperator<String> environment) {
        String value = systemProperty.apply(property);
        if (value == null || value.isBlank()) {
            value = environment.apply(variable);
        }
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    "Missing start-up argument: pass -D" + property + "=... or set " + variable + ".");
        }
        return value;
    }

    /** Never print the password or the key. */
    @Override
    public String toString() {
        return "StartupArguments[url=" + url + ", user=" + user + "]";
    }
}
