package com.truckmanagement.loadoptimizer.model;

import java.util.List;

public record OptimizeResponse(
        String truckId,
        List<String> selectedOrderIds,
        long totalPayoutCents,     // integer cents only
        int totalWeightLbs,
        int totalVolumeCuft,
        double utilizationWeightBps,  // percent * 100
        double  utilizationVolumeBps   // percent * 100
) {}

