package edu.sst.campusequipmentlending.dto;

import edu.sst.campusequipmentlending.validation.TrimmedLength;
import edu.sst.campusequipmentlending.validation.ValidEquipmentItemPatch;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

@ValidEquipmentItemPatch
public class EquipmentItemPatchRequest {

	@Pattern(regexp = ".*\\S.*", flags = Pattern.Flag.DOTALL, message = "Asset name must not be blank")
	@TrimmedLength(min = 2, max = 100, message = "Asset name must be between 2 and 100 characters after trimming")
	private String assetName;
	private boolean assetNameSet;

	@Pattern(regexp = ".*\\S.*", flags = Pattern.Flag.DOTALL, message = "Description must not be blank")
	@TrimmedLength(min = 5, max = 1000, message = "Description must be between 5 and 1000 characters after trimming")
	private String description;
	private boolean descriptionSet;

	@Size(max = 10, message = "At most 10 tags are allowed")
	private List<
			@NotBlank(message = "Tag must not be blank")
			@TrimmedLength(min = 1, max = 40, message = "Each tag must be between 1 and 40 characters after trimming")
			String> tags;
	private boolean tagsSet;

	@Positive(message = "Owner ID must be a positive number")
	private Long ownerId;
	private boolean ownerIdSet;

	public String getAssetName() {
		return assetName;
	}

	public void setAssetName(String assetName) {
		this.assetName = assetName;
		this.assetNameSet = true;
	}

	public boolean isAssetNameSet() {
		return assetNameSet;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
		this.descriptionSet = true;
	}

	public boolean isDescriptionSet() {
		return descriptionSet;
	}

	public List<String> getTags() {
		return tags;
	}

	public void setTags(List<String> tags) {
		this.tags = tags;
		this.tagsSet = true;
	}

	public boolean isTagsSet() {
		return tagsSet;
	}

	public Long getOwnerId() {
		return ownerId;
	}

	public void setOwnerId(Long ownerId) {
		this.ownerId = ownerId;
		this.ownerIdSet = true;
	}

	public boolean isOwnerIdSet() {
		return ownerIdSet;
	}
}
