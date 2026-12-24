package org.dogworld.healthcard;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

interface DogRepository extends JpaRepository<Dog, Long> {

    List<Dog> findByOwnerUserIdAndKindOrderByName(long ownerUserId, String kind);

    Optional<Dog> findByIdAndOwnerUserIdAndKind(long id, long ownerUserId, String kind);

    long countByOwnerUserIdAndKind(long ownerUserId, String kind);
}
