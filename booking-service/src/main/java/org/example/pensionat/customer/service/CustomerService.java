package org.example.pensionat.customer.service;

import org.example.pensionat.booking.BookingStatus;
import org.example.pensionat.booking.repository.BookingRepository;
import org.example.pensionat.customer.model.CreateCustomerRequest;
import org.example.pensionat.customer.model.Customer;
import org.example.pensionat.customer.model.UpdateCustomerRequest;
import org.example.pensionat.booking.model.Booking;
import org.example.pensionat.customer.repository.CustomerRepository;
import org.example.pensionat.utils.encoder.Encoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CustomerService {

    public static final String CUSTOMER_ID_SESSION_ATTRIBUTE = "customerId";

    private final CustomerRepository customerRepository;
    private final BookingRepository bookingRepository;

    public CustomerService(CustomerRepository customerRepository, BookingRepository bookingRepository) {
        this.customerRepository = customerRepository;
        this.bookingRepository = bookingRepository;
    }

    public List<Customer> getAllCustomers() {
        return customerRepository.findAll();
    }

    public Customer getCustomerById(Long customerId) {
        if (customerId == null) {
            return null;
        }
        return customerRepository.findById(customerId).orElse(null);
    }

    public Customer createCustomer(CreateCustomerRequest request) {
        Customer customer = new Customer(request.firstName(), request.lastName(), request.email(), request.phoneNumber(), Encoder.hashPassword(request.password()));
        return customerRepository.save(customer);
    }

    public Customer loginCustomer(String email, String password) {

        if (email == null || email.isBlank()) {
            return null;
        }
        if (password == null || password.isBlank()) {
            return null;
        }

        Customer customer = customerRepository.findByEmail(email);
        if (customer == null || !Encoder.checkPassword(password, customer.getPassword())) {
            return null;
        }
        return customer;
    }

    public boolean updateProfile(Customer customer, UpdateCustomerRequest request) {
        boolean currentPasswordGiven = request.currentPassword() != null && !request.currentPassword().isBlank();
        boolean newPasswordGiven = request.newPassword() != null && !request.newPassword().isBlank();
        if (currentPasswordGiven != newPasswordGiven) {
            return false;
        }
        if (newPasswordGiven) {
            if (!Encoder.checkPassword(request.currentPassword(), customer.getPassword())) {
                return false;
            }
            customer.setPassword(Encoder.hashPassword(request.newPassword()));
        }

        customer.setFirstName(request.firstName());
        customer.setLastName(request.lastName());
        customer.setPhoneNumber(request.phoneNumber());
        customerRepository.save(customer);
        return true;
    }

    public boolean deleteCustomer(Customer customer) {
        boolean hasActiveBookings = bookingRepository.existsByCustomer_IdAndStatus(customer.getId(), BookingStatus.ACTIVE);

        if (hasActiveBookings) {
            return false;
        }
        List<Booking> bookings = bookingRepository.findByCustomerId(customer.getId());
        bookingRepository.deleteAll(bookings);
        customerRepository.delete(customer);
        return true;
    }
}
