package com.silaev.jackpot.exception;

public class JackpotProcessingException extends RuntimeException {
  public JackpotProcessingException(String message, Exception ex) {
    super(message, ex);
  }
}
