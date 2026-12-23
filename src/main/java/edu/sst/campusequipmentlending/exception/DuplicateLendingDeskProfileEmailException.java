package edu.sst.campusequipmentlending.exception;

public class DuplicateLendingDeskProfileEmailException extends RuntimeException {

	public DuplicateLendingDeskProfileEmailException(String email) {
		super("A lending desk profile with contact email '" + email + "' already exists");
	}
}
