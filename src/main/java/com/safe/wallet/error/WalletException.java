package com.safe.wallet.error;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * @author Maheshwar Prasad
 * @since 2026-12-04
 */

@Getter
public class WalletException extends RuntimeException
{
    private final HttpStatus status;
    private final String code;

    public WalletException(HttpStatus status, String code, String message)
    {
        super(message);
        this.status = status;
        this.code = code;
    }

}