package edu.sst.campusequipmentlending.dto;

import edu.sst.campusequipmentlending.validation.TrimmedLength;
import edu.sst.campusequipmentlending.validation.ValidProfilePatch;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

@ValidProfilePatch
public class LendingDeskProfilePatchRequest {

	@Pattern(regexp = ".*\\S.*", flags = Pattern.Flag.DOTALL, message = "Desk name must not be blank")
	@TrimmedLength(min = 2, max = 100, message = "Desk name must be between 2 and 100 characters after trimming")
	private String deskName;
	private boolean deskNameSet;

	@Pattern(regexp = ".*\\S.*", flags = Pattern.Flag.DOTALL, message = "Contact email must not be blank")
	@Email(regexp = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$", message = "Contact email must be a valid email address")
	@Size(max = 254, message = "Contact email must be at most 254 characters")
	private String email;
	private boolean emailSet;

	@Pattern(regexp = ".*\\S.*", flags = Pattern.Flag.DOTALL, message = "Equipment summary must not be blank")
	@TrimmedLength(
			min = 5,
			max = 1000,
			message = "Equipment summary must be between 5 and 1000 characters after trimming"
	)
	private String equipmentSummary;
	private boolean equipmentSummarySet;

	@Size(max = 10, message = "At most 10 tags are allowed")
	private List<
			@NotBlank(message = "Tag must not be blank")
			@TrimmedLength(min = 1, max = 40, message = "Each tag must be between 1 and 40 characters after trimming")
			String> tags;
	private boolean tagsSet;

	public String getDeskName() {
		return deskName;
	}

	public void setDeskName(String deskName) {
		this.deskName = deskName;
		this.deskNameSet = true;
	}

	public boolean isDeskNameSet() {
		return deskNameSet;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
		this.emailSet = true;
	}

	public boolean isEmailSet() {
		return emailSet;
	}

	public String getEquipmentSummary() {
		return equipmentSummary;
	}

	public void setEquipmentSummary(String equipmentSummary) {
		this.equipmentSummary = equipmentSummary;
		this.equipmentSummarySet = true;
	}

	public boolean isEquipmentSummarySet() {
		return equipmentSummarySet;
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
}
