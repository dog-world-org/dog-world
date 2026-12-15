package org.dogworld.directory;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Works out whether a place is open from hours such as {"mon": [["09:00", "21:00"]]}. A closing time that
 * is not after the opening time means the place closes the next day.
 */
final class OpeningHours {

    private OpeningHours() {
    }

    /** Null when the hours are not known or cannot be read, so that nothing is claimed. */
    static Boolean isOpen(Map<String, List<List<String>>> hours, LocalDateTime now) {
        if (hours == null || hours.isEmpty()) {
            return null;
        }
        try {
            LocalTime time = now.toLocalTime();
            for (List<String> slot : hours.getOrDefault(day(now.getDayOfWeek()), List.of())) {
                LocalTime opens = LocalTime.parse(slot.get(0));
                LocalTime closes = LocalTime.parse(slot.get(1));
                boolean overnight = !closes.isAfter(opens);
                if (!time.isBefore(opens) && (overnight || time.isBefore(closes))) {
                    return true;
                }
            }
            // A slot that started yesterday may still be running after midnight.
            for (List<String> slot : hours.getOrDefault(day(now.getDayOfWeek().minus(1)), List.of())) {
                LocalTime opens = LocalTime.parse(slot.get(0));
                LocalTime closes = LocalTime.parse(slot.get(1));
                if (!closes.isAfter(opens) && time.isBefore(closes)) {
                    return true;
                }
            }
            return false;
        } catch (DateTimeParseException | IndexOutOfBoundsException e) {
            return null;
        }
    }

    private static String day(DayOfWeek day) {
        return day.name().substring(0, 3).toLowerCase(Locale.ROOT);
    }
}
