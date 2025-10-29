package com.silaev.jackpot.exception;

public class FailedToPublishBet extends RuntimeException {
  public FailedToPublishBet(String message, Throwable e) {
    super(message, e);
  }
}
