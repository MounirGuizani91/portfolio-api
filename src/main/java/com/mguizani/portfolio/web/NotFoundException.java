package com.mguizani.portfolio.web;

public class NotFoundException extends RuntimeException {

    public NotFoundException(String what) {
        super(what + " introuvable");
    }
}
