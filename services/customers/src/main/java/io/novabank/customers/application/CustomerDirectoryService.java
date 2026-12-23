package io.novabank.customers.application;

import java.util.List;
import io.novabank.customers.domain.Customer;
import io.novabank.customers.dto.CustomerDraft;
import io.novabank.customers.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CustomerDirectoryService {

    private final CustomerRepository customerRepository;

    @McpTool(description = "Get all customers")
    public List<Customer> getAllCustomers() {
        return customerRepository.findAll();
    }

    @McpTool(description = "Find Customer By id")
    public Customer getCustomerById(@McpToolParam(description = "The id of the customer") Long id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Customer not found"));
    }

    public void saveCustomer(Customer customer) {
        customerRepository.save(customer);
    }

    @McpTool(description = "Save Customer")
    public void saveCustomerByAIAgent(
            @McpToolParam(description = "Customer to save (name,email)") CustomerDraft customer) {
        Customer entity = Customer.builder()
                .name(customer.getName())
                .email(customer.getEmail())
                .build();
        customerRepository.save(entity);
    }
}
