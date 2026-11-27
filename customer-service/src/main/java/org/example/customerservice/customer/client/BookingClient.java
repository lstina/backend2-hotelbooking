package org.example.customerservice.customer.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.net.http.HttpClient;
import java.time.Duration;

@Component
public class BookingClient {

    private final RestClient restClient;

    public BookingClient(@Value("${booking-service.url}") String baseUrl) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(2))
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(Duration.ofSeconds(5));
        restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();
    }

    public boolean hasActiveBookings(long customerId) {
        try {
            ResponseEntity<String> response = restClient.get()
                    .uri("/api/bookings/customers/{customerId}/active", customerId)
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .toEntity(String.class);
            MediaType contentType = response.getHeaders().getContentType();
            String body = response.getBody();
            if (response.getStatusCode() == HttpStatus.OK && contentType != null
                    && MediaType.APPLICATION_JSON.isCompatibleWith(contentType) && body != null) {
                // JSON tillåter bara mellanslag, tabb, radmatning och vagnretur runt värdet.
                if (body.matches("[ \t\r\n]*true[ \t\r\n]*")) {
                    return true;
                }
                if (body.matches("[ \t\r\n]*false[ \t\r\n]*")) {
                    return false;
                }
            }
        } catch (RestClientException exception) {
            throw bookingServiceUnavailable();
        }
        throw bookingServiceUnavailable();
    }

    private ResponseStatusException bookingServiceUnavailable() {
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "Bokningstjänsten kan inte bekräfta kundens bokningar just nu. Försök igen senare.");
    }
}
