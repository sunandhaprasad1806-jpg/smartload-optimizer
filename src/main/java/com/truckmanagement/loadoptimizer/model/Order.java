package com.truckmanagement.loadoptimizer.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDate;

public record  Order(
        String id,
        @JsonProperty("payout_cents") long payoutCents,
        @JsonProperty("weight_lbs") int weightLbs,
        @JsonProperty("volume_cuft") int volumeCuft,
        String origin,
        String destination,
        @JsonProperty("pickup_date") LocalDate pickupDate,
        @JsonProperty("delivery_date") LocalDate deliveryDate,
        @JsonProperty("is_hazmat") boolean isHazmat
) {}
