package com.rbdip.bookstore.migration;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.sql.Statement;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.postgresql.ds.PGSimpleDataSource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.containers.PostgreSQLContainer;

class CustomerNameMigrationLoadTest {

    private static final int READER_COUNT = 2;

    @Test
    void oldCustomerNameReadsRemainAvailableDuringExpandMigrations() throws Exception {
        try (PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
                .withDatabaseName("bookstore_load")
                .withUsername("bookstore")
                .withPassword("bookstore")) {
            postgres.start();
            PGSimpleDataSource dataSource = new PGSimpleDataSource();
            dataSource.setUrl(postgres.getJdbcUrl());
            dataSource.setUser(postgres.getUsername());
            dataSource.setPassword(postgres.getPassword());
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);

            migrate(dataSource, "2");
            jdbc.update("INSERT INTO customers (full_name) VALUES ('Ada Lovelace')");

            AtomicBoolean reading = new AtomicBoolean(true);
            AtomicInteger successfulReads = new AtomicInteger();
            List<Exception> failures = new CopyOnWriteArrayList<>();
            CountDownLatch readersStarted = new CountDownLatch(READER_COUNT);
            ExecutorService readers = Executors.newFixedThreadPool(READER_COUNT);
            for (int i = 0; i < READER_COUNT; i++) {
                readers.submit(() -> {
                    readersStarted.countDown();
                    while (reading.get()) {
                        try (Connection connection = dataSource.getConnection();
                                Statement statement = connection.createStatement()) {
                            statement.executeQuery("SELECT full_name FROM customers LIMIT 1");
                            successfulReads.incrementAndGet();
                        } catch (Exception exception) {
                            failures.add(exception);
                        }
                    }
                });
            }
            assertThat(readersStarted.await(5, TimeUnit.SECONDS)).isTrue();
            waitForInitialRead(successfulReads);

            migrate(dataSource, "4");
            reading.set(false);
            readers.shutdown();
            assertThat(readers.awaitTermination(5, TimeUnit.SECONDS)).isTrue();

            assertThat(failures).isEmpty();
            assertThat(successfulReads).hasValueGreaterThan(0);
            List<String> columns = jdbc.queryForList(
                    "SELECT column_name FROM information_schema.columns"
                            + " WHERE table_schema = 'public' AND table_name = 'customers'",
                    String.class);
            assertThat(columns).contains("full_name", "first_name", "last_name");
            assertThat(jdbc.queryForObject(
                            "SELECT first_name || ' ' || last_name FROM customers WHERE full_name = 'Ada Lovelace'",
                            String.class))
                    .isEqualTo("Ada Lovelace");

            migrate(dataSource, null);
            columns = jdbc.queryForList(
                    "SELECT column_name FROM information_schema.columns"
                            + " WHERE table_schema = 'public' AND table_name = 'customers'",
                    String.class);
            assertThat(columns).doesNotContain("full_name").contains("first_name", "last_name");
        }
    }

    private static void migrate(PGSimpleDataSource dataSource, String target) {
        var configuration = Flyway.configure().dataSource(dataSource).locations("classpath:db/migration");
        if (target != null) {
            configuration.target(target);
        }
        configuration.load().migrate();
    }

    private static void waitForInitialRead(AtomicInteger successfulReads) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (successfulReads.get() == 0 && System.nanoTime() < deadline) {
            Thread.sleep(10);
        }
        assertThat(successfulReads).hasValueGreaterThan(0);
    }
}
