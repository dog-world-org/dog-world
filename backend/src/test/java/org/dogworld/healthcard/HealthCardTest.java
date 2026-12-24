package org.dogworld.healthcard;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import org.dogworld.shared.ApiProblem;
import org.dogworld.shared.Media;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class HealthCardTest {

    // 24 Dec 2026, afternoon in India.
    private static final Clock NOW = Clock.fixed(Instant.parse("2026-12-24T10:00:00Z"), ZoneOffset.UTC);
    private static final LocalDate TODAY = LocalDate.parse("2026-12-24");
    private static final long OWNER = 5L;

    private final DogRepository dogs = mock();
    private final Media media = mock();
    private final HealthCard cards = new HealthCard(dogs, media, NOW, 30, 2);

    @Test
    void someoneElsesDogAnswersNotFound() {
        when(dogs.findByIdAndOwnerUserIdAndKind(9L, OWNER, "OWNED")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> cards.get(OWNER, 9L))
                .isInstanceOfSatisfying(ApiProblem.class, e -> assertThat(e.code()).isEqualTo("dog.unknown"));
        assertThatThrownBy(() -> cards.delete(OWNER, 9L)).isInstanceOf(ApiProblem.class);
    }

    @Test
    void savingADogStoresHealthWithSnakeCaseKeysAndTheEarliestNextDue() {
        when(dogs.save(any())).thenAnswer(call -> withId(call.getArgument(0)));
        var health = new HealthCard.Health(
                List.of(new HealthCard.Vaccination("Rabies", TODAY.minusYears(1), TODAY.plusDays(10), "Dr Rao")),
                List.of(new HealthCard.Parasite("DEWORMING", "Drontal", TODAY.minusMonths(3), TODAY.plusDays(3))),
                List.of("Chicken"), List.of(), List.of(), List.of(), null, null);

        var view = cards.create(OWNER, form("Bruno", health));

        assertThat(view.nextDue()).isEqualTo(TODAY.plusDays(3));
        assertThat(view.health().allergies()).containsExactly("Chicken");
        assertThat(view.health().vaccinations().getFirst().givenOn()).isEqualTo(TODAY.minusYears(1));
        verify(dogs).save(argThat(dog -> {
            @SuppressWarnings("unchecked")
            var vaccines = (List<Map<String, Object>>) dog.getHealth().get("vaccinations");
            return vaccines.getFirst().containsKey("given_on") && vaccines.getFirst().containsKey("next_due")
                    && dog.getOwnerUserId() == OWNER;
        }));
    }

    @Test
    void anOldDoseNoLongerCountsOnceTheNextDoseIsRecorded() {
        var health = new HealthCard.Health(List.of(
                new HealthCard.Vaccination("Rabies", TODAY.minusYears(2), TODAY.minusYears(1), null),
                new HealthCard.Vaccination("rabies", TODAY.minusYears(1), TODAY.plusMonths(11), null)),
                List.of(), List.of(), List.of(), List.of(), List.of(), null, null);

        assertThat(HealthCard.nextDue(health)).isEqualTo(TODAY.plusMonths(11));
    }

    @Test
    void dueSoonListsOverdueAndUpcomingWithinTheWindowOnly() {
        Dog bruno = stored("Bruno", new HealthCard.Health(
                List.of(new HealthCard.Vaccination("DHPPi", TODAY.minusYears(1), TODAY.minusDays(2), null),
                        new HealthCard.Vaccination("Rabies", TODAY.minusYears(1), TODAY.plusDays(60), null)),
                List.of(new HealthCard.Parasite("TICK_FLEA", "Spot-on", TODAY.minusDays(20), TODAY.plusDays(10))),
                List.of(), List.of(), List.of(), List.of(), null, null));
        when(dogs.findByOwnerUserIdAndKindOrderByName(OWNER, "OWNED")).thenReturn(List.of(bruno));

        var due = cards.dueSoon(OWNER);

        assertThat(due).extracting(HealthCard.Due::name).containsExactly("DHPPi", "Spot-on");
        assertThat(due.getFirst().overdue()).isTrue();
        assertThat(due.getLast().overdue()).isFalse();
        assertThat(due.getLast().kind()).isEqualTo("TICK_FLEA");
    }

    @Test
    void anAccountCannotKeepMoreDogsThanTheSettingAllows() {
        when(dogs.countByOwnerUserIdAndKind(OWNER, "OWNED")).thenReturn(2L);

        assertThatThrownBy(() -> cards.create(OWNER, form("Third", HealthCard.Health.empty())))
                .isInstanceOfSatisfying(ApiProblem.class, e -> assertThat(e.code()).isEqualTo("dogs.too_many"));
        verify(dogs, never()).save(any());
    }

    @Test
    void erasingBlanksEveryPersonalFieldAndMarksTheDogDeleted() {
        Dog bruno = stored("Bruno", HealthCard.Health.empty());
        ReflectionTestUtils.setField(bruno, "microchip", "985112000000001");
        when(dogs.findByOwnerUserIdAndKindOrderByName(OWNER, "OWNED")).thenReturn(List.of(bruno));

        assertThat(cards.eraseAll(OWNER, NOW.instant())).isEqualTo(1);

        assertThat(bruno.getName()).isEqualTo("Deleted");
        assertThat(bruno.getMicrochip()).isNull();
        assertThat(bruno.getHealth()).isEmpty();
        assertThat(bruno.getDeletedAt()).isEqualTo(NOW.instant());
        assertThat(bruno.getDeletedBy()).isEqualTo(OWNER);
    }

    /** One of the owner's dogs, stored and found by id 1. */
    private Dog owned(String name) {
        Dog dog = stored(name, HealthCard.Health.empty());
        when(dogs.findByIdAndOwnerUserIdAndKind(1L, OWNER, "OWNED")).thenReturn(Optional.of(dog));
        return dog;
    }

    /** A dog as the service would have stored it. */
    private Dog stored(String name, HealthCard.Health health) {
        AtomicReference<Dog> saved = new AtomicReference<>();
        when(dogs.save(any())).thenAnswer(call -> {
            saved.set(withId(call.getArgument(0)));
            return saved.get();
        });
        cards.create(OWNER, form(name, health));
        return saved.get();
    }

    /** The database gives every new row an id. */
    private static Dog withId(Dog dog) {
        ReflectionTestUtils.setField(dog, "id", 1L);
        return dog;
    }

    @Test
    void aPhotoCannotBeAddedToSomeoneElsesDogAndNothingIsStored() {
        when(dogs.findByIdAndOwnerUserIdAndKind(9L, OWNER, "OWNED")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> cards.changePhoto(OWNER, 9L, new byte[] {1, 2, 3}))
                .isInstanceOfSatisfying(ApiProblem.class, e -> assertThat(e.code()).isEqualTo("dog.unknown"));
        verifyNoInteractions(media);
    }

    @Test
    void someoneElsesDogPhotoCannotBeRead() {
        when(dogs.findByIdAndOwnerUserIdAndKind(9L, OWNER, "OWNED")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> cards.photo(OWNER, 9L))
                .isInstanceOfSatisfying(ApiProblem.class, e -> assertThat(e.code()).isEqualTo("dog.unknown"));
        verifyNoInteractions(media);
    }

    @Test
    void aNewPhotoReplacesTheOldOneAndTheOldOneIsForgotten() {
        Dog dog = owned("Bruno");
        dog.changePhoto(40L);
        byte[] upload = {1, 2, 3};
        when(media.storePhoto(upload, OWNER)).thenReturn(41L);

        var view = cards.changePhoto(OWNER, 1L, upload);

        assertThat(view.photoMediaId()).isEqualTo(41L);
        verify(media).forget(40L, OWNER);
    }

    @Test
    void removingThePhotoForgetsItAndTheDogHasNone() {
        Dog dog = owned("Bruno");
        dog.changePhoto(40L);

        var view = cards.removePhoto(OWNER, 1L);

        assertThat(view.photoMediaId()).isNull();
        verify(media).forget(40L, OWNER);
    }

    @Test
    void aDogWithoutAPhotoAnswersNotFoundForThePhoto() {
        owned("Bruno");

        assertThatThrownBy(() -> cards.photo(OWNER, 1L))
                .isInstanceOfSatisfying(ApiProblem.class, e -> assertThat(e.code()).isEqualTo("photo.unknown"));
    }

    @Test
    void savingTheFormNeverChangesThePhoto() {
        Dog dog = owned("Bruno");
        dog.changePhoto(40L);

        var view = cards.update(OWNER, 1L, form("Bruno", HealthCard.Health.empty()));

        assertThat(view.photoMediaId()).isEqualTo(40L);
    }

    @Test
    void deletingADogOrTheAccountForgetsTheDogsPhoto() {
        Dog dog = owned("Bruno");
        dog.changePhoto(40L);
        when(dogs.findByOwnerUserIdAndKindOrderByName(OWNER, "OWNED")).thenReturn(List.of(dog));

        cards.eraseAll(OWNER, NOW.instant());

        verify(media).forget(40L, OWNER);
        assertThat(dog.getPhotoMediaId()).isNull();
    }

    private static HealthCard.DogForm form(String name, HealthCard.Health health) {
        return new HealthCard.DogForm(name, "Indie", "indie", "MALE", TODAY.minusYears(3), true, true, null, "Brown",
                "Bengaluru", health);
    }
}
