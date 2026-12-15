package ma.uir.awd.metier.service;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import ma.uir.awd.metier.service.IForecastMetier.RetrainingState;
import ma.uir.awd.metier.service.impl.RealDemandForecastJob.Result;

public final class ForecastRetrainingTest {

    private ForecastRetrainingTest() {}

    public static void main(String[] args) throws InterruptedException {
        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch finish = new CountDownLatch(1);
        AtomicInteger invocations = new AtomicInteger();
        try (var training = new ForecastRetraining(() -> {
            started.countDown();
            if (!finish.await(5, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Test did not release training");
            }
            return invocations.incrementAndGet() == 1 ? new Result(2, 1) : new Result(0, 0);
        }, exception -> {})) {
            require(training.request(), "First request starts");
            require(started.await(5, TimeUnit.SECONDS), "Background worker starts");
            require(training.status().state() == RetrainingState.RUNNING, "In-progress state visible");
            require(!training.request(), "Concurrent request is rejected");
            finish.countDown();
            await(training, RetrainingState.READY);
            require(training.status().evaluated() == 2 && training.status().published() == 1,
                    "Successful counts are visible");
            require(training.request(), "A fresh request starts after completion");
            await(training, RetrainingState.INSUFFICIENT_DATA);
        }

        CountDownLatch logged = new CountDownLatch(1);
        try (var training = new ForecastRetraining(() -> {
            throw new IllegalStateException("Fixture failure");
        }, failure -> logged.countDown())) {
            require(training.request(), "Failing task starts");
            await(training, RetrainingState.FAILED);
            require(logged.await(5, TimeUnit.SECONDS), "Error is reported to the deployment log");
        }
        System.out.println("Forecast retraining: background execution, duplicate guard and outcomes passed");
    }

    private static void await(ForecastRetraining training, RetrainingState expected) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (training.status().state() == RetrainingState.RUNNING && System.nanoTime() < deadline) {
            Thread.sleep(10);
        }
        require(training.status().state() == expected, "Expected " + expected + ", got " + training.status());
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
