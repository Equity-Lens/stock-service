package com.equitylens.stock_service.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PriceCandle {
    private long timestamp;    // Unix timestamp (milliseconds)
    private double open;
    private double high;
    private double low;
    private double close;
    private long volume;
}