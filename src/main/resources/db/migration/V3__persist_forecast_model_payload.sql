-- Legacy forecast versions remain readable. Retraining saves a versioned fitted model.
ALTER TABLE forecast_models ADD COLUMN model_payload TEXT NULL AFTER artifact_path;
