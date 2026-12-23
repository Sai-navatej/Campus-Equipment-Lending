package edu.sst.campusequipmentlending.service;

import edu.sst.campusequipmentlending.exception.InvalidRequestException;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

final class ValidationSupport {

	private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

	private ValidationSupport() {
	}

	static String requireTrimmedLength(String value, String fieldName, int minLength, int maxLength) {
		if (value == null || value.isBlank()) {
			throw new InvalidRequestException(fieldName + " must not be null or blank");
		}
		String trimmed = value.trim();
		if (trimmed.length() < minLength || trimmed.length() > maxLength) {
			throw new InvalidRequestException(
					fieldName + " must be between " + minLength + " and " + maxLength + " characters after trimming"
			);
		}
		return trimmed;
	}

	static String requireValidEmail(String email) {
		if (email == null || email.isBlank()) {
			throw new InvalidRequestException("Contact email must not be null or blank");
		}
		if (email.length() > 254 || !EMAIL_PATTERN.matcher(email).matches()) {
			throw new InvalidRequestException("Contact email must be a valid email address of at most 254 characters");
		}
		return email;
	}

	static Set<String> normalizeTags(List<String> tags) {
		if (tags == null) {
			throw new InvalidRequestException("Tags array must not be null");
		}
		if (tags.size() > 10) {
			throw new InvalidRequestException("At most 10 tags are allowed");
		}
		Set<String> normalized = new LinkedHashSet<>();
		Set<String> seenLower = new HashSet<>();
		for (String rawTag : tags) {
			String trimmed = requireTrimmedLength(rawTag, "Tag", 1, 40);
			String lower = trimmed.toLowerCase(Locale.ROOT);
			if (seenLower.add(lower)) {
				normalized.add(trimmed);
			}
		}
		return normalized;
	}

	static String requireSearchTag(String tag) {
		return requireTrimmedLength(tag, "Search tag", 1, 40);
	}

	static Long requirePositiveId(Long id, String fieldName) {
		if (id == null || id <= 0) {
			throw new InvalidRequestException(fieldName + " must be a positive number");
		}
		return id;
	}

	static Pageable createPageable(int page, int size) {
		if (page < 0) {
			throw new InvalidRequestException("Page index must be at least 0");
		}
		if (size < 1 || size > 100) {
			throw new InvalidRequestException("Page size must be between 1 and 100");
		}
		return PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id"));
	}
}
