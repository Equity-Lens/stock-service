package com.equitylens.stock_service.service;

import com.equitylens.stock_service.model.EarningsData;
import com.equitylens.stock_service.model.Recommendation;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.List;

@Service
@Slf4j
public class FinnhubService {

    @Value("${finnhub.api.key}")
    private String apiKey;

    @Value("${finnhub.api.base-url}")
    private String baseUrl;

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    public FinnhubService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
        this.objectMapper = new ObjectMapper();
    }

    public Recommendation getRecommendations(String symbol) {
        try {
            String url = baseUrl + "/stock/recommendation?symbol=" + symbol + "&token=" + apiKey;
            log.debug("Fetching recommendations from: {}", url);

            String response = restTemplate.getForObject(url, String.class);
            JsonNode jsonArray = objectMapper.readTree(response);

            List<Recommendation.RecommendationTrend> trends = new ArrayList<>();

            for (JsonNode node : jsonArray) {
                Recommendation.RecommendationTrend trend = Recommendation.RecommendationTrend.builder()
                        .symbol(node.path("symbol").asText())
                        .period(node.path("period").asText())
                        .strongBuy(node.path("strongBuy").asInt())
                        .buy(node.path("buy").asInt())
                        .hold(node.path("hold").asInt())
                        .sell(node.path("sell").asInt())
                        .strongSell(node.path("strongSell").asInt())
                        .build();
                trends.add(trend);
            }

            return Recommendation.builder()
                    .symbol(symbol)
                    .trends(trends)
                    .build();

        } catch (Exception e) {
            log.error("Error fetching recommendations for {}: {}", symbol, e.getMessage());
            return Recommendation.builder()
                    .symbol(symbol)
                    .trends(new ArrayList<>())
                    .build();
        }
    }

    public List<EarningsData.EarningsSurprise> getEarningsSurprises(String symbol) {
        try {
            String url = baseUrl + "/stock/earnings?symbol=" + symbol + "&token=" + apiKey;
            log.debug("Fetching earnings from: {}", url);

            String response = restTemplate.getForObject(url, String.class);
            JsonNode jsonArray = objectMapper.readTree(response);

            List<EarningsData.EarningsSurprise> earnings = new ArrayList<>();

            for (JsonNode node : jsonArray) {
                EarningsData.EarningsSurprise earning = EarningsData.EarningsSurprise.builder()
                        .symbol(node.path("symbol").asText())
                        .period(node.path("period").asText())
                        .quarter(node.path("quarter").asInt())
                        .year(node.path("year").asInt())
                        .actual(node.path("actual").asDouble())
                        .estimate(node.path("estimate").asDouble())
                        .surprise(node.path("surprise").asDouble())
                        .surprisePercent(node.path("surprisePercent").asDouble())
                        .build();
                earnings.add(earning);
            }

            return earnings;

        } catch (Exception e) {
            log.error("Error fetching earnings for {}: {}", symbol, e.getMessage());
            return new ArrayList<>();
        }
    }

    public List<EarningsData.EarningsCalendarItem> getEarningsCalendar(String symbol) {
        try {
            // Calculate date range: 6 months back to 6 months forward
            java.time.LocalDate now = java.time.LocalDate.now();
            String fromDate = now.minusMonths(6).toString();
            String toDate = now.plusMonths(6).toString();

            String url = baseUrl + "/calendar/earnings?symbol=" + symbol
                    + "&from=" + fromDate
                    + "&to=" + toDate
                    + "&token=" + apiKey;
            log.debug("Fetching earnings calendar from: {}", url);

            String response = restTemplate.getForObject(url, String.class);
            log.info("Earnings calendar response: {}", response);

            JsonNode root = objectMapper.readTree(response);
            JsonNode calendarArray = root.path("earningsCalendar");

            List<EarningsData.EarningsCalendarItem> calendar = new ArrayList<>();

            for (JsonNode node : calendarArray) {
                // Only include the requested symbol
                String nodeSymbol = node.path("symbol").asText();
                if (!nodeSymbol.equalsIgnoreCase(symbol)) {
                    continue;
                }

                EarningsData.EarningsCalendarItem item = EarningsData.EarningsCalendarItem.builder()
                        .symbol(nodeSymbol)
                        .date(node.path("date").asText())
                        .hour(node.path("hour").asText())
                        .quarter(node.path("quarter").asInt())
                        .year(node.path("year").asInt())
                        .epsActual(node.path("epsActual").isNull() ? null : node.path("epsActual").asDouble())
                        .epsEstimate(node.path("epsEstimate").isNull() ? null : node.path("epsEstimate").asDouble())
                        .revenueActual(node.path("revenueActual").isNull() ? null : node.path("revenueActual").asLong())
                        .revenueEstimate(
                                node.path("revenueEstimate").isNull() ? null : node.path("revenueEstimate").asLong())
                        .build();
                calendar.add(item);
            }

            return calendar;

        } catch (Exception e) {
            log.error("Error fetching earnings calendar for {}: {}", symbol, e.getMessage());
            return new ArrayList<>();
        }
    }

    public EarningsData getEarningsData(String symbol) {
        List<EarningsData.EarningsSurprise> surprises = getEarningsSurprises(symbol);
        List<EarningsData.EarningsCalendarItem> calendar = getEarningsCalendar(symbol);

        return EarningsData.builder()
                .symbol(symbol)
                .earnings(surprises)
                .earningsCalendar(calendar)
                .build();
    }
}