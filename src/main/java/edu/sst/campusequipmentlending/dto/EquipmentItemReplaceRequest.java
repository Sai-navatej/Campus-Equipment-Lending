package edu.sst.campusequipmentlending.dto;

import edu.sst.campusequipmentlending.validation.TrimmedLength;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

public class EquipmentItemReplaceRequest {

	@NotBlank(message = "Asset name is required")
	@TrimmedLength(min = 2, max = 100, message = "Asset name must be between 2 and 100 characters after trimming")
	private String assetName;

	@NotBlank(message = "Description is required")
	@TrimmedLength(min = 5, max = 1000, message = "Description must be between 5 and 1000 characters after trimming")
	private String description;

	@NotNull(message = "Tags array is required")
	@Size(max = 10, message = "At most 10 tags are allowed")
	private List<
			@NotBlank(message = "Tag must not be blank")
			@TrimmedLength(min = 1, max = 40, message = "Each tag must be between 1 and 40 characters after trimming")
			String> tags;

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
