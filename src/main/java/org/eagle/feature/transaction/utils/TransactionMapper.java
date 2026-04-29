package org.eagle.feature.transaction.utils;

import java.time.Instant;
import org.eagle.feature.account.entity.BankAccount;
import org.eagle.feature.transaction.dto.CreateTransactionRequest;
import org.eagle.feature.transaction.dto.TransactionResponse;
import org.eagle.feature.transaction.entity.Transaction;
import org.springframework.stereotype.Component;

@Component
public class TransactionMapper {

    public Transaction toEntity(CreateTransactionRequest request, BankAccount account,
                                String transactionId, Instant now) {
        Transaction tx = new Transaction();
        tx.setTransactionId(transactionId);
        tx.setAccount(account);
        tx.setAmount(request.amount());
        tx.setCurrency(request.currency());
        tx.setType(request.type());
        tx.setReference(request.reference());
        tx.setCreatedTimestamp(now);
        return tx;
    }

    public TransactionResponse toResponse(Transaction tx) {
        return new TransactionResponse(
                tx.getTransactionId(),
                tx.getAmount(),
                tx.getCurrency(),
                tx.getType(),
                tx.getReference(),
                tx.getAccount().getUser().getUserId(),
                tx.getCreatedTimestamp()
        );
    }
}
