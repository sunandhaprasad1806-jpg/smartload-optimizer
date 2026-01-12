package com.truckmanagement.loadoptimizer.service;

import com.truckmanagement.loadoptimizer.model.Order;
import com.truckmanagement.loadoptimizer.model.OptimizeRequest;
import com.truckmanagement.loadoptimizer.model.OptimizeResponse;
import com.truckmanagement.loadoptimizer.model.Truck;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class LoadOptimizerService {

    private static final int MAX_ORDERS = 22;

    public OptimizeResponse optimize(OptimizeRequest req) {
        if (req == null || req.truck() == null) {
            return emptyResponse(null);
        }

        Truck truck = req.truck();
        List<Order> orders = req.orders();

        if (orders == null || orders.isEmpty()) {
            return emptyResponse(truck);
        }

        if (orders.size() > MAX_ORDERS) {
            throw new IllegalArgumentException("Maximum 22 orders supported");
        }

        // --------------------------------------------------
        // 1. Filter invalid time windows
        // --------------------------------------------------
        List<Order> timeValidOrders = orders.stream()
                .filter(this::isTimeWindowValid)
                .toList();

        if (timeValidOrders.isEmpty()) {
            return emptyResponse(truck);
        }

        // --------------------------------------------------
        // 2. Group by lane (origin → destination)
        // --------------------------------------------------
        Map<String, List<Order>> byLane = timeValidOrders.stream()
                .collect(Collectors.groupingBy(
                        o -> o.origin() + "->" + o.destination()
                ));

        OptimizeResponse bestOverall = emptyResponse(truck);

        // --------------------------------------------------
        // 3. Optimize each lane independently
        // --------------------------------------------------
        for (List<Order> laneOrders : byLane.values()) {

            List<Order> hazmat = new ArrayList<>();
            List<Order> nonHazmat = new ArrayList<>();

            for (Order o : laneOrders) {
                if (o.isHazmat()) hazmat.add(o);
                else nonHazmat.add(o);
            }

            OptimizeResponse hazmatResult = runDp(truck, hazmat);
            OptimizeResponse nonHazmatResult = runDp(truck, nonHazmat);

            OptimizeResponse laneBest =
                    hazmatResult.totalPayoutCents() >= nonHazmatResult.totalPayoutCents()
                            ? hazmatResult
                            : nonHazmatResult;

            if (laneBest.totalPayoutCents() > bestOverall.totalPayoutCents()) {
                bestOverall = laneBest;
            }
        }

        return bestOverall;
    }

    // --------------------------------------------------
    // DP + Bitmask Knapsack (Weight + Volume)
    // --------------------------------------------------
    private OptimizeResponse runDp(Truck truck, List<Order> orders) {
        int n = orders.size();
        if (n == 0) {
            return emptyResponse(truck);
        }

        int[] weights = new int[n];
        int[] volumes = new int[n];
        long[] payouts = new long[n];
        String[] ids = new String[n];

        for (int i = 0; i < n; i++) {
            Order o = orders.get(i);

            // Hard reject orders that cannot fit alone
            if (o.weightLbs() > truck.maxWeightLbs()
                    || o.volumeCuft() > truck.maxVolumeCuft()) {
                weights[i] = Integer.MAX_VALUE;
                volumes[i] = Integer.MAX_VALUE;
                payouts[i] = 0L;
            } else {
                weights[i] = o.weightLbs();
                volumes[i] = o.volumeCuft();
                payouts[i] = o.payoutCents();
            }
            ids[i] = o.id();
        }

        int states = 1 << n;
        int[] dpWeight = new int[states];
        int[] dpVolume = new int[states];
        long[] dpPayout = new long[states];

        long bestPayout = 0L;
        int bestMask = 0;

        for (int mask = 1; mask < states; mask++) {
            int bit = mask & -mask;
            int prev = mask ^ bit;
            int idx = Integer.numberOfTrailingZeros(bit);

            if (dpWeight[prev] == Integer.MAX_VALUE) {
                dpWeight[mask] = Integer.MAX_VALUE;
                dpVolume[mask] = Integer.MAX_VALUE;
                dpPayout[mask] = 0L;
                continue;
            }

            int newWeight = dpWeight[prev] + weights[idx];
            int newVolume = dpVolume[prev] + volumes[idx];

            if (newWeight <= truck.maxWeightLbs()
                    && newVolume <= truck.maxVolumeCuft()) {

                dpWeight[mask] = newWeight;
                dpVolume[mask] = newVolume;
                dpPayout[mask] = dpPayout[prev] + payouts[idx];

                if (dpPayout[mask] > bestPayout) {
                    bestPayout = dpPayout[mask];
                    bestMask = mask;
                }
            } else {
                dpWeight[mask] = Integer.MAX_VALUE;
                dpVolume[mask] = Integer.MAX_VALUE;
                dpPayout[mask] = 0L;
            }
        }

        // --------------------------------------------------
        // Build response from bestMask ONLY
        // --------------------------------------------------
        List<String> selectedIds = new ArrayList<>();
        int totalWeight = 0;
        int totalVolume = 0;

        for (int i = 0; i < n; i++) {
            if ((bestMask & (1 << i)) != 0) {
                selectedIds.add(ids[i]);
                totalWeight += weights[i];
                totalVolume += volumes[i];
            }
        }

        return new OptimizeResponse(
                truck.id(),
                selectedIds,
                bestPayout,
                totalWeight,
                totalVolume,
                utilizationPercent(totalWeight, truck.maxWeightLbs()),
                utilizationPercent(totalVolume, truck.maxVolumeCuft())
        );
    }

    // --------------------------------------------------
    // Helpers
    // --------------------------------------------------
    private boolean isTimeWindowValid(Order o) {
        LocalDate pickup = o.pickupDate();
        LocalDate delivery = o.deliveryDate();
        return pickup != null && delivery != null && !pickup.isAfter(delivery);
    }

    private double utilizationPercent(int used, int max) {
        if (max <= 0) return 0.0;
        return Math.round((used * 100.0 / max) * 100.0) / 100.0;
    }

    private OptimizeResponse emptyResponse(Truck truck) {
        return new OptimizeResponse(
                truck != null ? truck.id() : null,
                List.of(),
                0L,
                0,
                0,
                0.0,
                0.0
        );
    }
}
