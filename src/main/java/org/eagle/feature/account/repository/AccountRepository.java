package org.eagle.feature.account.repository;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.eagle.feature.account.entity.BankAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AccountRepository extends JpaRepository<BankAccount, Long> {

    Optional<BankAccount> findByAccountNumber(String accountNumber);

    List<BankAccount> findByUserUserId(String userId);

    boolean existsByUserUserId(String userId);

    // Pessimistic write lock — issues SELECT ... FOR UPDATE so concurrent transactions
    // touching the same account block at this query until the holder commits.
    // Use only inside an @Transactional boundary, and only on the balance-update path.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from BankAccount a where a.accountNumber = :accountNumber")
    Optional<BankAccount> findByAccountNumberForUpdate(@Param("accountNumber") String accountNumber);
}
