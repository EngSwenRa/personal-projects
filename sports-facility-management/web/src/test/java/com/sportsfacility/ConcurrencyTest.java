package com.sportsfacility;

import static com.sportsfacility.Fixture.tomorrow;
import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.sportsfacility.domain.Reservation;
import com.sportsfacility.service.BookingException;
import com.sportsfacility.store.DataStore;

class ConcurrencyTest {
    @TempDir
    Path directory;

    private static <T> List<T> together(List<Callable<T>> tasks) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(32);
        try {
            CountDownLatch go = new CountDownLatch(1);
            List<Future<T>> futures = new ArrayList<>();
            for (Callable<T> task : tasks) {
                futures.add(pool.submit(() -> {
                    go.await();
                    return task.call();
                }));
            }
            go.countDown();
            List<T> results = new ArrayList<>();
            for (Future<T> future : futures) {
                results.add(future.get());
            }
            return results;
        } finally {
            pool.shutdownNow();
        }
    }

    private static boolean attempt(Runnable booking) {
        try {
            booking.run();
            return true;
        } catch (BookingException e) {
            return false;
        }
    }

    @Test
    void oneWinnerForTheSameSlot() throws Exception {
        Fixture f = new Fixture(directory);
        List<Callable<Boolean>> tasks = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            int id = f.customer("c" + i + "@example.com").getId();
            tasks.add(() -> attempt(() -> f.bookings.book(id, tomorrow(1, 18, 2))));
        }
        assertThat(together(tasks)).filteredOn(ok -> ok).hasSize(1);
    }

    @Test
    void randomBookingsNeverOverlapAndSurviveReload() throws Exception {
        Fixture f = new Fixture(directory);
        List<Callable<Boolean>> tasks = new ArrayList<>();
        Random random = new Random(1);
        for (int i = 0; i < 150; i++) {
            int id = f.customer("c" + i + "@example.com").getId();
            for (int n = 0; n < 2; n++) {
                int hours = 1 + random.nextInt(4);
                var request = tomorrow(1 + random.nextInt(3), 8 + random.nextInt(17 - hours), hours);
                tasks.add(() -> attempt(() -> f.bookings.book(id, request)));
                tasks.add(() -> {
                    f.bookings.slots(request.pitchId(), request.date());
                    return false;
                });
            }
        }
        together(tasks);
        List<Reservation> all = f.bookings.all();
        assertThat(all).isNotEmpty();
        for (Reservation a : all) {
            assertThat(all).noneMatch(b -> a.getReservationId() != b.getReservationId() && a.overlaps(
                    b.getReservedPitch().getFacilityID(), b.getDate(), b.getStartHour(), b.getTime()));
        }
        assertThat(all).extracting(Reservation::getReservationId).doesNotHaveDuplicates();
        List<Reservation> reloaded = new DataStore(directory).read(v -> v.reservations());
        assertThat(reloaded).hasSize(all.size());
    }

    @Test
    void limitHoldsUnderParallelRequests() throws Exception {
        Fixture f = new Fixture(directory);
        int id = f.customer("one@example.com").getId();
        List<Callable<Boolean>> tasks = new ArrayList<>();
        for (int hour = 8; hour < 24; hour++) {
            int start = hour;
            tasks.add(() -> attempt(() -> f.bookings.book(id, tomorrow(1, start, 1))));
        }
        assertThat(together(tasks)).filteredOn(ok -> ok).hasSize(3);
    }
}
