package com.silaev.jackpot.exception;

public class KafkaSendToDlqException extends RuntimeException {
  public KafkaSendToDlqException(String message, Exception e) {
    super(message, e);
  }
}
