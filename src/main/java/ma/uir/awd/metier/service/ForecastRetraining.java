package ma.uir.awd.metier.service;

import java.time.Instant;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

import ma.uir.awd.model.RealDemandForecastJob.Result;

public final class ForecastRetraining implements AutoCloseable {

    public enum State { IDLE, RUNNING, READY, INSUFFICIENT_DATA, FAILED }

    public record Status(State state, Instant updatedAt, int evaluated, int published) {}

    private final Callable<Result> train;
    private final Consumer<Exception> logFailure;
    private final ExecutorService worker = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "rentique-forecast-training");
        thread.setDaemon(true);
        return thread;
    });
    private volatile Status status = new Status(State.IDLE, null, 0, 0);

    public ForecastRetraining(Callable<Result> train, Consumer<Exception> logFailure) {
        this.train = train;
        this.logFailure = logFailure;
    }

    public Status status() {
        return status;
    }

    public synchronized boolean request() {
        if (status.state() == State.RUNNING || worker.isShutdown()) {
            return false;
        }
        status = new Status(State.RUNNING, Instant.now(), 0, 0);
        worker.execute(this::run);
        return true;
    }

    private void run() {
        try {
            Result result = train.call();
            State state = result.evaluated() == 0 ? State.INSUFFICIENT_DATA : State.READY;
            status = new Status(state, Instant.now(), result.evaluated(), result.published());
        } catch (Exception failure) {
            status = new Status(State.FAILED, Instant.now(), 0, 0);
            if (failure instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            logFailure.accept(failure);
        }
    }

    @Override
    public synchronized void close() {
        worker.shutdownNow();
    }
}
