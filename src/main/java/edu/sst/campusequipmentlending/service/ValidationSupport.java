package edu.sst.campusequipmentlending.service;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

final class ValidationSupport {

	private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

	private ValidationSupport() {
	}

	static String requireNonBlank(String value, String fieldName, int maxLength) {
		if (value == null || value.isBlank()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, fieldName + " must not be null or blank");
		}
		String trimmed = value.trim();
		if (trimmed.length() > maxLength) {
			throw new ResponseStatusException(
					HttpStatus.BAD_REQUEST,
					fieldName + " must be at most " + maxLength + " characters"
			);
		}
		return trimmed;
	}

	static String requireValidEmail(String email) {
		String trimmed = requireNonBlank(email, "Contact email", 255);
		if (!EMAIL_PATTERN.matcher(trimmed).matches()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Contact email must be a valid email address");
		}
		return trimmed;
	}

	static Set<String> normalizeTags(List<String> tags) {
		Set<String> normalized = new LinkedHashSet<>();
		if (tags == null) {
			return normalized;
		}
		Set<String> seenLower = new HashSet<>();
		for (String rawTag : tags) {
			String trimmed = requireNonBlank(rawTag, "Tag", 100);
			String lower = trimmed.toLowerCase(Locale.ROOT);
			if (seenLower.add(lower)) {
				normalized.add(trimmed);
			}
		}
		return normalized;
	}

	static String requireSearchTag(String tag) {
		return requireNonBlank(tag, "Search tag", 100);
	}

	static Long requirePositiveId(Long id, String fieldName) {
		if (id == null || id <= 0) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, fieldName + " must be a positive number");
		}
		return id;
	}
}
