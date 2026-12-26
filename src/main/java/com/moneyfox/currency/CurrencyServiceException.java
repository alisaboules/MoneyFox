package com.moneyfox.currency;

public class CurrencyServiceException extends RuntimeException {

  public CurrencyServiceException(String message) {
    super(message);
  }

  public CurrencyServiceException(String message, Throwable cause) {
    super(message, cause);
  }
}
