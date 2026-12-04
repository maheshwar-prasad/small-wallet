
package com.safe.wallet.service;

import com.safe.wallet.models.ApiModels.TransferRequest;
import com.safe.wallet.models.ApiModels.TransferResponse;

public interface TransferService {

    TransferResponse transfer(
            TransferRequest request,
            String key
    );
}
