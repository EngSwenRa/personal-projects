package com.sportsfacility;

import static com.sportsfacility.Fixture.tomorrow;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicBoolean;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.sportsfacility.domain.Customer;
import com.sportsfacility.domain.Reservation;
import com.sportsfacility.store.AtomicFileWriter;
import com.sportsfacility.store.DataStore;
import com.sportsfacility.store.StoreException;

class PersistenceTest {
    @TempDir
    Path directory;

    @Test
    void dataSurvivesARestartWithSnapshottedRates() throws IOException {
        Fixture f = new Fixture(directory);
        Customer c = f.customer("one@example.com");
        Reservation r = f.bookings.book(c.getId(), tomorrow(1, 10, 2));
        // A later price change does not alter an existing booking.
        Path catalog = directory.resolve("catalog.json");
        Files.writeString(catalog, Files.readString(catalog).replaceFirst("\"hourlyRate\" : 90", "\"hourlyRate\" : 500"));
        Fixture again = new Fixture(directory);
        Reservation loaded = again.bookings.all().get(0);
        assertThat(again.store.catalog().pitch(1).orElseThrow().getHourlyRate()).isEqualByComparingTo("500");
        assertThat(loaded.getReservationId()).isEqualTo(r.getReservationId());
        assertThat(loaded.calculateFee()).isEqualByComparingTo("180");
        assertThat(loaded.getReservationCustomer().getEmail()).isEqualTo("one@example.com");
    }

    @Test
    void failedWriteRollsBack() throws IOException {
        AtomicBoolean fail = new AtomicBoolean();
        Fixture f = new Fixture(directory, (target, content) -> {
            if (fail.get()) {
                throw new IOException("disk full");
            }
            new AtomicFileWriter().write(target, content);
        });
        Customer c = f.customer("one@example.com");
        Reservation first = f.bookings.book(c.getId(), tomorrow(1, 10, 1));
        String before = Files.readString(directory.resolve("reservations.json"));
        fail.set(true);
        assertThatThrownBy(() -> f.bookings.book(c.getId(), tomorrow(1, 12, 1))).isInstanceOf(StoreException.class);
        assertThatThrownBy(() -> f.bookings.cancel(first.getReservationId(), c.getId()))
                .isInstanceOf(StoreException.class);
        assertThatThrownBy(() -> f.customer("two@example.com")).isInstanceOf(StoreException.class);
        assertThat(f.bookings.all()).singleElement().satisfies(r -> assertThat(r.isConfirmed()).isTrue());
        assertThat(f.accounts.all()).hasSize(1);
        assertThat(Files.readString(directory.resolve("reservations.json"))).isEqualTo(before);
        fail.set(false);
        f.bookings.book(c.getId(), tomorrow(1, 12, 1));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "{", "null", "{\"version\":1}", "{\"version\":9,\"reservations\":[]}",
            "{\"version\":1,\"reservations\":[]} extra",
            "{\"version\":1,\"reservations\":[{\"id\":1,\"customerId\":77,\"pitchId\":1,\"pitchRate\":90,"
                    + "\"date\":\"2026-12-05\",\"startHour\":10,\"hours\":1,\"equipment\":[],"
                    + "\"status\":\"CONFIRMED\",\"createdAt\":\"2026-12-04T09:00:00Z\",\"cancelledAt\":null}]}"})
    void corruptFileStopsStartUpAndIsLeftAlone(String content) throws IOException {
        Path file = directory.resolve("reservations.json");
        Files.writeString(file, content);
        assertThatThrownBy(() -> new DataStore(directory)).isInstanceOf(StoreException.class)
                .hasMessageContaining("reservations.json");
        assertThat(Files.readString(file)).isEqualTo(content);
    }

    @ParameterizedTest
    @ValueSource(strings = {"catalog.json", "customers.json"})
    void otherCorruptFilesAlsoStopStartUp(String name) throws IOException {
        Files.writeString(directory.resolve(name), "garbage");
        assertThatThrownBy(() -> new DataStore(directory)).isInstanceOf(StoreException.class);
    }

    @Test
    void noTemporaryFilesRemain() throws IOException {
        Fixture f = new Fixture(directory);
        f.bookings.book(f.customer("one@example.com").getId(), tomorrow(1, 10, 1));
        try (var files = Files.list(directory)) {
            assertThat(files.map(p -> p.getFileName().toString()))
                    .containsExactlyInAnyOrder("catalog.json", "customers.json", "reservations.json");
        }
    }
}
