package ma.uir.awd.metier.service;

import java.time.Instant;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

import ma.uir.awd.metier.service.IForecastMetier.RetrainingState;
import ma.uir.awd.metier.service.IForecastMetier.RetrainingStatus;
import ma.uir.awd.metier.service.impl.RealDemandForecastJob.Result;

public final class ForecastRetraining implements AutoCloseable {

    private final Callable<Result> train;
    private final Consumer<Exception> logFailure;
    private final ExecutorService worker = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "rentique-forecast-training");
        thread.setDaemon(true);
        return thread;
    });
    private volatile RetrainingStatus status = new RetrainingStatus(RetrainingState.IDLE, null, 0, 0);

    public ForecastRetraining(Callable<Result> train, Consumer<Exception> logFailure) {
        this.train = train;
        this.logFailure = logFailure;
    }

    public RetrainingStatus status() {
        return status;
    }

    public synchronized boolean request() {
        if (status.state() == RetrainingState.RUNNING || worker.isShutdown()) {
            return false;
        }
        status = new RetrainingStatus(RetrainingState.RUNNING, Instant.now(), 0, 0);
        worker.execute(this::run);
        return true;
    }

    private void run() {
        try {
            Result result = train.call();
            RetrainingState state = result.evaluated() == 0 ? RetrainingState.INSUFFICIENT_DATA : RetrainingState.READY;
            status = new RetrainingStatus(state, Instant.now(), result.evaluated(), result.published());
        } catch (Exception failure) {
            status = new RetrainingStatus(RetrainingState.FAILED, Instant.now(), 0, 0);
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
