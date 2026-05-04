package com.equitylens.stock_service.controller;

import com.equitylens.stock_service.model.PriceCandle;
import com.equitylens.stock_service.model.Recommendation;
import com.equitylens.stock_service.service.FinnhubService;
import com.equitylens.stock_service.service.PolygonService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/stock")
@CrossOrigin(origins = "*")
@Slf4j
public class StockController {

    private final FinnhubService finnhubService;
    private final PolygonService polygonService;

    public StockController(FinnhubService finnhubService, PolygonService polygonService) {
        this.finnhubService = finnhubService;
        this.polygonService = polygonService;
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        Map<String, String> response = new HashMap<>();
        response.put("status", "healthy");
        response.put("service", "stock-service");
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{symbol}/history")
    public ResponseEntity<Map<String, Object>> getPriceHistory(
            @PathVariable String symbol,
            @RequestParam(defaultValue = "1mo") String range) {

        log.info(" History request: {} (range={})", symbol.toUpperCase(), range);

        List<PriceCandle> candles = polygonService.getHistoricalPrices(
                symbol.toUpperCase(), range);

        Map<String, Object> response = new HashMap<>();
        response.put("success", candles.size() > 0);
        response.put("symbol", symbol.toUpperCase());
        response.put("range", range);
        response.put("count", candles.size());
        response.put("candles", candles);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/{symbol}/recommendations")
    public ResponseEntity<Map<String, Object>> getRecommendations(@PathVariable String symbol) {
        log.info(" Recommendations request: {}", symbol.toUpperCase());

        Recommendation recommendations = finnhubService.getRecommendations(symbol.toUpperCase());

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("symbol", symbol.toUpperCase());
        response.put("data", recommendations);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/{symbol}/eps")
    public ResponseEntity<Map<String, Object>> getEPS(@PathVariable String symbol) {
        log.info(" EPS request: {}", symbol.toUpperCase());

        var earnings = finnhubService.getEarningsSurprises(symbol.toUpperCase());

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("symbol", symbol.toUpperCase());
        response.put("data", earnings);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/{symbol}/earnings-calendar")
    public ResponseEntity<Map<String, Object>> getEarningsCalendar(@PathVariable String symbol) {
        log.info(" Earnings calendar request: {}", symbol.toUpperCase());

        var calendar = finnhubService.getEarningsCalendar(symbol.toUpperCase());

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("symbol", symbol.toUpperCase());
        response.put("data", calendar);

        return ResponseEntity.ok(response);
    }
}