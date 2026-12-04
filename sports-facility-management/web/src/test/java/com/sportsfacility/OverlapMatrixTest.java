package com.sportsfacility;

import static com.sportsfacility.Fixture.TODAY;
import static com.sportsfacility.Fixture.request;
import static com.sportsfacility.Fixture.tomorrow;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Path;

import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.sportsfacility.service.BookingError;
import com.sportsfacility.service.BookingException;

class OverlapMatrixTest {
    @TempDir
    Path directory;

    /** An existing booking on pitch 1 covers [14, 17). */
    @ParameterizedTest(name = "[{0}, +{1}) overlaps: {2}")
    @CsvSource({"10,2,false", "12,2,false", "13,1,false", "13,2,true", "12,4,true", "14,1,true", "14,3,true",
            "14,4,true", "15,1,true", "16,1,true", "16,3,true", "13,4,true", "17,1,false", "18,2,false"})
    void samePitchSameDate(int start, int hours, boolean overlaps) {
        Fixture f = new Fixture(directory);
        int owner = f.customer("one@example.com").getId();
        int other = f.customer("two@example.com").getId();
        f.bookings.book(owner, tomorrow(1, 14, 3));
        if (overlaps) {
            assertThatThrownBy(() -> f.bookings.book(other, tomorrow(1, start, hours)))
                    .isInstanceOfSatisfying(BookingException.class, e -> {
                        assertThat(e.error()).isEqualTo(BookingError.SLOT_TAKEN);
                        assertThat(e.error().status()).isEqualTo(409);
                    });
        } else {
            f.bookings.book(other, tomorrow(1, start, hours));
        }
        // The same hours on another pitch or another day are always free.
        f.bookings.book(other, tomorrow(2, start, hours));
        f.bookings.book(other, request(1, TODAY.plusDays(2), start, hours));
    }
}
