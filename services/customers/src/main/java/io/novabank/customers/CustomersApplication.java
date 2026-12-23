package io.novabank.customers;

import java.util.List;
import io.novabank.customers.application.CustomerDirectoryService;
import io.novabank.customers.domain.Customer;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class CustomersApplication {

    public static void main(String[] args) {
        SpringApplication.run(CustomersApplication.class, args);
    }

    @Bean
    CommandLineRunner seedCustomers(CustomerDirectoryService customerDirectory) {
        return args -> List.of("Amina", "Youssef", "Salma").forEach(name -> {
            Customer customer = Customer.builder()
                    .name(name)
                    .email(name.toLowerCase() + "@novabank.test")
                    .build();
            customerDirectory.saveCustomer(customer);
        });
    }
}
