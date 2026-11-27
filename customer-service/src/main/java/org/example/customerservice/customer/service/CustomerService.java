package org.example.customerservice.customer.service;

import org.example.customerservice.customer.client.BookingClient;
import org.example.customerservice.customer.model.CreateCustomerRequest;
import org.example.customerservice.customer.model.Customer;
import org.example.customerservice.customer.model.CustomerResponse;
import org.example.customerservice.customer.model.LoginRequest;
import org.example.customerservice.customer.model.UpdateCustomerRequest;
import org.example.customerservice.customer.repository.CustomerRepository;
import org.example.customerservice.utils.encoder.Encoder;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Service
public class CustomerService {

    private static final int MAX_PASSWORD_BYTES = 72;

    private final CustomerRepository customerRepository;
    private final BookingClient bookingClient;

    public CustomerService(CustomerRepository customerRepository, BookingClient bookingClient) {
        this.customerRepository = customerRepository;
        this.bookingClient = bookingClient;
    }

    public CustomerResponse getCustomer(long id) {
        return CustomerResponse.from(findCustomer(id));
    }

    @Transactional
    public void deleteCustomer(long id) {
        Customer customer = findCustomer(id);
        if (bookingClient.hasActiveBookings(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Kunden har aktiva bokningar och kan inte raderas");
        }
        customerRepository.delete(customer);
    }

    public CustomerResponse createCustomer(CreateCustomerRequest request) {
        validatePasswordLength(request.password());
        String email = normalizeEmail(request.email());
        if (email.length() > 255) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "E-postadressen får vara högst 255 tecken");
        }
        if (customerRepository.findByEmail(email) != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "E-postadressen är redan registrerad");
        }

        Customer customer = new Customer(
                request.firstName(), request.lastName(), email,
                request.phoneNumber(), Encoder.hashPassword(request.password())
        );
        try {
            return CustomerResponse.from(customerRepository.save(customer));
        } catch (DataIntegrityViolationException exception) {
            if (customerRepository.findByEmail(email) != null) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "E-postadressen är redan registrerad");
            }
            throw exception;
        }
    }

    @Transactional
    public CustomerResponse updateCustomer(long id, UpdateCustomerRequest request) {
        Customer customer = findCustomer(id);
        boolean currentPasswordGiven = request.currentPassword() != null && !request.currentPassword().isBlank();
        boolean newPasswordGiven = request.newPassword() != null && !request.newPassword().isBlank();
        if (currentPasswordGiven != newPasswordGiven) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ange både nuvarande och nytt lösenord");
        }

        if (newPasswordGiven) {
            validatePasswordLength(request.currentPassword());
            validatePasswordLength(request.newPassword());
            if (!Encoder.checkPassword(request.currentPassword(), customer.getPassword())) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Nuvarande lösenord är fel");
            }
            customer.setPassword(Encoder.hashPassword(request.newPassword()));
        }

        customer.setFirstName(request.firstName());
        customer.setLastName(request.lastName());
        customer.setPhoneNumber(request.phoneNumber());
        return CustomerResponse.from(customer);
    }

    public CustomerResponse login(LoginRequest request) {
        validatePasswordLength(request.password());
        Customer customer = customerRepository.findByEmail(normalizeEmail(request.email()));
        if (customer == null || !Encoder.checkPassword(request.password(), customer.getPassword())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Fel e-postadress eller lösenord");
        }
        return CustomerResponse.from(customer);
    }

    private Customer findCustomer(long id) {
        if (id <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Kund-id måste vara större än noll");
        }
        return customerRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Kunden finns inte"));
    }

    private String normalizeEmail(String email) {
        return email.toLowerCase(Locale.ROOT);
    }

    private void validatePasswordLength(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Lösenordet får vara högst 72 byte");
        }
    }
}
