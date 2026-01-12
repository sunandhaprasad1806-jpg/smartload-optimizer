package com.truckmanagement.loadoptimizer.controller;

import com.truckmanagement.loadoptimizer.model.OptimizeRequest;
import com.truckmanagement.loadoptimizer.model.OptimizeResponse;
import com.truckmanagement.loadoptimizer.service.LoadOptimizerService;
import org.springframework.http.HttpStatus;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/load-optimizer")
public class LoadOptimizerController {

    private final LoadOptimizerService service;

    public LoadOptimizerController(LoadOptimizerService service) {
        this.service = service;
    }

    @PostMapping("/optimize")
    public ResponseEntity<?> optimize(@RequestBody @Valid  OptimizeRequest request) {
        // Basic payload validation
        if (request.truck() == null || request.orders() == null) {
            return ResponseEntity.badRequest().body("Truck and orders must be provided.");
        }
        if (request.orders().size() > 22) {
            return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                    .body("Too many orders. Maximum allowed is 22.");
        }

        OptimizeResponse response = service.optimize(request);
        return ResponseEntity.ok(response);
    }
}