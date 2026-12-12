package pl.sgorski.nethelt.webapi.exception.domain.ai_analysis;

import pl.sgorski.nethelt.webapi.exception.application.NotAllowedException;

public final class AiAnalysisNotAllowedException extends NotAllowedException {
  public AiAnalysisNotAllowedException(String message) {
    super(message);
  }
}
