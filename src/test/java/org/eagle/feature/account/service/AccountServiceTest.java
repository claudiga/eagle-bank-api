package org.eagle.feature.account.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;
import org.eagle.common.IdGenerator;
import org.eagle.common.error.AccountNotFoundException;
import org.eagle.common.error.ForbiddenException;
import org.eagle.common.error.UserNotFoundException;
import org.eagle.feature.account.dto.BankAccountResponse;
import org.eagle.feature.account.dto.CreateBankAccountRequest;
import org.eagle.feature.account.dto.UpdateBankAccountRequest;
import org.eagle.feature.account.entity.AccountType;
import org.eagle.feature.account.entity.BankAccount;
import org.eagle.feature.account.repository.AccountRepository;
import org.eagle.feature.account.utils.AccountMapper;
import org.eagle.feature.user.entity.User;
import org.eagle.feature.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock private AccountRepository accountRepository;
    @Mock private UserRepository userRepository;
    @Mock private IdGenerator idGenerator;

    private AccountService accountService;

    @BeforeEach
    void setUp() {
        accountService = new AccountService(accountRepository, userRepository, idGenerator, new AccountMapper());
    }

    private User stubUser(String userId) {
        User user = new User();
        user.setId(1L);
        user.setUserId(userId);
        return user;
    }

    private BankAccount stubAccount(String accountNumber, String ownerUserId) {
        BankAccount account = new BankAccount();
        account.setAccountNumber(accountNumber);
        account.setUser(stubUser(ownerUserId));
        account.setName("My Account");
        account.setAccountType(AccountType.PERSONAL);
        account.setBalance(BigDecimal.ZERO);
        account.setSortCode("10-10-10");
        account.setCurrency("GBP");
        return account;
    }

    @Test
    void createAccount_happyPath_setsZeroBalanceAndConstantFields() {
        String userId = "usr-abc123def456";
        User user = stubUser(userId);
        when(userRepository.findByUserId(userId)).thenReturn(Optional.of(user));
        when(idGenerator.accountNumber()).thenReturn("01123456");
        when(accountRepository.save(any(BankAccount.class))).thenAnswer(inv -> inv.getArgument(0));

        BankAccountResponse response = accountService.createAccount(
                new CreateBankAccountRequest("My Account", AccountType.PERSONAL), userId);

        assertThat(response.accountNumber()).isEqualTo("01123456");
        assertThat(response.balance()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(response.sortCode()).isEqualTo("10-10-10");
        assertThat(response.currency()).isEqualTo("GBP");
        assertThat(response.createdTimestamp()).isNotNull();
        assertThat(response.updatedTimestamp()).isEqualTo(response.createdTimestamp());

        ArgumentCaptor<BankAccount> captor = ArgumentCaptor.forClass(BankAccount.class);
        verify(accountRepository).save(captor.capture());
        assertThat(captor.getValue().getUser()).isSameAs(user);
    }

    @Test
    void createAccount_userNotFound_throwsUserNotFoundException() {
        when(userRepository.findByUserId("usr-unknown")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> accountService.createAccount(
                new CreateBankAccountRequest("My Account", AccountType.PERSONAL), "usr-unknown"))
                .isInstanceOf(UserNotFoundException.class);

        verify(accountRepository, never()).save(any());
    }

    @Test
    void getAccount_notFound_throwsAccountNotFoundException() {
        when(accountRepository.findByAccountNumber("01999999")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> accountService.getAccount("01999999", "usr-abc123def456"))
                .isInstanceOf(AccountNotFoundException.class);
    }

    @Test
    void getAccount_notOwner_throwsForbiddenException() {
        BankAccount account = stubAccount("01123456", "usr-owner111111");
        when(accountRepository.findByAccountNumber("01123456")).thenReturn(Optional.of(account));

        assertThatThrownBy(() -> accountService.getAccount("01123456", "usr-intruder222"))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void updateAccount_partialUpdate_onlyUpdatesProvidedFields() {
        BankAccount account = stubAccount("01123456", "usr-abc123def456");
        account.setName("Old Name");
        account.setAccountType(AccountType.PERSONAL);
        when(accountRepository.findByAccountNumber("01123456")).thenReturn(Optional.of(account));
        when(accountRepository.save(any(BankAccount.class))).thenAnswer(inv -> inv.getArgument(0));

        // Only updating name, not accountType
        BankAccountResponse response = accountService.updateAccount(
                "01123456", new UpdateBankAccountRequest("New Name", null), "usr-abc123def456");

        assertThat(response.name()).isEqualTo("New Name");
        assertThat(response.accountType()).isEqualTo(AccountType.PERSONAL);
    }

    @Test
    void deleteAccount_notFound_throwsAccountNotFoundException() {
        when(accountRepository.findByAccountNumber("01000000")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> accountService.deleteAccount("01000000", "usr-abc123def456"))
                .isInstanceOf(AccountNotFoundException.class);
    }

    @Test
    void deleteAccount_notOwner_throwsForbiddenException() {
        BankAccount account = stubAccount("01123456", "usr-owner111111");
        when(accountRepository.findByAccountNumber("01123456")).thenReturn(Optional.of(account));

        assertThatThrownBy(() -> accountService.deleteAccount("01123456", "usr-intruder222"))
                .isInstanceOf(ForbiddenException.class);

        verify(accountRepository, never()).delete(any());
    }
}
