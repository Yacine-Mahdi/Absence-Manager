package tn.school.absence.support;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.springframework.test.context.junit.jupiter.SpringExtension;

public class TestClock extends Clock {

    public static final Instant DEFAULT_INSTANT = Instant.parse("2027-06-01T09:00:00Z");
    private static final ZoneId ZONE = ZoneId.of("Africa/Tunis");

    // volatile: the clock bean is shared by the whole cached Spring context
    private volatile Instant now = DEFAULT_INSTANT;

    public void setTo(LocalDate date) {
        now = date.atTime(LocalTime.of(9, 0)).atZone(ZONE).toInstant();
    }

    public void reset() {
        now = DEFAULT_INSTANT;
    }

    @Override
    public ZoneId getZone() {
        return ZONE;
    }

    @Override
    public Clock withZone(ZoneId zone) {
        return Clock.fixed(now, zone);
    }

    @Override
    public Instant instant() {
        return now;
    }

    // Without this, a test that moved the date would leak it into the next test class.
    public static class ResetBeforeEach implements BeforeEachCallback {
        @Override
        public void beforeEach(ExtensionContext context) {
            SpringExtension.getApplicationContext(context).getBean(TestClock.class).reset();
        }
    }
}
