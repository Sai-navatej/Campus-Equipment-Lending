package edu.sst.campusequipmentlending.dto;

import edu.sst.campusequipmentlending.validation.TrimmedLength;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public class LendingDeskProfileReplaceRequest {

	@NotBlank(message = "Desk name is required")
	@TrimmedLength(min = 2, max = 100, message = "Desk name must be between 2 and 100 characters after trimming")
	private String deskName;

	@NotBlank(message = "Contact email is required")
	@Email(regexp = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$", message = "Contact email must be a valid email address")
	@Size(max = 254, message = "Contact email must be at most 254 characters")
	private String email;

	@NotBlank(message = "Equipment summary is required")
	@TrimmedLength(
			min = 5,
			max = 1000,
			message = "Equipment summary must be between 5 and 1000 characters after trimming"
	)
	private String equipmentSummary;

	@NotNull(message = "Tags array is required")
	@Size(max = 10, message = "At most 10 tags are allowed")
	private List<
			@NotBlank(message = "Tag must not be blank")
			@TrimmedLength(min = 1, max = 40, message = "Each tag must be between 1 and 40 characters after trimming")
			String> tags;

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

	public List<String> getTags() {
		return tags;
	}

	public void setTags(List<String> tags) {
		this.tags = tags;
	}
}
