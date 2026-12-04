package com.safe.wallet.api.service;

import com.safe.wallet.models.ApiModels.AccountResponse;
import com.safe.wallet.models.ApiModels.BalanceResponse;

public interface AccountService {

    AccountResponse create(String ownerName);

    BalanceResponse deposit(String id, long amount);

    BalanceResponse balance(String id);
}
