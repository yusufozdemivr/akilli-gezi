package com.akilligezi.bench;

import com.akilligezi.domain.TourSession;
import com.akilligezi.repo.TourSessionRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.PrintWriter;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/** Naif oku-sonra-yaz koltuk tutma ile sistemin koşullu atomik UPDATE yaklaşımının karşılaştırması. */
@SpringBootTest(properties = {"spring.datasource.url=${bench.db.url:jdbc:h2:mem:concbench;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=20000}",
        "app.booking.expire-check-ms=600000", "spring.datasource.hikari.maximum-pool-size=64"})
class ConcurrencyBenchmarkTest {
    @Autowired JdbcTemplate jdbc;
    @Autowired TourSessionRepository sessions;
    @Autowired PlatformTransactionManager tm;

    int naive(long id, int n) {
        return new TransactionTemplate(tm).execute(st -> {
            Integer[] row = jdbc.queryForObject("select seats_reserved, capacity from tour_sessions where id=?",
                    (rs, i) -> new Integer[]{rs.getInt(1), rs.getInt(2)}, id);
            if (row[0] + n > row[1]) return 0;
            jdbc.update("update tour_sessions set seats_reserved=? where id=?", row[0] + n, id);
            return 1;
        });
    }

    int atomic(long id, int n) {
        return new TransactionTemplate(tm).execute(st -> sessions.tryHoldSeats(id, n));
    }

    @Test
    void compare() throws Exception {
        TourSession target = sessions.findAll().stream().filter(s -> s.getCapacity() == 10
                && s.getStartAt().isAfter(LocalDateTime.now().plusDays(1))).findFirst().orElseThrow();
        long id = target.getId();
        Path out = Paths.get(benchDir(), "concurrency.csv");
        try (PrintWriter w = new PrintWriter(Files.newBufferedWriter(out))) {
            w.println("method,threads,rep,successes,final_counter,oversold,ms");
            for (String method : List.of("naive", "atomic")) for (int threads : new int[]{16, 50, 100}) for (int rep = 1; rep <= 20; rep++) {
                jdbc.update("update tour_sessions set seats_reserved=0 where id=?", id);
                ExecutorService pool = Executors.newFixedThreadPool(threads);
                CountDownLatch go = new CountDownLatch(1);
                AtomicInteger ok = new AtomicInteger();
                List<Future<?>> fs = new ArrayList<>();
                for (int i = 0; i < threads; i++) fs.add(pool.submit(() -> { go.await();
                    ok.addAndGet(method.equals("naive") ? naive(id, 1) : atomic(id, 1)); return null; }));
                long t0 = System.nanoTime();
                go.countDown();
                for (Future<?> f : fs) f.get(60, TimeUnit.SECONDS);
                long ms = (System.nanoTime() - t0) / 1_000_000;
                pool.shutdown();
                int counter = jdbc.queryForObject("select seats_reserved from tour_sessions where id=?", Integer.class, id);
                w.printf("%s,%d,%d,%d,%d,%d,%d%n", method, threads, rep, ok.get(), counter, Math.max(0, ok.get() - 10), ms);
            }
        }
    }

    static String benchDir() throws java.io.IOException {
        Path p = Paths.get(System.getProperty("bench.out", "target/bench-results"));
        Files.createDirectories(p);
        return p.toString();
    }
}
