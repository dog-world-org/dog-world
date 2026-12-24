package org.dogworld.healthcard;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import org.dogworld.shared.ApiProblem;
import org.dogworld.shared.Media;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.json.JsonMapper;

/**
 * Health Cards: a signed-in person's own dogs. Every method takes the owner's user id from the access token and
 * only ever finds that person's dogs, so nobody, not even an OWNER, can read someone else's card. A dog that
 * belongs to someone else answers "not found", so ids cannot be probed.
 */
@Service
@Transactional
public class HealthCard {

    private static final ZoneId INDIA = ZoneId.of("Asia/Kolkata");
    private static final String OWNED = "OWNED";

    public record Vaccination(@NotBlank @Size(max = 80) String name, @NotNull @PastOrPresent LocalDate givenOn,
            LocalDate nextDue, @Size(max = 120) String vet) {
    }

    public record Parasite(@NotNull @Pattern(regexp = "DEWORMING|TICK_FLEA") String type,
            @NotBlank @Size(max = 80) String product, @NotNull @PastOrPresent LocalDate givenOn, LocalDate nextDue) {
    }

    public record Medicine(@NotBlank @Size(max = 80) String name, @Size(max = 80) String dose, LocalDate from,
            LocalDate to) {
    }

    public record Weight(@NotNull @PastOrPresent LocalDate date,
            @NotNull @DecimalMin("0.1") @DecimalMax("150") Double kg) {
    }

    public record Vet(@Size(max = 80) String name, @Size(max = 120) String clinic,
            @Pattern(regexp = "[0-9 +()-]{0,20}") String phone) {
    }

    public record Contact(@Size(max = 80) String name, @Pattern(regexp = "[0-9 +()-]{0,20}") String phone) {
    }

    /** Stored in dog.health with snake_case keys. */
    public record Health(
            @NotNull @Size(max = 100) List<@Valid Vaccination> vaccinations,
            @NotNull @Size(max = 100) List<@Valid Parasite> parasites,
            @NotNull @Size(max = 30) List<@NotBlank @Size(max = 80) String> allergies,
            @NotNull @Size(max = 30) List<@NotBlank @Size(max = 120) String> conditions,
            @NotNull @Size(max = 30) List<@Valid Medicine> medicines,
            @NotNull @Size(max = 300) List<@Valid Weight> weights,
            @Valid Vet vet,
            @Valid Contact emergencyContact) {

        static Health empty() {
            return new Health(List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), null, null);
        }
    }

    public record DogForm(
            @NotBlank @Size(max = 60) String name,
            @Size(max = 80) String breed,
            @Pattern(regexp = "[a-z0-9-]{1,80}") String breedSlug,
            @Pattern(regexp = "MALE|FEMALE") String sex,
            @PastOrPresent LocalDate birthDate,
            boolean birthDateIsApprox,
            boolean sterilised,
            @Pattern(regexp = "[A-Za-z0-9 -]{0,30}") String microchip,
            @Size(max = 60) String colour,
            @Size(max = 60) String city,
            @NotNull @Valid Health health) {
    }

    public record DogView(long id, String name, String breed, String breedSlug, String sex, LocalDate birthDate,
            boolean birthDateIsApprox, boolean sterilised, String microchip, String colour, String city,
            Long photoMediaId, Health health, LocalDate nextDue, Instant updatedAt) {
    }

    /** What is due: a vaccine or a parasite treatment. overdue when the date has passed. */
    public record Due(long dogId, String dogName, String kind, String name, LocalDate dueOn, boolean overdue) {
    }

    private static final TypeReference<Map<String, Object>> MAP = new TypeReference<>() {
    };

    /** The JSON column keeps the plan's snake_case names (given_on, next_due); the API uses camelCase. */
    private final JsonMapper snakeCase = JsonMapper.builder()
            .propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE)
            .findAndAddModules()
            .build();

    private final DogRepository dogs;
    private final Media media;
    private final Clock clock;
    private final int dueSoonDays;
    private final int maxDogs;

    HealthCard(DogRepository dogs, Media media, Clock clock,
            @Value("${dogworld.health-card.due-soon-days:30}") int dueSoonDays,
            @Value("${dogworld.health-card.max-dogs:20}") int maxDogs) {
        this.dogs = dogs;
        this.media = media;
        this.clock = clock;
        this.dueSoonDays = dueSoonDays;
        this.maxDogs = maxDogs;
    }

    @Transactional(readOnly = true)
    public List<DogView> list(long ownerId) {
        return dogs.findByOwnerUserIdAndKindOrderByName(ownerId, OWNED).stream().map(this::view).toList();
    }

    @Transactional(readOnly = true)
    public DogView get(long ownerId, long dogId) {
        return view(find(ownerId, dogId));
    }

    public DogView create(long ownerId, DogForm form) {
        if (dogs.countByOwnerUserIdAndKind(ownerId, OWNED) >= maxDogs) {
            throw ApiProblem.badRequest("dogs.too_many", "One account can keep up to " + maxDogs + " dogs.");
        }
        Dog dog = new Dog(ownerId, form.name());
        apply(dog, form);
        return view(dogs.save(dog));
    }

    public DogView update(long ownerId, long dogId, DogForm form) {
        Dog dog = find(ownerId, dogId);
        apply(dog, form);
        return view(dogs.save(dog));
    }

    public void delete(long ownerId, long dogId) {
        Dog dog = find(ownerId, dogId);
        media.forget(dog.getPhotoMediaId(), ownerId);
        dog.markDeleted(ownerId, clock.instant());
    }

    /**
     * A new photo for one of the person's own dogs. The photo is only ever set here, after the dog is found
     * among the owner's dogs, so nobody can attach (or see) a picture through someone else's dog.
     */
    public DogView changePhoto(long ownerId, long dogId, byte[] upload) {
        Dog dog = find(ownerId, dogId);
        Long old = dog.getPhotoMediaId();
        dog.changePhoto(media.storePhoto(upload, ownerId));
        media.forget(old, ownerId);
        return view(dogs.save(dog));
    }

    public DogView removePhoto(long ownerId, long dogId) {
        Dog dog = find(ownerId, dogId);
        media.forget(dog.getPhotoMediaId(), ownerId);
        dog.changePhoto(null);
        return view(dogs.save(dog));
    }

    /** The photo of one of the person's own dogs. */
    @Transactional(readOnly = true)
    public Media.Stored photo(long ownerId, long dogId) {
        Long id = find(ownerId, dogId).getPhotoMediaId();
        if (id == null) {
            throw ApiProblem.notFound("photo.unknown", "This dog has no photo.");
        }
        return media.read(id);
    }

    /** Vaccines and treatments due within the setting's days (30), overdue ones first. */
    @Transactional(readOnly = true)
    public List<Due> dueSoon(long ownerId) {
        LocalDate today = LocalDate.ofInstant(clock.instant(), INDIA);
        LocalDate until = today.plusDays(dueSoonDays);
        List<Due> due = new ArrayList<>();
        for (Dog dog : dogs.findByOwnerUserIdAndKindOrderByName(ownerId, OWNED)) {
            if (dog.getNextDueDate() == null || dog.getNextDueDate().isAfter(until)) {
                continue;
            }
            Health health = health(dog);
            for (Vaccination v : latestOnly(health.vaccinations())) {
                add(due, dog, "VACCINATION", v.name(), v.nextDue(), today, until);
            }
            for (Parasite p : latestParasites(health.parasites())) {
                add(due, dog, p.type(), p.product(), p.nextDue(), today, until);
            }
        }
        due.sort(Comparator.comparing(Due::dueOn).thenComparing(Due::dogName));
        return due;
    }

    /** For "download my data". */
    @Transactional(readOnly = true)
    public List<DogView> export(long ownerId) {
        return list(ownerId);
    }

    /** For "delete my account": every dog of the person is blanked and marked deleted. */
    public int eraseAll(long ownerId, Instant now) {
        List<Dog> owned = dogs.findByOwnerUserIdAndKindOrderByName(ownerId, OWNED);
        owned.forEach(dog -> {
            media.forget(dog.getPhotoMediaId(), ownerId);
            dog.erase(ownerId, now);
        });
        return owned.size();
    }

    private void apply(Dog dog, DogForm form) {
        Health health = form.health();
        dog.change(form, snakeCase.convertValue(health, MAP), nextDue(health));
    }

    /**
     * The earliest date anything is due, kept in its own indexed column so the due-soon list needs no JSON
     * scan. Only the latest record of each vaccine and of each kind of treatment counts: an old record's
     * "next due" was replaced when the next dose was given.
     */
    static LocalDate nextDue(Health health) {
        return Stream.concat(
                        latestOnly(health.vaccinations()).stream().map(Vaccination::nextDue),
                        latestParasites(health.parasites()).stream().map(Parasite::nextDue))
                .filter(Objects::nonNull)
                .min(Comparator.naturalOrder())
                .orElse(null);
    }

    private static List<Vaccination> latestOnly(List<Vaccination> vaccinations) {
        return vaccinations.stream()
                .collect(java.util.stream.Collectors.toMap(v -> v.name().strip().toLowerCase(), v -> v,
                        (a, b) -> a.givenOn().isAfter(b.givenOn()) ? a : b))
                .values().stream().toList();
    }

    private static List<Parasite> latestParasites(List<Parasite> parasites) {
        return parasites.stream()
                .collect(java.util.stream.Collectors.toMap(Parasite::type, p -> p,
                        (a, b) -> a.givenOn().isAfter(b.givenOn()) ? a : b))
                .values().stream().toList();
    }

    private static void add(List<Due> due, Dog dog, String kind, String name, LocalDate on, LocalDate today,
            LocalDate until) {
        if (on != null && !on.isAfter(until)) {
            due.add(new Due(dog.getId(), dog.getName(), kind, name, on, on.isBefore(today)));
        }
    }

    private Dog find(long ownerId, long dogId) {
        return dogs.findByIdAndOwnerUserIdAndKind(dogId, ownerId, OWNED)
                .orElseThrow(() -> ApiProblem.notFound("dog.unknown", "There is no such dog on your account."));
    }

    private Health health(Dog dog) {
        if (dog.getHealth() == null || dog.getHealth().isEmpty()) {
            return Health.empty();
        }
        Health stored = snakeCase.convertValue(dog.getHealth(), Health.class);
        return new Health(orEmpty(stored.vaccinations()), orEmpty(stored.parasites()), orEmpty(stored.allergies()),
                orEmpty(stored.conditions()), orEmpty(stored.medicines()), orEmpty(stored.weights()), stored.vet(),
                stored.emergencyContact());
    }

    private DogView view(Dog dog) {
        return new DogView(dog.getId(), dog.getName(), dog.getBreed(), dog.getBreedSlug(), dog.getSex(),
                dog.getBirthDate(), dog.isBirthDateIsApprox(), dog.isSterilised(), dog.getMicrochip(), dog.getColour(),
                dog.getCity(), dog.getPhotoMediaId(), health(dog), dog.getNextDueDate(), dog.getUpdatedAt());
    }

    private static <T> List<T> orEmpty(List<T> list) {
        return list == null ? List.of() : list;
    }
}
