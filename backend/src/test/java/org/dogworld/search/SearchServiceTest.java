package org.dogworld.search;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;

class SearchServiceTest {

    @Test
    void wordsBecomePrefixMatchesAndNothingElseReachesTheQuery() {
        assertThat(SearchService.tsQuery("Rat poison!")).isEqualTo("rat:* & poison:*");
        assertThat(SearchService.tsQuery("a' | b & !c:*")).isEqualTo("a:* & b:* & c:*");
        assertThat(SearchService.tsQuery("zeher, ज़हर")).startsWith("zeher:* & ").contains("ह");
    }

    @Test
    void atMostSixWordsAreUsed() {
        assertThat(SearchService.tsQuery("one two three four five six seven")).doesNotContain("seven");
    }

    @Test
    void anEmptyOrSymbolOnlySearchDoesNotTouchTheDatabase() {
        JdbcClient database = mock();
        SearchService search = new SearchService(database, false);

        assertThat(search.search("  ?!  ")).isEmpty();
        assertThat(search.search(null)).isEmpty();
        verifyNoInteractions(database);
    }

    @Test
    void eachResultOpensTheRightPage() {
        assertThat(SearchService.url("FIRST_AID", "poisoning", "Poisoning")).isEqualTo("/first-aid/poisoning");
        assertThat(SearchService.url("FOOD", "grapes", "Grapes & raisins")).isEqualTo("/is-it-safe?q=Grapes+%26+raisins");
        assertThat(SearchService.url("HOSPITAL", "cessna", "Cessna")).isEqualTo("/directory/cessna");
        assertThat(SearchService.url("LEGAL_AID", "nalsa", "NALSA")).isEqualTo("/legal-help#nalsa");
        assertThat(SearchService.url("FEEDING_SPOT", "ward-1", "Ward 1")).isEqualTo("/street-dogs/feeding-spots#ward-1");
    }
}
