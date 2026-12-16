package edu.sst.campusequipmentlending.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.LinkedHashSet;
import java.util.Set;
import org.hibernate.annotations.BatchSize;

@Entity
@Table(name = "equipment_items")
public class EquipmentItem {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "asset_name", nullable = false, length = 150)
	private String assetName;

	@Column(name = "description", nullable = false, length = 2000)
	private String description;

	@ElementCollection
	@CollectionTable(name = "equipment_item_tags", joinColumns = @JoinColumn(name = "equipment_item_id"))
	@Column(name = "tag", nullable = false, length = 100)
	@BatchSize(size = 50)
	private Set<String> tags = new LinkedHashSet<>();

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "owner_id", nullable = false)
	private LendingDeskProfile owner;

	public EquipmentItem() {
	}

	public Long getId() {
		return id;
	}

	public String getAssetName() {
		return assetName;
	}

	public void setAssetName(String assetName) {
		this.assetName = assetName;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public Set<String> getTags() {
		return tags;
	}

	public void setTags(Set<String> tags) {
		this.tags = tags == null ? new LinkedHashSet<>() : new LinkedHashSet<>(tags);
	}

	public LendingDeskProfile getOwner() {
		return owner;
	}

	public void setOwner(LendingDeskProfile owner) {
		this.owner = owner;
	}
}
