package com.equitylens.stock_service.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

// Matches Finnhub WebSocket response
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TradeData {
    private String type;
    private List<Trade> data;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Trade {
        private String s;      // Symbol
        private Double p;      // Last price
        private Long t;        // UNIX milliseconds timestamp
        private Double v;      // Volume
        private List<String> c; // Trade conditions
    }
}