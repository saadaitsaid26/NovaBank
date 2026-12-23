package io.novabank.accounts.client;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "customers-service")
public interface CustomerApiClient {

    @GetMapping("/customers/{id}")
    @CircuitBreaker(name = "customersService", fallbackMethod = "fallbackCustomer")
    CustomerSummary getCustomerById(@PathVariable Long id);

    default CustomerSummary fallbackCustomer(Long id, Exception exception) {
        return CustomerSummary.builder()
                .id(id)
                .name("Not Available")
                .email("Not Available")
                .build();
    }
}
