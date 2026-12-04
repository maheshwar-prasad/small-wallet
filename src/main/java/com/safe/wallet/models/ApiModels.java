package com.safe.wallet.models;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.Instant;
public final class ApiModels
{
    private ApiModels()
    {}
    public record CreateAccountRequest(@NotBlank @Size(max = 120) String ownerName)
    {}
    public record MoneyRequest(@NotNull @Positive Long amountPaise)
    {}
    public record TransferRequest(@NotBlank String fromAccountId, @NotBlank String toAccountId,
                                  @NotNull @Positive Long amountPaise)
    {}
    public record AccountResponse(String id, String ownerName, long balancePaise, Instant createdAt)
    {}
    public record BalanceResponse(String accountId, long balancePaise)
    {}
    public record TransferResponse(String transferId, String fromAccountId, String toAccountId,
                                   long amountPaise, String status)
    {}
    public record ErrorResponse(String code, String message, Instant timestamp)
    {}
}