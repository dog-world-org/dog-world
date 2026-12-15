package org.dogworld.accounts;

import jakarta.servlet.http.HttpServletRequest;

/** What we remember about where a sign-in happened. The address is shortened on purpose. */
record Device(String userAgent, String ip) {

    private static final int MAX_USER_AGENT = 200;

    static Device of(HttpServletRequest request) {
        String userAgent = request.getHeader("User-Agent");
        if (userAgent != null && userAgent.length() > MAX_USER_AGENT) {
            userAgent = userAgent.substring(0, MAX_USER_AGENT);
        }
        return new Device(userAgent, approximate(request.getRemoteAddr()));
    }

    /** Drops the last part of an address: 203.0.113.7 becomes 203.0.113.x */
    static String approximate(String ip) {
        if (ip.contains(".")) {
            return ip.substring(0, ip.lastIndexOf('.')) + ".x";
        }
        String[] parts = ip.split(":");
        return String.join(":", java.util.Arrays.copyOf(parts, Math.min(3, parts.length))) + ":x";
    }
}
