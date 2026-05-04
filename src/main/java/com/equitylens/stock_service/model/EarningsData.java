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
public class EarningsData {
    private String symbol;
    private List<EarningsSurprise> earnings;
    private List<EarningsCalendarItem> earningsCalendar;

    // Matches Finnhub API: /stock/earnings?symbol=AAPL
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class EarningsSurprise {
        private String symbol;
        private String period;
        private Integer quarter;
        private Integer year;
        private Double actual;
        private Double estimate;
        private Double surprise;
        private Double surprisePercent;
    }

    // Matches Finnhub API: /calendar/earnings?symbol=AAPL
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class EarningsCalendarItem {
        private String symbol;
        private String date;
        private String hour;  // bmo, amc, dmh
        private Integer quarter;
        private Integer year;
        private Double epsActual;
        private Double epsEstimate;
        private Long revenueActual;
        private Long revenueEstimate;
    }
}
