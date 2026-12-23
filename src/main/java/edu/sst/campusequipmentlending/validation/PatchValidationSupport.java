package edu.sst.campusequipmentlending.validation;

import jakarta.validation.ConstraintValidatorContext;

final class PatchValidationSupport {

	private PatchValidationSupport() {
	}

	static boolean rejectExplicitNull(
			boolean isSet,
			Object value,
			String fieldName,
			String message,
			ConstraintValidatorContext context
	) {
		if (!isSet || value != null) {
			return true;
		}
		context.buildConstraintViolationWithTemplate(message)
				.addPropertyNode(fieldName)
				.addConstraintViolation();
		return false;
	}
}
