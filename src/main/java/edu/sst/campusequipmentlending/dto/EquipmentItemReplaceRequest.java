package edu.sst.campusequipmentlending.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

public class EquipmentItemReplaceRequest {

	@NotBlank(message = "Asset name is required")
	@Size(max = 150, message = "Asset name must be at most 150 characters")
	private String assetName;

	@NotBlank(message = "Description is required")
	@Size(max = 2000, message = "Description must be at most 2000 characters")
	private String description;

	private List<String> tags;

	@NotNull(message = "Owner ID is required")
	@Positive(message = "Owner ID must be a positive number")
	private Long ownerId;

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

	public List<String> getTags() {
		return tags;
	}

	public void setTags(List<String> tags) {
		this.tags = tags;
	}

	public Long getOwnerId() {
		return ownerId;
	}

	public void setOwnerId(Long ownerId) {
		this.ownerId = ownerId;
	}
}
