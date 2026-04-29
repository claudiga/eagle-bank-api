package org.eagle.feature.account.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.eagle.feature.account.dto.BankAccountResponse;
import org.eagle.feature.account.dto.CreateBankAccountRequest;
import org.eagle.feature.account.dto.ListBankAccountsResponse;
import org.eagle.feature.account.dto.UpdateBankAccountRequest;
import org.eagle.feature.account.service.AccountService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/accounts")
@RequiredArgsConstructor
public class AccountController {

    private final AccountService accountService;

    @PostMapping
    public ResponseEntity<BankAccountResponse> createAccount(
            @Valid @RequestBody CreateBankAccountRequest request, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(accountService.createAccount(request, auth.getName()));
    }

    @GetMapping
    public ResponseEntity<ListBankAccountsResponse> listAccounts(Authentication auth) {
        return ResponseEntity.ok(accountService.listAccounts(auth.getName()));
    }

    @GetMapping("/{accountNumber}")
    public ResponseEntity<BankAccountResponse> getAccount(
            @PathVariable String accountNumber, Authentication auth) {
        return ResponseEntity.ok(accountService.getAccount(accountNumber, auth.getName()));
    }

    @PatchMapping("/{accountNumber}")
    public ResponseEntity<BankAccountResponse> updateAccount(
            @PathVariable String accountNumber,
            @RequestBody UpdateBankAccountRequest request,
            Authentication auth) {
        return ResponseEntity.ok(accountService.updateAccount(accountNumber, request, auth.getName()));
    }

    @DeleteMapping("/{accountNumber}")
    public ResponseEntity<Void> deleteAccount(
            @PathVariable String accountNumber, Authentication auth) {
        accountService.deleteAccount(accountNumber, auth.getName());
        return ResponseEntity.noContent().build();
    }
}
