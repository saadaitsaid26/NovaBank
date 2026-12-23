package io.novabank.customers.api;

import java.util.List;
import io.novabank.customers.application.CustomerDirectoryService;
import io.novabank.customers.domain.Customer;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/customers")
public class CustomerController {

    private final CustomerDirectoryService customerDirectory;

    @GetMapping
    public List<Customer> getAllCustomers() {
        return customerDirectory.getAllCustomers();
    }

    @GetMapping("/{id}")
    public Customer getCustomerById(@PathVariable Long id) {
        return customerDirectory.getCustomerById(id);
    }

    @PostMapping
    public void saveCustomer(@RequestBody Customer customer) {
        customerDirectory.saveCustomer(customer);
    }
}
