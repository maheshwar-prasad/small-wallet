package com.safe.wallet.api;

import com.safe.wallet.models.ApiModels.AccountResponse;
import com.safe.wallet.models.ApiModels.BalanceResponse;
import com.safe.wallet.models.ApiModels.CreateAccountRequest;
import com.safe.wallet.models.ApiModels.MoneyRequest;
import com.safe.wallet.service.AccountService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/**
 * @author Maheshwar Prasad
 * @since 2026-12-04
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/accounts")
public class AccountController {
    private final AccountService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AccountResponse create(@Valid @RequestBody CreateAccountRequest request) {
        return service.create(request.ownerName());
    }

    @PostMapping("/{id}/deposits")
    public BalanceResponse deposit(@PathVariable String id, @Valid @RequestBody MoneyRequest request) {
        return service.deposit(id, request.amountPaise());
    }

    @GetMapping("/{id}/balance")
    public BalanceResponse balance(@PathVariable String id) {
        return service.balance(id);
    }
}
