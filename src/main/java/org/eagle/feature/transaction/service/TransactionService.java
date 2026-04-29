package org.eagle.feature.transaction.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import lombok.RequiredArgsConstructor;
import org.eagle.common.IdGenerator;
import org.eagle.common.error.AccountNotFoundException;
import org.eagle.common.error.BalanceLimitExceededException;
import org.eagle.common.error.ForbiddenException;
import org.eagle.common.error.InsufficientFundsException;
import org.eagle.common.error.TransactionNotFoundException;
import org.eagle.feature.account.entity.BankAccount;
import org.eagle.feature.account.repository.AccountRepository;
import org.eagle.feature.transaction.dto.CreateTransactionRequest;
import org.eagle.feature.transaction.dto.ListTransactionsResponse;
import org.eagle.feature.transaction.dto.TransactionResponse;
import org.eagle.feature.transaction.entity.Transaction;
import org.eagle.feature.transaction.entity.TransactionType;
import org.eagle.feature.transaction.repository.TransactionRepository;
import org.eagle.feature.transaction.utils.TransactionMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TransactionService {

    // Mirrors the spec's BankAccountResponse.balance maximum so deposits cannot push the
    // stored balance past the documented ceiling.
    private static final BigDecimal BALANCE_CEILING = new BigDecimal("10000.00");

    private final TransactionRepository transactionRepository;
    private final AccountRepository accountRepository;
    private final IdGenerator idGenerator;
    private final TransactionMapper transactionMapper;

    @Transactional
    public TransactionResponse createTransaction(
            String accountNumber, CreateTransactionRequest request, String userId) {
        // Pessimistic write lock on the account row — prevents the read-modify-write race
        // between concurrent deposits/withdrawals on the same account. Lock is released
        // when this @Transactional commits (or rolls back).
        BankAccount account = accountRepository.findByAccountNumberForUpdate(accountNumber)
                .orElseThrow(() -> new AccountNotFoundException(accountNumber));
        if (!account.getUser().getUserId().equals(userId)) {
            throw new ForbiddenException();
        }

        if (request.type() == TransactionType.WITHDRAWAL) {
            if (account.getBalance().compareTo(request.amount()) < 0) {
                throw new InsufficientFundsException();
            }
            account.setBalance(account.getBalance().subtract(request.amount()));
        } else {
            BigDecimal newBalance = account.getBalance().add(request.amount());
            if (newBalance.compareTo(BALANCE_CEILING) > 0) {
                throw new BalanceLimitExceededException();
            }
            account.setBalance(newBalance);
        }
        account.setUpdatedTimestamp(Instant.now());
        accountRepository.save(account);

        Transaction tx = transactionMapper.toEntity(
                request, account, idGenerator.transactionId(), Instant.now());
        return transactionMapper.toResponse(transactionRepository.save(tx));
    }

    @Transactional(readOnly = true)
    public ListTransactionsResponse listTransactions(String accountNumber, String userId) {
        findAndAuthorize(accountNumber, userId);
        List<TransactionResponse> transactions = transactionRepository
                .findByAccountAccountNumber(accountNumber)
                .stream()
                .map(transactionMapper::toResponse)
                .toList();
        return new ListTransactionsResponse(transactions);
    }

    @Transactional(readOnly = true)
    public TransactionResponse getTransaction(
            String accountNumber, String transactionId, String userId) {
        findAndAuthorize(accountNumber, userId);
        Transaction tx = transactionRepository.findByTransactionId(transactionId)
                .filter(t -> t.getAccount().getAccountNumber().equals(accountNumber))
                .orElseThrow(() -> new TransactionNotFoundException(transactionId));
        return transactionMapper.toResponse(tx);
    }

    private BankAccount findAndAuthorize(String accountNumber, String userId) {
        BankAccount account = accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new AccountNotFoundException(accountNumber));
        if (!account.getUser().getUserId().equals(userId)) {
            throw new ForbiddenException();
        }
        return account;
    }
}
