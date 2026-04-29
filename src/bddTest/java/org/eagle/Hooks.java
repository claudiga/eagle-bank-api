package org.eagle;

import io.cucumber.java.After;
import lombok.RequiredArgsConstructor;
import org.eagle.feature.account.repository.AccountRepository;
import org.eagle.feature.transaction.repository.TransactionRepository;
import org.eagle.feature.user.repository.UserRepository;

@RequiredArgsConstructor
public class Hooks {

    private final TransactionRepository transactionRepository;
    private final AccountRepository accountRepository;
    private final UserRepository userRepository;

    @After
    public void cleanUp() {
        transactionRepository.deleteAll();
        accountRepository.deleteAll();
        userRepository.deleteAll();
    }
}
