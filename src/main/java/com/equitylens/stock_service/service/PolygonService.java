package com.equitylens.stock_service.service;

import com.equitylens.stock_service.model.PriceCandle;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
@Slf4j
public class PolygonService {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Value("${polygon.api.key}")
    private String apiKey;

    @Value("${polygon.api.base-url}")
    private String baseUrl;

    public PolygonService(RestTemplate restTemplate, ObjectMapper objectMapper) {
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
    }

    // Graph based on data
    public List<PriceCandle> getHistoricalPrices(String symbol, String range) {
        List<PriceCandle> candles = new ArrayList<>();

        try {
            String timespan = getTimespanForRange(range);
            int multiplier = getMultiplierForRange(range);
            LocalDate[] dates = getDateRangeForRange(range);

            String url = String.format(
                    "%s/v2/aggs/ticker/%s/range/%d/%s/%s/%s?adjusted=true&sort=asc&apiKey=%s",
                    baseUrl,
                    symbol.toUpperCase(),
                    multiplier,
                    timespan,
                    dates[0].format(DateTimeFormatter.ISO_DATE),
                    dates[1].format(DateTimeFormatter.ISO_DATE),
                    apiKey
            );

            log.info(" Fetching Polygon data: {} (range={}, timespan={})", symbol, range, timespan);
            log.debug(" Polygon URL: {}", url.replace(apiKey, "***"));

            String response = restTemplate.getForObject(url, String.class);
            JsonNode root = objectMapper.readTree(response);

            String status = root.path("status").asText();
            // OK = real-time data, DELAYED = free tier delayed data (both are valid)
            if (!"OK".equals(status) && !"DELAYED".equals(status)) {
                log.error(" Polygon API error. Status: {}, Message: {}",
                        status, root.path("message").asText());
                return candles;
            }

            log.info(" Polygon response status: {}", status);

            JsonNode results = root.path("results");

            if (results.isMissingNode() || !results.isArray()) {
                log.warn(" No results found for {} (range={})", symbol, range);
                return candles;
            }

            for (JsonNode bar : results) {
                PriceCandle candle = PriceCandle.builder()
                        .timestamp(bar.path("t").asLong())
                        .open(bar.path("o").asDouble())
                        .high(bar.path("h").asDouble())
                        .low(bar.path("l").asDouble())
                        .close(bar.path("c").asDouble())
                        .volume(bar.path("v").asLong())
                        .build();

                candles.add(candle);
            }

            log.info(" Retrieved {} candles for {}", candles.size(), symbol);

        } catch (Exception e) {
            log.error(" Polygon error for {}: {}", symbol, e.getMessage(), e);
        }

        return candles;
    }

    private String getTimespanForRange(String range) {
        // Free tier only supports daily data
        return "day";
    }

    private int getMultiplierForRange(String range) {
        // All ranges use daily candles on free tier
        return 1;
    }

    private LocalDate[] getDateRangeForRange(String range) {
        LocalDate to = LocalDate.now();
        LocalDate from = switch (range) {
            case "1d" -> to.minusDays(7);     // Get last 7 days (shows ~5 trading days)
            case "5d" -> to.minusDays(14);    // Get last 14 days (shows ~10 trading days)
            case "1mo" -> to.minusMonths(1);
            case "3mo" -> to.minusMonths(3);
            case "6mo" -> to.minusMonths(6);
            case "1y" -> to.minusYears(1);
            case "2y" -> to.minusYears(2);
            default -> to.minusMonths(1);
        };
        return new LocalDate[]{from, to};
    }
}