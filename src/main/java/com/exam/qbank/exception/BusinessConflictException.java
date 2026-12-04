package com.exam.qbank.exception;

public class BusinessConflictException extends RuntimeException{
    public final String errorCode;
    public BusinessConflictException(String errorCode){
        super(errorCode);
        this.errorCode = errorCode;
    }
}
