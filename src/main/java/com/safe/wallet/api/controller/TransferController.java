package com.safe.wallet.api.controller;

import com.safe.wallet.models.ApiModels.TransferRequest;
import com.safe.wallet.models.ApiModels.TransferResponse;
import com.safe.wallet.api.service.TransferService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/**
 * @author Maheshwar Prasad
 * @since 2026-12-04
 */
@RequiredArgsConstructor
@RestController
@RequestMapping("/api/v1/transfers")
public class TransferController
{
    private final TransferService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TransferResponse transfer(@RequestHeader(value = "Idempotency-Key", required = false) String key, @Valid @RequestBody TransferRequest request)
    {
        return service.transfer(request, key);
    }
}