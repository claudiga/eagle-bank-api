package org.eagle.feature.transaction.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;
import org.eagle.common.IdGenerator;
import org.eagle.common.error.AccountNotFoundException;
import org.eagle.common.error.ForbiddenException;
import org.eagle.common.error.InsufficientFundsException;
import org.eagle.common.error.TransactionNotFoundException;
import org.eagle.feature.account.entity.AccountType;
import org.eagle.feature.account.entity.BankAccount;
import org.eagle.feature.account.repository.AccountRepository;
import org.eagle.feature.transaction.dto.CreateTransactionRequest;
import org.eagle.feature.transaction.dto.TransactionResponse;
import org.eagle.feature.transaction.entity.Transaction;
import org.eagle.feature.transaction.entity.TransactionType;
import org.eagle.feature.transaction.repository.TransactionRepository;
import org.eagle.feature.transaction.utils.TransactionMapper;
import org.eagle.feature.user.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock private TransactionRepository transactionRepository;
    @Mock private AccountRepository accountRepository;
    @Mock private IdGenerator idGenerator;

    private TransactionService transactionService;

    @BeforeEach
    void setUp() {
        transactionService = new TransactionService(
                transactionRepository, accountRepository, idGenerator, new TransactionMapper());
    }

    private BankAccount stubAccount(String accountNumber, String ownerUserId, BigDecimal balance) {
        User user = new User();
        user.setUserId(ownerUserId);
        BankAccount account = new BankAccount();
        account.setAccountNumber(accountNumber);
        account.setUser(user);
        account.setBalance(balance);
        account.setAccountType(AccountType.PERSONAL);
        account.setSortCode("10-10-10");
        account.setCurrency("GBP");
        return account;
    }

    @Test
    void createTransaction_deposit_increasesBalance() {
        BankAccount account = stubAccount("01123456", "usr-owner", new BigDecimal("100.00"));
        when(accountRepository.findByAccountNumberForUpdate("01123456")).thenReturn(Optional.of(account));
        when(idGenerator.transactionId()).thenReturn("tan-abc123def456");
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(inv -> inv.getArgument(0));
        when(accountRepository.save(any(BankAccount.class))).thenAnswer(inv -> inv.getArgument(0));

        TransactionResponse response = transactionService.createTransaction(
                "01123456",
                new CreateTransactionRequest(new BigDecimal("50.00"), "GBP", TransactionType.DEPOSIT, null),
                "usr-owner");

        assertThat(account.getBalance()).isEqualByComparingTo(new BigDecimal("150.00"));
        assertThat(response.id()).isEqualTo("tan-abc123def456");
        assertThat(response.type()).isEqualTo(TransactionType.DEPOSIT);
        assertThat(response.amount()).isEqualByComparingTo(new BigDecimal("50.00"));
    }

    @Test
    void createTransaction_withdrawal_decreasesBalance() {
        BankAccount account = stubAccount("01123456", "usr-owner", new BigDecimal("200.00"));
        when(accountRepository.findByAccountNumberForUpdate("01123456")).thenReturn(Optional.of(account));
        when(idGenerator.transactionId()).thenReturn("tan-abc123def456");
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(inv -> inv.getArgument(0));
        when(accountRepository.save(any(BankAccount.class))).thenAnswer(inv -> inv.getArgument(0));

        transactionService.createTransaction(
                "01123456",
                new CreateTransactionRequest(new BigDecimal("75.00"), "GBP", TransactionType.WITHDRAWAL, null),
                "usr-owner");

        assertThat(account.getBalance()).isEqualByComparingTo(new BigDecimal("125.00"));
    }

    @Test
    void createTransaction_insufficientFunds_throws422() {
        BankAccount account = stubAccount("01123456", "usr-owner", new BigDecimal("30.00"));
        when(accountRepository.findByAccountNumberForUpdate("01123456")).thenReturn(Optional.of(account));

        assertThatThrownBy(() -> transactionService.createTransaction(
                "01123456",
                new CreateTransactionRequest(new BigDecimal("50.00"), "GBP", TransactionType.WITHDRAWAL, null),
                "usr-owner"))
                .isInstanceOf(InsufficientFundsException.class);

        // Balance must not have changed
        assertThat(account.getBalance()).isEqualByComparingTo(new BigDecimal("30.00"));
    }

    @Test
    void createTransaction_exactBalance_withdrawal_succeeds() {
        BankAccount account = stubAccount("01123456", "usr-owner", new BigDecimal("100.00"));
        when(accountRepository.findByAccountNumberForUpdate("01123456")).thenReturn(Optional.of(account));
        when(idGenerator.transactionId()).thenReturn("tan-abc123def456");
        when(transactionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(accountRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        transactionService.createTransaction(
                "01123456",
                new CreateTransactionRequest(new BigDecimal("100.00"), "GBP", TransactionType.WITHDRAWAL, null),
                "usr-owner");

        assertThat(account.getBalance()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void createTransaction_accountNotFound_throwsAccountNotFoundException() {
        when(accountRepository.findByAccountNumberForUpdate("01999999")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> transactionService.createTransaction(
                "01999999",
                new CreateTransactionRequest(new BigDecimal("10.00"), "GBP", TransactionType.DEPOSIT, null),
                "usr-owner"))
                .isInstanceOf(AccountNotFoundException.class);
    }

    @Test
    void createTransaction_notOwner_throwsForbiddenException() {
        BankAccount account = stubAccount("01123456", "usr-owner", new BigDecimal("100.00"));
        when(accountRepository.findByAccountNumberForUpdate("01123456")).thenReturn(Optional.of(account));

        assertThatThrownBy(() -> transactionService.createTransaction(
                "01123456",
                new CreateTransactionRequest(new BigDecimal("10.00"), "GBP", TransactionType.DEPOSIT, null),
                "usr-intruder"))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void getTransaction_wrongAccount_returnsNotFound() {
        BankAccount account = stubAccount("01123456", "usr-owner", BigDecimal.ZERO);
        when(accountRepository.findByAccountNumber("01123456")).thenReturn(Optional.of(account));

        // Transaction belongs to a different account
        BankAccount otherAccount = stubAccount("01999999", "usr-owner", BigDecimal.ZERO);
        Transaction tx = new Transaction();
        tx.setTransactionId("tan-abc123def456");
        tx.setAccount(otherAccount);
        when(transactionRepository.findByTransactionId("tan-abc123def456")).thenReturn(Optional.of(tx));

        assertThatThrownBy(() -> transactionService.getTransaction(
                "01123456", "tan-abc123def456", "usr-owner"))
                .isInstanceOf(TransactionNotFoundException.class);
    }

    @Test
    void createTransaction_accountSavedWithUpdatedTimestamp() {
        BankAccount account = stubAccount("01123456", "usr-owner", BigDecimal.ZERO);
        when(accountRepository.findByAccountNumberForUpdate("01123456")).thenReturn(Optional.of(account));
        when(idGenerator.transactionId()).thenReturn("tan-abc123def456");
        when(transactionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(accountRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        transactionService.createTransaction(
                "01123456",
                new CreateTransactionRequest(new BigDecimal("10.00"), "GBP", TransactionType.DEPOSIT, "ref"),
                "usr-owner");

        ArgumentCaptor<BankAccount> captor = ArgumentCaptor.forClass(BankAccount.class);
        verify(accountRepository).save(captor.capture());
        assertThat(captor.getValue().getUpdatedTimestamp()).isNotNull();
    }
}
