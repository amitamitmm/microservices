package com.aptota.userservice.exception;

public class UserAlreadyExistException extends RuntimeException{

    public UserAlreadyExistException(String error){
        super(error);
    }

}
