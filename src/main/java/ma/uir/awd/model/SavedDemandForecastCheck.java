package ma.uir.awd.model;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import ma.uir.awd.config.HibernateUtil;
import ma.uir.awd.dao.PublishedDemandForecastDao;
import ma.uir.awd.dao.IPublishedDemandForecastDao;
import ma.uir.awd.dao.IPublishedDemandForecastDao.StoredPrediction;
import ma.uir.awd.dao.WeeklyRentalDemandDao;
import ma.uir.awd.dao.IWeeklyRentalDemandDao;

public final class SavedDemandForecastCheck {
    private static final IPublishedDemandForecastDao publishedDemandForecastDao = new PublishedDemandForecastDao();
    private static final IWeeklyRentalDemandDao weeklyRentalDemandDao = new WeeklyRentalDemandDao();

    private SavedDemandForecastCheck() {}

    public static void main(String[] args) throws IOException, InterruptedException {
        if (args.length != 1) {
            throw new IllegalArgumentException("Usage: SavedDemandForecastCheck <python-executable>");
        }

        try {
            var source = weeklyRentalDemandDao.source();
            var byVersion = publishedDemandForecastDao.loadSavedPredictions(source).stream()
                    .collect(Collectors.groupingBy(StoredPrediction::modelVersion, LinkedHashMap::new,
                            Collectors.toList()));
            if (byVersion.isEmpty()) {
                throw new IllegalStateException("No saved READY model found. Run retraining first.");
            }

            for (var entry : byVersion.entrySet()) {
                verify(Path.of(args[0]), entry.getKey(), entry.getValue());
            }
            System.out.printf("%s: reloaded %d saved models and reproduced %d published forecasts%n",
                    source, byVersion.size(), byVersion.values().stream().mapToInt(List::size).sum());
        } finally {
            HibernateUtil.shutdown();
        }
    }

    private static void verify(Path python, String version, List<StoredPrediction> stored)
            throws IOException, InterruptedException {
        String payload = stored.get(0).payload();
        if (stored.size() != IPublishedDemandForecastDao.HORIZON || payload == null || payload.isBlank()) {
            throw new IOException("Incomplete persisted model or forecast horizon for " + version);
        }

        ProcessBuilder command = new ProcessBuilder(python.toAbsolutePath().toString(), "-B", "ml/forecast_artifact.py");
        command.redirectError(ProcessBuilder.Redirect.INHERIT);
        for (String key : List.of("DB_HOST", "DB_PORT", "DB_NAME", "DB_USER", "DB_PASSWORD")) {
            command.environment().remove(key);
        }
        Process process = command.start();
        try {
            try (var input = process.getOutputStream()) {
                input.write(payload.getBytes(StandardCharsets.UTF_8));
            }
            if (!process.waitFor(30, TimeUnit.SECONDS) || process.exitValue() != 0) {
                throw new IOException("Unable to reload forecast model " + version);
            }
            var lines = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8).lines().toList();
            if (lines.size() != stored.size()) {
                throw new IOException("Saved model returned an unexpected forecast count for " + version);
            }
            for (int index = 0; index < stored.size(); index++) {
                String[] fields = lines.get(index).split("\t", -1);
                StoredPrediction expected = stored.get(index);
                if (fields.length != 2 || !expected.weekStart().toString().equals(fields[0])
                        || expected.rentals().compareTo(new BigDecimal(fields[1]).setScale(2, RoundingMode.HALF_UP)) != 0) {
                    throw new IOException("Reloaded model forecast differs for " + version + " on " + expected.weekStart());
                }
            }
        } finally {
            if (process.isAlive()) {
                process.destroyForcibly();
                process.waitFor();
            }
        }
    }
}
