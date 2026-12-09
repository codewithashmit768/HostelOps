package com.hostelops.exception;

public class NotFoundException extends HostelException {

    public NotFoundException(String what, int id) {
        super(what + " #" + id + " was not found", 404);
    }
}
