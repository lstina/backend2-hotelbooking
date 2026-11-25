package org.example.customerservice.customer.controller;

import jakarta.validation.Valid;
import org.example.customerservice.customer.model.CreateCustomerRequest;
import org.example.customerservice.customer.model.CustomerResponse;
import org.example.customerservice.customer.model.LoginRequest;
import org.example.customerservice.customer.model.UpdateCustomerRequest;
import org.example.customerservice.customer.service.CustomerService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping("/api/customers")
public class CustomerRestController {

    private final CustomerService customerService;

    public CustomerRestController(CustomerService customerService) {
        this.customerService = customerService;
    }

    @GetMapping("/{id}")
    public CustomerResponse getCustomer(@PathVariable long id) {
        return customerService.getCustomer(id);
    }

    @PostMapping
    public ResponseEntity<CustomerResponse> createCustomer(@RequestBody @Valid CreateCustomerRequest request) {
        CustomerResponse customer = customerService.createCustomer(request);
        return ResponseEntity.created(URI.create("/api/customers/" + customer.id())).body(customer);
    }

    @PutMapping("/{id}")
    public CustomerResponse updateCustomer(@PathVariable long id, @RequestBody @Valid UpdateCustomerRequest request) {
        return customerService.updateCustomer(id, request);
    }

    @PostMapping("/login")
    public CustomerResponse login(@RequestBody @Valid LoginRequest request) {
        return customerService.login(request);
    }
}
