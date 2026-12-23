package edu.sst.campusequipmentlending.validation;

import edu.sst.campusequipmentlending.dto.LendingDeskProfilePatchRequest;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class ValidProfilePatchValidator
		implements ConstraintValidator<ValidProfilePatch, LendingDeskProfilePatchRequest> {

	@Override
	public boolean isValid(LendingDeskProfilePatchRequest request, ConstraintValidatorContext context) {
		if (request == null) {
			return true;
		}
		context.disableDefaultConstraintViolation();
		boolean valid = true;
		valid &= PatchValidationSupport.rejectExplicitNull(
				request.isDeskNameSet(), request.getDeskName(), "deskName", "Desk name must not be null", context);
		valid &= PatchValidationSupport.rejectExplicitNull(
				request.isEmailSet(), request.getEmail(), "email", "Contact email must not be null", context);
		valid &= PatchValidationSupport.rejectExplicitNull(
				request.isEquipmentSummarySet(),
				request.getEquipmentSummary(),
				"equipmentSummary",
				"Equipment summary must not be null",
				context
		);
		valid &= PatchValidationSupport.rejectExplicitNull(
				request.isTagsSet(), request.getTags(), "tags", "Tags array must not be null", context);
		return valid;
	}
}
