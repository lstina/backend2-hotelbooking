package org.example.pensionat.booking.controller;

import jakarta.servlet.http.HttpServletResponse;
import org.example.pensionat.booking.model.Booking;
import org.example.pensionat.booking.model.CreateBookingRequest;
import org.example.pensionat.booking.service.BookingService;
import org.example.pensionat.customer.model.CustomerResponse;
import org.example.pensionat.customer.service.CustomerService;
import org.example.pensionat.room.model.Room;
import org.example.pensionat.room.service.RoomService;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;

import static org.example.pensionat.customer.service.CustomerService.CUSTOMER_ID_SESSION_ATTRIBUTE;


@Controller
@RequestMapping("/bookings")
public class BookingController {

    private final BookingService bookingService;
    private final CustomerService customerService;
    private final RoomService roomService;

    public BookingController(BookingService bookingService, CustomerService customerService, RoomService roomService) {
        this.bookingService = bookingService;
        this.customerService = customerService;
        this.roomService = roomService;
    }

    @GetMapping("/form")
    public String showBookingForm(

            @RequestParam Long roomId,
            @RequestParam String startDate,
            @RequestParam String endDate,
            @RequestParam(defaultValue = "false") boolean extraBed,
            @SessionAttribute(name = CUSTOMER_ID_SESSION_ATTRIBUTE, required = false) Long customerId,
            HttpServletResponse response,
            Model model
    ) {

        CustomerResponse activeCustomer;
        try {
            activeCustomer = customerService.getCustomerById(customerId);
        } catch (ResponseStatusException exception) {
            response.setStatus(exception.getStatusCode().value());
            model.addAttribute("message", exception.getReason());
            return "booking-result";
        }

        model.addAttribute("roomId", roomId);
        model.addAttribute("startDate", startDate);
        model.addAttribute("endDate", endDate);
        model.addAttribute("extraBed", extraBed);

        if (activeCustomer == null) {
            return "customer-form";
        }

        Room room = roomService.getRoomById(roomId);
        int totalPrice = bookingService.getTotalPrice(
                room,
                LocalDate.parse(startDate),
                LocalDate.parse(endDate),
                extraBed
        );

        model.addAttribute("customer", activeCustomer);
        model.addAttribute("room", room);
        model.addAttribute("totalPrice", totalPrice);

        return "booking-form";
    }

    @PostMapping
    public String createBooking(

            @RequestParam Long roomId,
            @RequestParam LocalDate startDate,
            @RequestParam LocalDate endDate,
            @RequestParam(defaultValue = "false") boolean extraBed,
            @SessionAttribute(name = CUSTOMER_ID_SESSION_ATTRIBUTE, required = false) Long customerId,
            HttpServletResponse response,
            Model model
    ) {

        if (customerId == null) {
            model.addAttribute("roomId", roomId);
            model.addAttribute("startDate", startDate);
            model.addAttribute("endDate", endDate);
            model.addAttribute("extraBed", extraBed);
            return "customer-form";
        }

        CreateBookingRequest request =
                new CreateBookingRequest(
                        customerId,
                        roomId,
                        startDate,
                        endDate,
                        extraBed
                );

        try {
            bookingService.createBooking(request);
        } catch (ResponseStatusException exception) {
            response.setStatus(exception.getStatusCode().value());
            model.addAttribute("message", exception.getReason());
            return "booking-result";
        }

        model.addAttribute(
                "message",
                "Bokning skapad!"
        );

        return "booking-result";
    }

    @PostMapping("/cancel/{id}")
    public String cancelBooking(
            @PathVariable Long id,
            @SessionAttribute(name = CUSTOMER_ID_SESSION_ATTRIBUTE, required = false) Long customerId,
            Model model
    ) {
        bookingService.cancelBooking(id, customerId);

        model.addAttribute(
                "message",
                "Bokning avbruten!"
        );

        return "booking-result";
    }

    @GetMapping("/changedate/{id}")
    public String changedate(
            @PathVariable Long id,
            @SessionAttribute(name = CUSTOMER_ID_SESSION_ATTRIBUTE, required = false) Long customerId,
            Model model
    ) {
        Booking booking = bookingService.getOwnedBooking(id, customerId);
        model.addAttribute("booking", booking);
        return "customers-date-selection";
    }

    @PostMapping("/changedate/{id}")
    public String changeDateBooking(

            @PathVariable("id") Long bookingId,
            @RequestParam LocalDate startDate,
            @RequestParam LocalDate endDate,
            @SessionAttribute(name = CUSTOMER_ID_SESSION_ATTRIBUTE, required = false) Long customerId,
            Model model
    ) {
        bookingService.changeBookingDate(bookingId, customerId, startDate, endDate);

        model.addAttribute(
                "message",
                "Bokning ändrad!"
        );

        return "booking-result";
    }
}

