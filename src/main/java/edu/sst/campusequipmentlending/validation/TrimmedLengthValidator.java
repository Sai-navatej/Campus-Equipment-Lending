package edu.sst.campusequipmentlending.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class TrimmedLengthValidator implements ConstraintValidator<TrimmedLength, String> {

	private int min;
	private int max;

	@Override
	public void initialize(TrimmedLength annotation) {
		this.min = annotation.min();
		this.max = annotation.max();
	}

	@Override
	public boolean isValid(String value, ConstraintValidatorContext context) {
		if (value == null || value.isBlank()) {
			return true;
		}
		int trimmedLength = value.trim().length();
		return trimmedLength >= min && trimmedLength <= max;
	}
}
