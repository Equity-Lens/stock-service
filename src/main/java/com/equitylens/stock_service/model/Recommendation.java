package com.equitylens.stock_service.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Recommendation {
    private String symbol;
    private List<RecommendationTrend> trends;

    // Matches Finnhub API response: /stock/recommendation?symbol=AAPL
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RecommendationTrend {
        private String symbol;
        private String period;
        private Integer strongBuy;
        private Integer buy;
        private Integer hold;
        private Integer sell;
        private Integer strongSell;
    }
}
