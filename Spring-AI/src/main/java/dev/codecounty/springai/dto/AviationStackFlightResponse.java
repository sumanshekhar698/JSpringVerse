package dev.codecounty.springai.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AviationStackFlightResponse(
        @JsonProperty("data") List<FlightItem> data
) {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record FlightItem(
            @JsonProperty("flight_date") String flightDate,
            @JsonProperty("flight_status") String flightStatus,
            @JsonProperty("departure") DepartureInfo departure,
            @JsonProperty("arrival") ArrivalInfo arrival,
            @JsonProperty("airline") AirlineInfo airline,
            @JsonProperty("flight") FlightDetail flight
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record DepartureInfo(
            @JsonProperty("airport") String airport,
            @JsonProperty("iata") String iata,
            @JsonProperty("scheduled") String scheduled,
            @JsonProperty("estimated") String estimated,
            @JsonProperty("actual") String actual,
            @JsonProperty("delay") Integer delay
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ArrivalInfo(
            @JsonProperty("airport") String airport,
            @JsonProperty("iata") String iata,
            @JsonProperty("scheduled") String scheduled,
            @JsonProperty("estimated") String estimated,
            @JsonProperty("actual") String actual,
            @JsonProperty("delay") Integer delay
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record AirlineInfo(
            @JsonProperty("name") String name,
            @JsonProperty("iata") String iata
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record FlightDetail(
            @JsonProperty("number") String number,
            @JsonProperty("iata") String iata,
            @JsonProperty("icao") String icao
    ) {}
}