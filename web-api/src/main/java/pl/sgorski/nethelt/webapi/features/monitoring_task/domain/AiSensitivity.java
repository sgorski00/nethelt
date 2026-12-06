package pl.sgorski.nethelt.webapi.features.monitoring_task.domain;

public enum AiSensitivity {
  LOW, // few, almost always real alerts
  MEDIUM,
  HIGH // many, bigger chance for fake alerts
}
