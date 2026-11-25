package org.example.customerservice.customer.model;

public record CustomerResponse(long id, String firstName, String lastName, String email, String phoneNumber) {

    public static CustomerResponse from(Customer customer) {
        return new CustomerResponse(
                customer.getId(), customer.getFirstName(), customer.getLastName(),
                customer.getEmail(), customer.getPhoneNumber()
        );
    }
}
