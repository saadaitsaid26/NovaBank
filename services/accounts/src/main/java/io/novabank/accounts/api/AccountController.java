package io.novabank.accounts.api;

import io.novabank.accounts.application.AccountService;
import io.novabank.accounts.domain.BankAccount;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/accounts")
public class AccountController {

    private final AccountService accountService;

    @GetMapping
    public List<BankAccount> getAllBankAccounts() {
        return accountService.getAllBankAccounts();
    }

    @GetMapping("/{id}")
    public BankAccount getBankAccountById(@PathVariable UUID id) {
        return accountService.getBankAccountById(id);
    }

    @PostMapping
    public BankAccount saveBankAccount(BankAccount bankAccount) {
        return accountService.saveBankAccount(bankAccount);
    }
}
