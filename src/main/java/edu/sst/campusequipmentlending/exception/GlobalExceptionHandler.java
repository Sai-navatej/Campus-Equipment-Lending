package edu.sst.campusequipmentlending.exception;

import edu.sst.campusequipmentlending.dto.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
public class GlobalExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	@ExceptionHandler(LendingDeskProfileNotFoundException.class)
	public ResponseEntity<ErrorResponse> handleLendingDeskProfileNotFound(
			LendingDeskProfileNotFoundException ex,
			HttpServletRequest request
	) {
		return buildResponse(HttpStatus.NOT_FOUND, ex.getMessage(), request, Map.of());
	}

	@ExceptionHandler(EquipmentItemNotFoundException.class)
	public ResponseEntity<ErrorResponse> handleEquipmentItemNotFound(
			EquipmentItemNotFoundException ex,
			HttpServletRequest request
	) {
		return buildResponse(HttpStatus.NOT_FOUND, ex.getMessage(), request, Map.of());
	}

	@ExceptionHandler(DuplicateLendingDeskProfileEmailException.class)
	public ResponseEntity<ErrorResponse> handleDuplicateLendingDeskProfileEmail(
			DuplicateLendingDeskProfileEmailException ex,
			HttpServletRequest request
	) {
		return buildResponse(HttpStatus.CONFLICT, ex.getMessage(), request, Map.of());
	}

	@ExceptionHandler(InvalidRequestException.class)
	public ResponseEntity<ErrorResponse> handleInvalidRequest(
			InvalidRequestException ex,
			HttpServletRequest request
	) {
		return buildResponse(HttpStatus.BAD_REQUEST, ex.getMessage(), request, Map.of());
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ErrorResponse> handleBodyValidation(
			MethodArgumentNotValidException ex,
			HttpServletRequest request
	) {
		Map<String, String> errors = new LinkedHashMap<>();
		for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
			String message = fieldError.getDefaultMessage() != null ? fieldError.getDefaultMessage() : "Invalid value";
			errors.putIfAbsent(fieldError.getField(), message);
		}
		for (ObjectError objectError : ex.getBindingResult().getGlobalErrors()) {
			String message = objectError.getDefaultMessage() != null ? objectError.getDefaultMessage() : "Invalid value";
			errors.putIfAbsent(objectError.getObjectName(), message);
		}
		return buildResponse(HttpStatus.BAD_REQUEST, "Validation failed", request, errors);
	}

	@ExceptionHandler({ConstraintViolationException.class, HandlerMethodValidationException.class})
	public ResponseEntity<ErrorResponse> handleParameterValidation(
			Exception ex,
			HttpServletRequest request
	) {
		Map<String, String> errors = new LinkedHashMap<>();
		if (ex instanceof ConstraintViolationException cve) {
			for (ConstraintViolation<?> violation : cve.getConstraintViolations()) {
				String paramName = extractLeafName(violation.getPropertyPath());
				String message = violation.getMessage() != null ? violation.getMessage() : "Invalid parameter";
				errors.putIfAbsent(paramName, message);
			}
		} else if (ex instanceof HandlerMethodValidationException hmve) {
			for (ParameterValidationResult result : hmve.getParameterValidationResults()) {
				String paramName = result.getMethodParameter().getParameterName();
				if (paramName == null) {
					paramName = "parameter";
				}
				String message = result.getResolvableErrors().stream()
						.map(MessageSourceResolvable::getDefaultMessage)
						.filter(msg -> msg != null && !msg.isBlank())
						.findFirst()
						.orElse("Invalid parameter");
				errors.putIfAbsent(paramName, message);
			}
		}
		return buildResponse(HttpStatus.BAD_REQUEST, "Validation failed", request, errors);
	}

	@ExceptionHandler({
			HttpMessageNotReadableException.class,
			MethodArgumentTypeMismatchException.class,
			MissingServletRequestParameterException.class
	})
	public ResponseEntity<ErrorResponse> handleMalformedRequest(
			Exception ex,
			HttpServletRequest request
	) {
		if (ex instanceof MethodArgumentTypeMismatchException mismatch) {
			String paramName = mismatch.getName();
			return buildResponse(
					HttpStatus.BAD_REQUEST,
					"Invalid value for parameter '" + paramName + "'",
					request,
					Map.of(paramName, "Invalid parameter type")
			);
		}
		if (ex instanceof MissingServletRequestParameterException missing) {
			String paramName = missing.getParameterName();
			return buildResponse(
					HttpStatus.BAD_REQUEST,
					"Missing required parameter '" + paramName + "'",
					request,
					Map.of(paramName, "Required parameter is missing")
			);
		}
		return buildResponse(HttpStatus.BAD_REQUEST, "Malformed or unreadable request body", request, Map.of());
	}

	@ExceptionHandler({
			HttpRequestMethodNotSupportedException.class,
			HttpMediaTypeNotSupportedException.class,
			HttpMediaTypeNotAcceptableException.class,
			NoResourceFoundException.class,
			ErrorResponseException.class
	})
	public ResponseEntity<ErrorResponse> handleFrameworkHttpErrors(
			Exception ex,
			HttpServletRequest request
	) {
		if (ex instanceof org.springframework.web.ErrorResponse frameworkError) {
			int statusCode = frameworkError.getStatusCode().value();
			HttpStatus resolved = HttpStatus.resolve(statusCode);
			String message = frameworkError.getBody().getDetail() != null
					? frameworkError.getBody().getDetail()
					: (resolved != null ? resolved.getReasonPhrase() : "HTTP error");
			ErrorResponse body = new ErrorResponse(statusCode, message, request.getRequestURI(), Map.of());
			return ResponseEntity.status(statusCode).body(body);
		}
		return catchAll(ex, request);
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ErrorResponse> catchAll(
			Exception ex,
			HttpServletRequest request
	) {
		log.error("Unhandled exception for {} {}", request.getMethod(), request.getRequestURI(), ex);
		return buildResponse(HttpStatus.INTERNAL_SERVER_ERROR, "Internal server error", request, Map.of());
	}

	private ResponseEntity<ErrorResponse> buildResponse(
			HttpStatus status,
			String message,
			HttpServletRequest request,
			Map<String, String> errors
	) {
		ErrorResponse body = new ErrorResponse(status.value(), message, request.getRequestURI(), errors);
		return ResponseEntity.status(status).body(body);
	}

	private String extractLeafName(Path path) {
		String last = "parameter";
		for (Path.Node node : path) {
			if (node.getName() != null && !node.getName().isBlank()) {
				last = node.getName();
			}
		}
		return last;
	}
}
