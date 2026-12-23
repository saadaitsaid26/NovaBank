package io.novabank.accounts;

import io.novabank.accounts.application.AccountService;
import io.novabank.accounts.domain.BankAccount;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
@EnableFeignClients
public class AccountsApplication {

    public static void main(String[] args) {
        SpringApplication.run(AccountsApplication.class, args);
    }

    @Bean
    CommandLineRunner seedAccounts(AccountService accountService) {
        return args -> {
            for (int customer = 1; customer <= 3; customer++) {
                for (int index = 1; index <= 5; index++) {
                    BankAccount account = BankAccount.builder()
                            .type(Math.random() < 0.5 ? "SAVINGS-ACCOUNT" : "CURRENT-ACCOUNT")
                            .balance(10000 + Math.random() * 1000000)
                            .customerId((long) customer)
                            .build();
                    accountService.saveBankAccount(account);
                }
            }
        };
    }
}
