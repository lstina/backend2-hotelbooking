package org.example.pensionat.booking.service;

import jakarta.transaction.Transactional;
import org.example.pensionat.booking.BookingStatus;
import org.example.pensionat.booking.model.Booking;
import org.example.pensionat.booking.model.CreateBookingRequest;
import org.example.pensionat.booking.repository.BookingRepository;
import org.example.pensionat.customer.client.CustomerClient;
import org.example.pensionat.error.BadRequestException;
import org.example.pensionat.error.NotFoundException;
import org.example.pensionat.room.RoomType;
import org.example.pensionat.room.model.Room;
import org.example.pensionat.room.repository.RoomRepository;
import org.example.pensionat.utils.Validations;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.temporal.ChronoUnit;

import java.time.LocalDate;
import java.util.List;


@Service
public class BookingService {

    private static final int extra_bed_price_per_night = 200;

    private final BookingRepository bookingRepository;
    private final RoomRepository roomRepository;
    private final CustomerClient customerClient;

    public BookingService(BookingRepository bookingRepository, RoomRepository roomRepository, CustomerClient customerClient) {
        this.bookingRepository = bookingRepository;
        this.roomRepository = roomRepository;
        this.customerClient = customerClient;
    }

    public List<Booking> getAllBookings() {
        return bookingRepository.findAll();
    }

    public List<Booking> getBookingByCustomerId(long customerId) {
        return bookingRepository.findByCustomerId(customerId);
    }

    public boolean hasActiveBookings(long customerId) {
        return bookingRepository.existsByCustomerIdAndStatusAndEndDateGreaterThanEqual(
                customerId, BookingStatus.ACTIVE, LocalDate.now());
    }

    public int getTotalPrice(Room room, LocalDate startDate, LocalDate endDate, boolean extraBed) {

        long numberOfNights = ChronoUnit.DAYS.between(startDate, endDate);
        int totalPrice = room.getPrice() * (int) numberOfNights;

        if (extraBed) {
            totalPrice += extra_bed_price_per_night * (int) numberOfNights;
        }
        return totalPrice;
    }

    @Transactional
    public Booking createBooking(CreateBookingRequest request) {

        Room room = roomRepository.findById(request.roomId()).orElseThrow(() -> new NotFoundException("Rummet finns inte"));

        validateBookingDates(request.startDate(), request.endDate());
        validateRoomAvailability(request.roomId(), request.startDate(), request.endDate(), null);
        validateExtraBed(room, request.extraBed());
        customerClient.getCustomer(request.customerId());

        Booking booking = new Booking(request.customerId(), room, request.startDate(), request.endDate(), request.extraBed(), BookingStatus.ACTIVE);

        return bookingRepository.save(booking);
    }

    @Transactional
    public Booking cancelBooking(Long bookingId, Long customerId) {

        Booking booking = getOwnedBooking(bookingId, customerId);

        booking.setStatus(BookingStatus.CANCELLED);
        return bookingRepository.save(booking);
    }

    private void validateRoomAvailability(Long roomId, LocalDate start, LocalDate end, Long bookingIdToIgnore) {
        List<Booking> bookings = bookingRepository.findByRoom_IdAndStatus(roomId, BookingStatus.ACTIVE);

        for (Booking existingBooking : bookings) {
            if (bookingIdToIgnore != null && bookingIdToIgnore.equals(existingBooking.getId())) {
                continue;
            }

            boolean overlap = !start.isAfter(existingBooking.getEndDate()) && !end.isBefore(existingBooking.getStartDate());

            if (overlap) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Rummet är redan bokat under valt datum");
            }
        }
    }

    private void validateExtraBed(Room room, boolean extraBedRequested) {

        if (extraBedRequested && room.getRoomType() != RoomType.DOUBLE) {
            throw new BadRequestException("Detta rum stödjer inte extrasäng");
        }
    }

    @Transactional
    public Booking changeBookingDate(Long bookingId, Long customerId, LocalDate startDate, LocalDate endDate) {

        Booking booking = getOwnedBooking(bookingId, customerId);
        validateBookingDates(startDate, endDate);
        validateRoomAvailability(booking.getRoom().getId(), startDate, endDate, bookingId);

        booking.setStartDate(startDate);
        booking.setEndDate(endDate);

        return bookingRepository.save(booking);
    }

    private void validateBookingDates(LocalDate start, LocalDate end) {
        Validations.validateDateRange(start, end);
        if (start.isBefore(LocalDate.now())) {
            throw new BadRequestException("Startdatum kan inte vara bakåt i tiden");
        }
    }

    @Transactional
    public void updateExpiredBookings() {

        List<Booking> bookings = bookingRepository.findAll();

        for (Booking booking : bookings) {

            if (booking.getStatus() == BookingStatus.ACTIVE && booking.getEndDate().isBefore(LocalDate.now())) {
                booking.setStatus(BookingStatus.CANCELLED);
            }
        }

        bookingRepository.saveAll(bookings);
    }

    public Booking getOwnedBooking(Long bookingId, Long customerId) {
        if (customerId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Du måste logga in");
        }
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new NotFoundException("Bokningen finns inte"));
        if (booking.getCustomerId() != customerId) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Du har inte tillgång till bokningen");
        }
        return booking;
    }
}
