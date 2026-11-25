package org.example.pensionat.customer.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.example.pensionat.booking.BookingStatus;
import org.example.pensionat.booking.model.Booking;
import org.example.pensionat.booking.service.BookingService;
import org.example.pensionat.customer.model.CreateCustomerRequest;
import org.example.pensionat.customer.model.Customer;
import org.example.pensionat.customer.model.UpdateCustomerRequest;
import org.example.pensionat.customer.service.CustomerService;
import org.example.pensionat.room.model.Room;
import org.example.pensionat.room.service.RoomService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

import static org.example.pensionat.customer.service.CustomerService.CUSTOMER_ID_SESSION_ATTRIBUTE;

@Controller
@RequestMapping("/customers")
public class CustomerController {

    private final CustomerService customerService;
    private final BookingService bookingService;
    private final RoomService roomService;

    public CustomerController(CustomerService customerService, BookingService bookingService, RoomService roomService) {
        this.customerService = customerService;
        this.bookingService = bookingService;
        this.roomService = roomService;
    }

    @GetMapping
    public String customers(@SessionAttribute(name = CUSTOMER_ID_SESSION_ATTRIBUTE, required = false) Long customerId,
                            Model model) {
        Customer active = customerService.getCustomerById(customerId);
        if (active == null) {
            return "redirect:/";
        }
        List<Booking> currentBookings = bookingService.getBookingByCustomerId(active.getId());
        model.addAttribute(
                "bookings", currentBookings
        );
        model.addAttribute(
                "customer", active
        );
        model.addAttribute("activeStatus",
                BookingStatus.ACTIVE
        );

        return "customers";
    }

    @GetMapping("/form")
    public String showCustomerForm(

            @RequestParam Long roomId,
            @RequestParam String startDate,
            @RequestParam String endDate,
            @RequestParam(defaultValue = "false") boolean extraBed,

            Model model
    ) {

        model.addAttribute("roomId", roomId);
        model.addAttribute("startDate", startDate);
        model.addAttribute("endDate", endDate);
        model.addAttribute("extraBed", extraBed);

        return "customer-form";
    }

    @PostMapping("/edit")
    public String editCustomer(@RequestParam String firstName,
                               @RequestParam String lastName,
                               @RequestParam String phoneNumber,
                               @RequestParam(defaultValue = "") String password,
                               @RequestParam(defaultValue = "") String newPassword,
                               @SessionAttribute(name = CUSTOMER_ID_SESSION_ATTRIBUTE, required = false) Long customerId,
                               RedirectAttributes redirect) {

        Customer customer = customerService.getCustomerById(customerId);
        if (customer == null) {
            return "redirect:/";
        }

        UpdateCustomerRequest request = new UpdateCustomerRequest(firstName, lastName, phoneNumber, password, newPassword);
        if (customerService.updateProfile(customer, request)) {
            String message = "Profilen uppdaterad";
            if (!newPassword.isBlank()) {
                message = "Profilen uppdaterad och lösenord ändrat";
            }
            redirect.addFlashAttribute("message", message);
            redirect.addFlashAttribute("color", "success");
        } else {
            redirect.addFlashAttribute("message", "Profilen uppdaterades inte, försök igen");
            redirect.addFlashAttribute("color", "error");
        }
        return "redirect:/customers/edit";
    }

    @GetMapping("/edit")
    public String editCustomer(@SessionAttribute(name = CUSTOMER_ID_SESSION_ATTRIBUTE, required = false) Long customerId,
                               Model model) {
        Customer customer = customerService.getCustomerById(customerId);
        if (customer == null) {
            return "redirect:/";
        }

        model.addAttribute("customer", customer);
        return "customer-edit";
    }

    @PostMapping
    public String createCustomer(
            @RequestParam String firstName,
            @RequestParam String lastName,
            @RequestParam String email,
            @RequestParam String phoneNumber,
            @RequestParam String password,
            HttpServletRequest servletRequest
    ) {

        CreateCustomerRequest request = new CreateCustomerRequest(
                firstName,
                lastName,
                email,
                phoneNumber,
                password
        );

        Customer customer = customerService.createCustomer(request);
        signIn(servletRequest, customer);

        return "redirect:/customers";
    }

    @PostMapping("/booking")
    public String createCustomerWhileBooking(

            @RequestParam String firstName,
            @RequestParam String lastName,
            @RequestParam String email,
            @RequestParam String phoneNumber,
            @RequestParam String password,

            @RequestParam Long roomId,
            @RequestParam String startDate,
            @RequestParam String endDate,
            @RequestParam boolean extraBed,

            HttpServletRequest servletRequest,
            Model model

    ) {

        CreateCustomerRequest request = new CreateCustomerRequest(
                firstName,
                lastName,
                email,
                phoneNumber,
                password
        );

        Customer customer = customerService.createCustomer(request);

        signIn(servletRequest, customer);

        Room room = roomService.getRoomById(roomId);

        int totalPrice = bookingService.getTotalPrice(
                room,
                java.time.LocalDate.parse(startDate),
                java.time.LocalDate.parse(endDate),
                extraBed
        );

        model.addAttribute("customer", customer);
        model.addAttribute("room", room);
        model.addAttribute("roomId", roomId);
        model.addAttribute("startDate", startDate);
        model.addAttribute("endDate", endDate);
        model.addAttribute("extraBed", extraBed);
        model.addAttribute("totalPrice", totalPrice);

        return "booking-form";
    }

    @PostMapping("/login")
    public String login(
            @RequestParam String email,
            @RequestParam String password,
            HttpServletRequest servletRequest,
            Model model
    ) {
        Customer customer = customerService.loginCustomer(email, password);
        if (customer == null) {
            model.addAttribute("loginError", "Fel användarnman eller lösen");
            model.addAttribute("title", "Välkommen till Hotellbokning");
            model.addAttribute("subtitle", "Sök lediga rum och boka");
            return "index";
        }
        signIn(servletRequest, customer);
        return "redirect:/customers";
    }

    @PostMapping("/delete")
    public String deleteCustomer(@SessionAttribute(name = CUSTOMER_ID_SESSION_ATTRIBUTE, required = false) Long customerId,
                                 HttpSession session, Model model) {
        Customer active = customerService.getCustomerById(customerId);
        if (active == null) {
            return "redirect:/";
        }
        boolean deleted = customerService.deleteCustomer(active);

        if (!deleted) {
            List<Booking> currentBookings = bookingService.getBookingByCustomerId(active.getId());

            model.addAttribute("customer", active);
            model.addAttribute("bookings", currentBookings);
            model.addAttribute("activeStatus", BookingStatus.ACTIVE);
            model.addAttribute("deleteError", "Du har aktiva bokningar, du kan inte radera ditt konto");

            return "customers";
        }
        model.addAttribute("successMessage", "Ditt konto har raderats");
        model.addAttribute("title", "Välkommen till Hotellbokning");
        model.addAttribute("subtitle", "Sök lediga rum och boka");
        session.invalidate();
        model.addAttribute("activeCustomer", null);
        return "index";
    }

    @GetMapping("/logout")
    public String logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        return "redirect:/";
    }

    private void signIn(HttpServletRequest request, Customer customer) {
        HttpSession session = request.getSession();
        request.changeSessionId();
        session.setAttribute(CUSTOMER_ID_SESSION_ATTRIBUTE, customer.getId());
    }
}




