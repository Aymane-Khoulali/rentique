package ma.uir.awd.metier.service.impl;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import ma.uir.awd.dao.IUnitOfWorkDao;
import ma.uir.awd.dao.HibernateUnitOfWorkDao;
import ma.uir.awd.dao.PublishedDemandForecastDao;
import ma.uir.awd.dao.IPublishedDemandForecastDao;
import ma.uir.awd.dao.IPublishedDemandForecastDao.Candidate;
import ma.uir.awd.dao.WeeklyRentalDemandDao;
import ma.uir.awd.dao.IWeeklyRentalDemandDao;
import ma.uir.awd.dao.IWeeklyRentalDemandDao.DemandHistory;
import ma.uir.awd.dao.IWeeklyRentalDemandDao.WeeklyDemand;
import ma.uir.awd.dao.IWeeklyRentalDemandDao.Source;

public final class RealDemandForecastJob {
    private static final IPublishedDemandForecastDao publishedDemandForecastDao = new PublishedDemandForecastDao();
    private static final IWeeklyRentalDemandDao weeklyRentalDemandDao = new WeeklyRentalDemandDao();

    private static final int TEST_WEEKS = 16;
    private static final Set<String> ALGORITHMS = Set.of("RIDGE", "SEASONAL_NAIVE", "MOVING_AVERAGE");

    private RealDemandForecastJob() {}

    public record Result(int evaluated, int published) {}

    public static void main(String[] args) throws IOException, InterruptedException {
        if (args.length != 1) {
            throw new IllegalArgumentException("Usage: RealDemandForecastJob <python-executable>");
        }
        try {
            System.out.println("Training source: " + weeklyRentalDemandDao.source());
            Result result = run(Path.of(args[0]), Path.of("ml/evaluate_real_demand.py"));
            if (result.evaluated() == 0) {
                System.out.println("STATUS: INSUFFICIENT_DATA");
            } else {
                System.out.printf("STATUS: READY (%d evaluated, %d newly published)%n",
                        result.evaluated(), result.published());
            }
        } finally {
            new HibernateUnitOfWorkDao().shutdown();
        }
    }

    public static Result run(Path python, Path evaluator) throws IOException, InterruptedException {
        Source source = weeklyRentalDemandDao.source();
        DemandHistory history = weeklyRentalDemandDao.extract(LocalDate.now());
        var eligible = WeeklyDemandExport.eligibleSeries(history);
        if (eligible.isEmpty()) {
            return new Result(0, 0);
        }

        var candidates = evaluate(python, evaluator, eligible, history.lastCompleteWeekStart(), source);
        if (Thread.currentThread().isInterrupted()) {
            throw new InterruptedException("Forecast training was interrupted before publication");
        }
        int published = publishedDemandForecastDao.publish(candidates, LocalDateTime.now(Clock.systemUTC()), source,
                () -> !Thread.currentThread().isInterrupted() && source == weeklyRentalDemandDao.source() && eligible.equals(
                        WeeklyDemandExport.eligibleSeries(weeklyRentalDemandDao.extract(LocalDate.now()))));
        return new Result(candidates.size(), published);
    }

    private static List<Candidate> evaluate(Path python, Path evaluator, Map<Long, List<WeeklyDemand>> series,
                                            LocalDate lastWeek, Source trainingSource) throws IOException, InterruptedException {
        Path work = Files.createTempDirectory("rentique-real-evaluation-");
        Path source = work.resolve("history.csv");
        Path output = work.resolve("report.tsv");
        try {
            WeeklyDemandExport.write(source, series, trainingSource);
            ProcessBuilder command = new ProcessBuilder(python.toAbsolutePath().toString(), "-B",
                    evaluator.toAbsolutePath().toString(), "--publication-tsv",
                    "--training-source", trainingSource.name(), source.toString());
            command.redirectOutput(output.toFile());
            command.redirectError(ProcessBuilder.Redirect.INHERIT);
            for (String key : List.of("DB_HOST", "DB_PORT", "DB_NAME", "DB_USER", "DB_PASSWORD")) {
                command.environment().remove(key);
            }
            Process process = command.start();
            try {
                if (!process.waitFor(120, TimeUnit.SECONDS)) {
                    throw new IOException("Forecast evaluation timed out");
                }
                if (process.exitValue() != 0) {
                    throw new IOException("Forecast evaluator exited with code " + process.exitValue());
                }
            } finally {
                if (process.isAlive()) {
                    process.destroyForcibly();
                    process.waitFor();
                }
            }

            Map<Long, List<WeeklyDemand>> expected = new LinkedHashMap<>(series);
            List<Candidate> candidates = new ArrayList<>();
            for (String line : Files.readAllLines(output, StandardCharsets.UTF_8)) {
                String[] fields = line.split("\t", -1);
                if (fields.length != 11 + IPublishedDemandForecastDao.HORIZON) {
                    throw new IOException("Unexpected forecast evaluator output");
                }
                long category = Long.parseLong(fields[0]);
                List<WeeklyDemand> rows = expected.remove(category);
                if (rows == null || !ALGORITHMS.contains(fields[1])) {
                    throw new IOException("Unexpected category or algorithm in forecast evaluator output");
                }
                LocalDate first = rows.get(0).weekStart();
                LocalDate trainEnd = lastWeek.minusWeeks(TEST_WEEKS);
                LocalDate testStart = trainEnd.plusWeeks(1);
                if (!first.toString().equals(fields[2]) || !trainEnd.toString().equals(fields[3])
                        || !testStart.toString().equals(fields[4]) || !lastWeek.toString().equals(fields[5])) {
                    throw new IOException("Forecast evaluator returned an unexpected date range");
                }

                List<BigDecimal> predictions = new ArrayList<>();
                for (int i = 10; i < fields.length - 1; i++) {
                    predictions.add(decimal(fields[i], 2));
                }
                String payload = fields[fields.length - 1];
                if (payload.isBlank() || payload.length() > 4096) {
                    throw new IOException("Missing or oversized fitted forecast model");
                }
                candidates.add(new Candidate(category, digest(rows), fields[1], first, trainEnd, testStart,
                        lastWeek, decimal(fields[6], 4), decimal(fields[7], 4), decimal(fields[8], 4),
                        decimal(fields[9], 4), List.copyOf(predictions), payload));
            }
            if (!expected.isEmpty()) {
                throw new IOException("Forecast evaluation omitted eligible categories");
            }
            return List.copyOf(candidates);
        } finally {
            Files.deleteIfExists(output);
            Files.deleteIfExists(source);
            Files.deleteIfExists(work);
        }
    }

    private static BigDecimal decimal(String raw, int scale) throws IOException {
        BigDecimal parsed = new BigDecimal(raw);
        BigDecimal value = parsed.setScale(scale, RoundingMode.HALF_UP);
        if (parsed.signum() < 0 || value.precision() > 12) {
            throw new IOException("Forecast metric or prediction is outside the database range");
        }
        return value;
    }

    private static String digest(List<WeeklyDemand> rows) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            for (WeeklyDemand row : rows) {
                String observation = row.weekStart() + ":" + row.rentalStarts() + "\n";
                digest.update(observation.getBytes(StandardCharsets.UTF_8));
            }
            return HexFormat.of().formatHex(digest.digest(), 0, 24);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is required", exception);
        }
    }
}
