package edu.sst.campusequipmentlending.repository;

import edu.sst.campusequipmentlending.entity.EquipmentItem;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EquipmentItemRepository extends JpaRepository<EquipmentItem, Long> {

	@Query("SELECT DISTINCT e FROM EquipmentItem e JOIN e.tags t WHERE LOWER(t) = LOWER(:tag)")
	List<EquipmentItem> findDistinctByTag(@Param("tag") String tag);

	@Query("SELECT e FROM EquipmentItem e WHERE e.owner.id = :ownerId")
	List<EquipmentItem> findByOwner_Id(@Param("ownerId") Long ownerId);
}
