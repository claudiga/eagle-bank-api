package org.eagle.feature.transaction.repository;

import java.util.List;
import java.util.Optional;
import org.eagle.feature.transaction.entity.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    Optional<Transaction> findByTransactionId(String transactionId);

    List<Transaction> findByAccountAccountNumber(String accountNumber);
}
