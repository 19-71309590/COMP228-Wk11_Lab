package ca.campusbank.atm.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class BankTransaction {
    private final long transactionId;
    private final LocalDateTime transactionTime;
    private final String transactionType;
    private final BigDecimal amount;
    private final BigDecimal balanceAfter;

    public BankTransaction(long transactionId, LocalDateTime transactionTime,
                           String transactionType, BigDecimal amount,
                           BigDecimal balanceAfter) {
        this.transactionId = transactionId;
        this.transactionTime = transactionTime;
        this.transactionType = transactionType;
        this.amount = amount;
        this.balanceAfter = balanceAfter;
    }

    public long getTransactionId() { return transactionId; }
    public LocalDateTime getTransactionTime() { return transactionTime; }
    public String getTransactionType() { return transactionType; }
    public BigDecimal getAmount() { return amount; }
    public BigDecimal getBalanceAfter() { return balanceAfter; }
}
