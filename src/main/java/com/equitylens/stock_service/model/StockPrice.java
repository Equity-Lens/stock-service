package com.equitylens.stock_service.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StockPrice {
    private String symbol;
    private Double currentPrice;
    private Double previousClose;
    private Double change;
    private Double changePercent;
    private Double dayHigh;
    private Double dayLow;
    private Double dayOpen;
    private Long volume;
    private Long timestamp;
}
