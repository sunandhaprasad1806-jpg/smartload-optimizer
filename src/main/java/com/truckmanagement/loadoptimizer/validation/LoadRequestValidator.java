package com.truckmanagement.loadoptimizer.validation;

import com.truckmanagement.loadoptimizer.model.OptimizeRequest;
import com.truckmanagement.loadoptimizer.model.Order;
import jakarta.validation.ValidationException;

public class LoadRequestValidator {
    private static final int MAX_ORDERS = 22;

    public static void validate(OptimizeRequest req) {
        if (req == null) throw new ValidationException("Request body required");
        if (req.truck() == null) throw new ValidationException("Truck required");
        if (req.orders() == null) throw new ValidationException("Orders required");
        if (req.orders().size() > MAX_ORDERS)
            throw new ValidationException("Max 22 orders allowed");

        for (Order o : req.orders()) {
            if (o.payoutCents() < 0)
                throw new ValidationException("Negative payout");
            if (o.pickupDate().isAfter(o.deliveryDate()))
                throw new ValidationException("Pickup after delivery");
        }
    }
}
