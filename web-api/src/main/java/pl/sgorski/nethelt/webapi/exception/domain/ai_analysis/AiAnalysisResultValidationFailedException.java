package pl.sgorski.nethelt.webapi.exception.domain.ai_analysis;

import pl.sgorski.nethelt.webapi.exception.application.ValidationFailedException;

public final class AiAnalysisResultValidationFailedException extends ValidationFailedException {
  public AiAnalysisResultValidationFailedException(String cause) {
    super("AI analysis result validation failed: " + cause);
  }
}
