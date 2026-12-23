package edu.sst.campusequipmentlending.repository;

import edu.sst.campusequipmentlending.entity.LendingDeskProfile;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LendingDeskProfileRepository extends JpaRepository<LendingDeskProfile, Long> {

	Optional<LendingDeskProfile> findByEmailIgnoreCase(String email);

	@Query(
			value = "SELECT DISTINCT p FROM LendingDeskProfile p JOIN p.tags t WHERE LOWER(t) = LOWER(:tag)",
			countQuery = "SELECT COUNT(DISTINCT p) FROM LendingDeskProfile p JOIN p.tags t WHERE LOWER(t) = LOWER(:tag)"
	)
	Page<LendingDeskProfile> findDistinctByTag(@Param("tag") String tag, Pageable pageable);
}
