package org.eagle.feature.account.service;

import java.time.Instant;
import java.util.List;

import lombok.RequiredArgsConstructor;
import org.eagle.common.IdGenerator;
import org.eagle.common.error.AccountNotFoundException;
import org.eagle.common.error.ForbiddenException;
import org.eagle.common.error.UserNotFoundException;
import org.eagle.feature.account.dto.BankAccountResponse;
import org.eagle.feature.account.dto.CreateBankAccountRequest;
import org.eagle.feature.account.dto.ListBankAccountsResponse;
import org.eagle.feature.account.dto.UpdateBankAccountRequest;
import org.eagle.feature.account.entity.BankAccount;
import org.eagle.feature.account.repository.AccountRepository;
import org.eagle.feature.account.utils.AccountMapper;
import org.eagle.feature.user.entity.User;
import org.eagle.feature.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AccountService {

    private final AccountRepository accountRepository;
    private final UserRepository userRepository;
    private final IdGenerator idGenerator;
    private final AccountMapper accountMapper;

    @Transactional
    public BankAccountResponse createAccount(CreateBankAccountRequest request, String userId) {
        User user = userRepository.findByUserId(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));
        BankAccount account = accountMapper.toEntity(
                request, user, idGenerator.accountNumber(), Instant.now());
        return accountMapper.toResponse(accountRepository.save(account));
    }

    @Transactional(readOnly = true)
    public ListBankAccountsResponse listAccounts(String userId) {
        List<BankAccountResponse> accounts = accountRepository.findByUserUserId(userId)
                .stream()
                .map(accountMapper::toResponse)
                .toList();
        return new ListBankAccountsResponse(accounts);
    }

    @Transactional(readOnly = true)
    public BankAccountResponse getAccount(String accountNumber, String userId) {
        BankAccount account = findAndAuthorize(accountNumber, userId);
        return accountMapper.toResponse(account);
    }

    @Transactional
    public BankAccountResponse updateAccount(String accountNumber, UpdateBankAccountRequest request, String userId) {
        BankAccount account = findAndAuthorize(accountNumber, userId);
        if (request.name() != null) account.setName(request.name());
        if (request.accountType() != null) account.setAccountType(request.accountType());
        account.setUpdatedTimestamp(Instant.now());
        return accountMapper.toResponse(accountRepository.save(account));
    }

    @Transactional
    public void deleteAccount(String accountNumber, String userId) {
        BankAccount account = findAndAuthorize(accountNumber, userId);
        // 409 check for associated transactions is deferred to the transaction slice
        accountRepository.delete(account);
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
