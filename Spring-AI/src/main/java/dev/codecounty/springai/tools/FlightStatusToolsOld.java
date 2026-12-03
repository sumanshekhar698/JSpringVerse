package dev.codecounty.springai.tools;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import dev.codecounty.springai.dto.AviationStackFlightResponse;
import dev.codecounty.springai.dto.AviationStackFlightResponse.FlightItem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Description;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.List;
import java.util.function.Function;

@Deprecated
@Configuration
public class FlightStatusToolsOld {

    private static final Logger log = LoggerFactory.getLogger(FlightStatusToolsOld.class);

    private final RestClient restClient;
    private final String accessKey;

    public FlightStatusToolsOld(
            @Value("${app.flight-api.base-url:https://api.aviationstack.com/v1}") String baseUrl,
            @Value("${app.flight-api.access-key:}") String accessKey,
            @Value("${app.flight-api.connect-timeout-ms:3000}") int connectTimeout,
            @Value("${app.flight-api.read-timeout-ms:4000}") int readTimeout
    ) {
        this.accessKey = accessKey;

        var requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofMillis(connectTimeout));
        requestFactory.setReadTimeout(Duration.ofMillis(readTimeout));

        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();
    }

    public record FlightStatusRequest(
            @JsonPropertyDescription("The airline IATA flight designator and flight number, e.g., '6E204', 'AI101', 'BA142'. Required.")
            String flightIata
    ) {
    }

    public record FlightStatusResponse(
            String flightIata,
            String airline,
            String departureAirport,
            String departureIata,
            String arrivalAirport,
            String arrivalIata,
            String status,             // scheduled, active, landed, cancelled, incident, diverted
            int departureDelayMinutes,
            int arrivalDelayMinutes,
            String scheduledDepartureTime,
            String actualOrEstimatedDepartureTime,
            String scheduledArrivalTime,
            String notes
    ) {
    }

    @Bean
    @Description("Retrieve real-world live flight status, departure/arrival schedules, cancellation status, and exact delay minutes for an airline flight using its IATA code.")
    public Function<FlightStatusRequest, FlightStatusResponse> flightStatusTool() {
        return request -> {
            if (request == null || request.flightIata() == null || request.flightIata().isBlank()) {
                return errorResponse("INVALID_INPUT", "A valid flight IATA number (e.g. 6E204) must be provided.");
            }

            String flightNumber = request.flightIata().trim().toUpperCase();

            if (accessKey == null || accessKey.isBlank()) {
                log.warn("AviationStack access key is missing. Returning unconfigured error.");
                return errorResponse(flightNumber, "Flight data provider API key is not configured on the server.");
            }

            try {
                log.info("Querying live flight tracking data for: {}", flightNumber);

                AviationStackFlightResponse response = restClient.get()
                        .uri(uriBuilder -> uriBuilder
                                .path("/flights")
                                .queryParam("access_key", accessKey)
                                .queryParam("flight_iata", flightNumber)
                                .queryParam("limit", 1)
                                .build())
                        .retrieve()
                        .body(AviationStackFlightResponse.class);

                List<FlightItem> flights = (response != null) ? response.data() : null;

                if (flights == null || flights.isEmpty()) {
                    return errorResponse(flightNumber, "No live flight records found for flight " + flightNumber + " on the operational network.");
                }

                FlightItem item = flights.get(0);

                int depDelay = (item.departure() != null && item.departure().delay() != null)
                        ? item.departure().delay() : 0;
                int arrDelay = (item.arrival() != null && item.arrival().delay() != null)
                        ? item.arrival().delay() : 0;

                String depTime = "N/A";
                if (item.departure() != null) {
                    depTime = (item.departure().actual() != null) ? item.departure().actual()
                            : (item.departure().estimated() != null ? item.departure().estimated()
                            : item.departure().scheduled());
                }

                return new FlightStatusResponse(
                        flightNumber,
                        item.airline() != null ? item.airline().name() : "Unknown Airline",
                        item.departure() != null ? item.departure().airport() : "Unknown",
                        item.departure() != null ? item.departure().iata() : "",
                        item.arrival() != null ? item.arrival().airport() : "Unknown",
                        item.arrival() != null ? item.arrival().iata() : "",
                        item.flightStatus() != null ? item.flightStatus().toUpperCase() : "UNKNOWN",
                        depDelay,
                        arrDelay,
                        item.departure() != null ? item.departure().scheduled() : "N/A",
                        depTime,
                        item.arrival() != null ? item.arrival().scheduled() : "N/A",
                        "Live tracking data retrieved directly from the air traffic feed."
                );

            } catch (Exception ex) {
                log.error("Failed to fetch live flight status for flight {}: {}", flightNumber, ex.getMessage(), ex);
                return errorResponse(flightNumber, "External air traffic service temporarily unavailable: " + ex.getMessage());
            }
        };
    }

    private FlightStatusResponse errorResponse(String flightIata, String note) {
        return new FlightStatusResponse(
                flightIata,
                "N/A",
                "N/A",
                "N/A",
                "N/A",
                "N/A",
                "UNAVAILABLE",
                0,
                0,
                "N/A",
                "N/A",
                "N/A",
                note
        );
    }
}