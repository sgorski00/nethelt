package pl.sgorski.nethelt.webapi.features.ai_analysis.domain;

/** How much history the model had for the device. */
public enum BaselineStatus {
  NO_BASELINE, // under 15 minutes, only the rules
  LEARNING, // under the 24h, learning settings
  READY
}
