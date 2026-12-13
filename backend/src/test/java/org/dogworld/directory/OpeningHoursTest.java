package org.dogworld.directory;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class OpeningHoursTest {

    // 14 December 2026 is a Monday.
    private static final Map<String, List<List<String>>> DAY = Map.of("mon", List.of(List.of("09:00", "21:00")));
    private static final Map<String, List<List<String>>> NIGHT = Map.of("mon", List.of(List.of("20:00", "08:00")));

    @ParameterizedTest
    @CsvSource({"2026-12-14T08:59, false", "2026-12-14T09:00, true", "2026-12-14T20:59, true",
            "2026-12-14T21:00, false", "2026-12-15T10:00, false"})
    void openFromTheOpeningMinuteUntilTheClosingMinute(LocalDateTime time, boolean open) {
        assertThat(OpeningHours.isOpen(DAY, time)).isEqualTo(open);
    }

    @ParameterizedTest
    @CsvSource({"2026-12-14T07:00, false", "2026-12-14T23:30, true", "2026-12-15T07:59, true",
            "2026-12-15T08:00, false"})
    void aNightShiftRunsIntoTheNextMorning(LocalDateTime time, boolean open) {
        assertThat(OpeningHours.isOpen(NIGHT, time)).isEqualTo(open);
    }

    @Test
    void sundayNightRunsIntoMonday() {
        var sunday = Map.of("sun", List.of(List.of("20:00", "08:00")));

        assertThat(OpeningHours.isOpen(sunday, LocalDateTime.parse("2026-12-14T02:00"))).isTrue();
    }

    @Test
    void nothingIsClaimedWhenHoursAreMissingOrUnreadable() {
        LocalDateTime now = LocalDateTime.parse("2026-12-14T10:00");

        assertThat(OpeningHours.isOpen(Map.of(), now)).isNull();
        assertThat(OpeningHours.isOpen(Map.of("mon", List.of(List.of("9am", "9pm"))), now)).isNull();
        assertThat(OpeningHours.isOpen(Map.of("mon", List.of(List.of("09:00"))), now)).isNull();
    }
}
