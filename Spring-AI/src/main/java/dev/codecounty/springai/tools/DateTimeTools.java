package dev.codecounty.springai.tools;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;

@Component
public class DateTimeTools {

    public record CurrentTimeResponse(
            String isoTimestamp,
            String formattedDate,
            String formattedTime,
            String timezone,
            String dayOfWeek
    ) {}

    @Tool(description = "Get the current real-world date, time, and day of week. Use this whenever computing flight delay timeframes, notice windows, or passenger compensation deadlines.")
    public CurrentTimeResponse getCurrentDateTime(
            @ToolParam(description = "Optional IANA Timezone ID, e.g. 'Asia/Kolkata', 'UTC', or 'America/New_York'. Defaults to system default if omitted.", required = false)
            String timezone
    ) {
        ZoneId zoneId;
        try {
            zoneId = (timezone != null && !timezone.isBlank())
                    ? ZoneId.of(timezone.trim())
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
    }
}