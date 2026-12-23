package io.novabank.accounts.application;

import io.novabank.accounts.client.CustomerApiClient;
import io.novabank.accounts.client.CustomerSummary;
import io.novabank.accounts.domain.BankAccount;
import io.novabank.accounts.dto.AccountDraft;
import io.novabank.accounts.repository.BankAccountRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AccountService {

    private final BankAccountRepository bankAccountRepository;
    private final CustomerApiClient customerApiClient;

    @McpTool(description = "Get all banks accounts")
    public List<BankAccount> getAllBankAccounts() {
        return bankAccountRepository.findAll();
    }

    @McpTool(description = "Get a bank account by its id")
    public BankAccount getBankAccountById(
            @McpToolParam(description = "The id of the bank account") UUID id) {
        BankAccount bankAccount = bankAccountRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Bank Account not found"));

        CustomerSummary customer = customerApiClient.getCustomerById(bankAccount.getCustomerId());
        bankAccount.setCustomer(customer);
        return bankAccount;
    }

    public BankAccount saveBankAccount(BankAccount bankAccount) {
        try {
            customerApiClient.getCustomerById(bankAccount.getCustomerId());
            bankAccount.setCreatedAt(LocalDate.now());
            return bankAccountRepository.save(bankAccount);
        } catch (Exception exception) {
            throw new RuntimeException(exception.getMessage());
        }
    }

    @McpTool(description = "Save a bank account")
    public BankAccount saveBankAccountByAIAgent(
            @McpToolParam(description = "The Bank Account (type,customerId,balance)") AccountDraft bankAccount) {
        try {
            CustomerSummary customer = customerApiClient.getCustomerById(bankAccount.getCustomerId());
            BankAccount entity = BankAccount.builder()
                    .customerId(customer.getId())
                    .type(bankAccount.getType())
                    .balance(bankAccount.getBalance())
                    .build();
            entity.setCreatedAt(LocalDate.now());
            return bankAccountRepository.save(entity);
        } catch (Exception exception) {
            throw new RuntimeException(exception.getMessage());
        }
    }
}
