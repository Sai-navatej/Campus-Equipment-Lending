package edu.sst.campusequipmentlending.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.hibernate.annotations.BatchSize;

@Entity
@Table(name = "lending_desk_profiles")
public class LendingDeskProfile {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "desk_name", nullable = false, length = 150)
	private String deskName;

	@Column(name = "email", nullable = false, unique = true, length = 255)
	private String email;

	@Column(name = "equipment_summary", nullable = false, length = 2000)
	private String equipmentSummary;

	@ElementCollection
	@CollectionTable(name = "lending_desk_profile_tags", joinColumns = @JoinColumn(name = "profile_id"))
	@Column(name = "tag", nullable = false, length = 100)
	@BatchSize(size = 50)
	private Set<String> tags = new LinkedHashSet<>();

	@OneToMany(mappedBy = "owner")
	private List<EquipmentItem> equipmentItems = new ArrayList<>();

	public LendingDeskProfile() {
	}

	public Long getId() {
		return id;
	}

	public String getDeskName() {
		return deskName;
	}

	public void setDeskName(String deskName) {
		this.deskName = deskName;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public String getEquipmentSummary() {
		return equipmentSummary;
	}

	public void setEquipmentSummary(String equipmentSummary) {
		this.equipmentSummary = equipmentSummary;
	}

	public Set<String> getTags() {
		return tags;
	}

	public void setTags(Set<String> tags) {
		this.tags = tags == null ? new LinkedHashSet<>() : new LinkedHashSet<>(tags);
	}

	public List<EquipmentItem> getEquipmentItems() {
		return equipmentItems;
	}
}
