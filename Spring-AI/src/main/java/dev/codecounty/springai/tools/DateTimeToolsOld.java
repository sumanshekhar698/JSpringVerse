package dev.codecounty.springai.tools;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Description;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.function.Function;

@Deprecated
@Configuration
public class DateTimeToolsOld {

    public record CurrentTimeRequest(
            @JsonPropertyDescription("Optional IANA Timezone ID, e.g. 'Asia/Kolkata', 'UTC', or 'America/New_York'. Defaults to system default if omitted.")
            String timezone
    ) {}

    public record CurrentTimeResponse(
            String isoTimestamp,
            String formattedDate,
            String formattedTime,
            String timezone,
            String dayOfWeek
    ) {}

    @Bean
    @Description("Get the current real-world date, time, and day of week. Use this whenever computing flight delay timeframes, notice windows, or compensation deadlines.")
    public Function<CurrentTimeRequest, CurrentTimeResponse> currentDateTimeTool() {
        return request -> {
            ZoneId zoneId;
            try {
                zoneId = (request != null && request.timezone() != null && !request.timezone().isBlank())
                        ? ZoneId.of(request.timezone().trim())
                        : ZoneId.systemDefault();
            } catch (Exception e) {
                zoneId = ZoneId.systemDefault();
            }

            ZonedDateTime now = ZonedDateTime.now(zoneId);

            return new CurrentTimeResponse(
                    now.toString(),
                    now.format(DateTimeFormatter.ofPattern("yyyy-MM-dd")),
                    now.format(DateTimeFormatter.ofPattern("HH:mm:ss")),
                    zoneId.getId(),
                    now.getDayOfWeek().name()
            );
        };
    }
}