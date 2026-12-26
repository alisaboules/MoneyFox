package com.moneyfox.currency;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class CurrencyService {

  public static final String RUB = "RUB";

  private static final Logger logger = LoggerFactory.getLogger(CurrencyService.class);

  private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
  private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(10);
  private static final Duration CACHE_TTL = Duration.ofMinutes(30);

  private final String baseUrl;
  private final HttpClient httpClient;
  private final ObjectMapper objectMapper = new ObjectMapper();
  private final Map<String, CachedRate> cache = new ConcurrentHashMap<>();

  public CurrencyService(
      @Value("${currency.api.url:https://api.frankfurter.dev/v2}") String baseUrl) {

    this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;

    this.httpClient = HttpClient.newBuilder().connectTimeout(CONNECT_TIMEOUT).build();
  }

  public BigDecimal getRate(String from, String to) {

    from = normalize(from);
    to = normalize(to);

    if (from.equals(to)) {
      return BigDecimal.ONE;
    }

    String key = from + "/" + to;
    CachedRate cached = cache.get(key);

    if (cached != null && cached.isFresh()) {
      return cached.rate();
    }

    try {
      BigDecimal rate = fetchRate(from, to);
      cache.put(key, new CachedRate(rate, Instant.now()));
      return rate;

    } catch (CurrencyServiceException exception) {
      if (cached != null) {
        logger.warn(
            "Курс {} не обновился, используем сохранённый: {}", key, exception.getMessage());
        return cached.rate();
      }
      throw exception;
    }
  }

  public BigDecimal convert(BigDecimal amount, String from, String to) {

    if (amount == null) {
      throw new CurrencyServiceException("Не указана сумма для конвертации");
    }

    return amount.multiply(getRate(from, to)).setScale(2, RoundingMode.HALF_UP);
  }

  public BigDecimal convertToRub(BigDecimal amount, String currency) {
    return convert(amount, currency, RUB);
  }

  private BigDecimal fetchRate(String from, String to) {

    HttpRequest request =
        HttpRequest.newBuilder()
            .uri(URI.create(baseUrl + "/rate/" + from + "/" + to))
            .timeout(REQUEST_TIMEOUT)
            .header("Accept", "application/json")
            .GET()
            .build();

    HttpResponse<String> response;

    try {
      response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

    } catch (InterruptedException exception) {
      Thread.currentThread().interrupt();
      throw new CurrencyServiceException(
          "Запрос курса был прерван. Попробуйте ещё раз.", exception);

    } catch (IOException exception) {
      logger.warn("Не удалось обратиться к API курсов валют: {}", exception.toString());
      throw new CurrencyServiceException(
          "Не удалось получить курс валют. Проверьте соединение или попробуйте позже.", exception);
    }

    int status = response.statusCode();

    if (status == 400 || status == 404 || status == 422) {
      throw new CurrencyServiceException(
          "Не нашёл курс для пары "
              + from
              + " → "
              + to
              + ". Проверьте код валюты (например, USD, EUR, CNY).");
    }

    if (status != 200) {
      logger.warn("API курсов валют вернул статус {} для {}/{}", status, from, to);
      throw new CurrencyServiceException(
          "Сервис курсов валют сейчас недоступен. Попробуйте позже.");
    }

    return parseRate(response.body(), from, to);
  }

  private BigDecimal parseRate(String body, String from, String to) {

    try {
      JsonNode rateNode = objectMapper.readTree(body).get("rate");

      if (rateNode == null || !rateNode.isNumber()) {
        throw new CurrencyServiceException(
            "Сервис курсов валют вернул неожиданный ответ. Попробуйте позже.");
      }

      BigDecimal rate = new BigDecimal(rateNode.asText());

      if (rate.signum() <= 0) {
        throw new CurrencyServiceException(
            "Сервис курсов валют вернул некорректный курс. Попробуйте позже.");
      }

      return rate;

    } catch (IOException exception) {
      logger.warn("Не удалось разобрать ответ API для {}/{}", from, to, exception);
      throw new CurrencyServiceException(
          "Сервис курсов валют вернул неожиданный ответ. Попробуйте позже.", exception);
    }
  }

  private static String normalize(String code) {

    if (code == null) {
      throw new CurrencyServiceException("Не указана валюта");
    }

    String normalized = code.strip().toUpperCase(Locale.ROOT);

    if (!normalized.matches("[A-Z]{3}")) {
      throw new CurrencyServiceException(
          "Некорректный код валюты. Нужны три буквы, например USD или EUR.");
    }

    return normalized;
  }

  private record CachedRate(BigDecimal rate, Instant loadedAt) {

    boolean isFresh() {
      return loadedAt.plus(CACHE_TTL).isAfter(Instant.now());
    }
  }
}
