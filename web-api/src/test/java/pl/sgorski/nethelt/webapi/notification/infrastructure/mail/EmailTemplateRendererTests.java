package pl.sgorski.nethelt.webapi.notification.infrastructure.mail;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import pl.sgorski.nethelt.webapi.notification.config.NotificationEmailProperties;
import pl.sgorski.nethelt.webapi.notification.domain.Notification;
import pl.sgorski.nethelt.webapi.notification.domain.NotificationType;
import pl.sgorski.nethelt.webapi.utils.TestUserFactory;

class EmailTemplateRendererTests {

  private static final String FRONTEND_URL = "https://nethelt.example.com";

  private final EmailTemplateRenderer renderer =
      new EmailTemplateRenderer(
          new EmailTemplateConfig().emailTemplateEngine(),
          new NotificationEmailProperties(FRONTEND_URL + "/"));

  private static final Map<String, String> VARIABLES =
      Map.ofEntries(
          Map.entry("networkId", "7"),
          Map.entry("networkName", "Home <lab>"),
          Map.entry("agentName", "Edge"),
          Map.entry("deviceName", "Router"),
          Map.entry("taskId", "12"),
          Map.entry("condition", "ping > 100 ms"),
          Map.entry("value", "250"),
          Map.entry("maxUnavailability", "5 min"),
          Map.entry("lastHeartbeatAt", "2026-01-01 12:00 UTC"),
          Map.entry("resultCount", "4"),
          Map.entry("failureReason", "Agent is offline"),
          Map.entry("resetLink", "https://nethelt.example.com/password-reset/confirm?token=abc"));

  @ParameterizedTest
  @EnumSource(NotificationType.class)
  void render_shouldRenderHtmlAndTextForEveryType(NotificationType type) {
    var email = renderer.render(notification(type, VARIABLES));

    assertEquals("Test subject", email.subject());
    assertEquals(TestUserFactory.createLocalUser().getEmail(), email.to());
    assertTrue(email.htmlBody().contains("<html"));
    assertTrue(email.htmlBody().contains("cid:logo"));
    assertTrue(email.htmlBody().contains("Test subject"));
    assertTrue(email.htmlBody().contains(FRONTEND_URL + "/notifications/preferences"));
    assertFalse(email.textBody().isBlank());
    assertTrue(email.textBody().contains("Test subject"));
    assertFalse(email.htmlBody().contains(" th:"));
    assertFalse(email.htmlBody().contains("[["));
    assertFalse(email.textBody().contains("[["));
  }

  @ParameterizedTest
  @EnumSource(
      value = NotificationType.class,
      names = {
        "AGENT_OFFLINE",
        "AGENT_ONLINE",
        "AGENT_DISABLED",
        "AGENT_ACTIVATED",
        "AGENT_TOKEN_RENEWED",
        "ALERT_FIRED",
        "ALERT_RESOLVED",
        "SCAN_FINISHED",
        "SCAN_FAILED",
        "SCAN_TIMED_OUT"
      })
  void render_shouldLinkToNetwork(NotificationType type) {
    var email = renderer.render(notification(type, VARIABLES));

    assertTrue(email.htmlBody().contains("href=\"" + FRONTEND_URL + "/networks/7\""));
    assertTrue(email.textBody().contains(FRONTEND_URL + "/networks/7"));
  }

  @Test
  void render_shouldIncludeDetailsOfAgentOffline() {
    var email = renderer.render(notification(NotificationType.AGENT_OFFLINE, VARIABLES));

    assertTrue(email.htmlBody().contains("Edge"));
    assertTrue(email.htmlBody().contains("5 min"));
    assertTrue(email.htmlBody().contains("2026-01-01 12:00 UTC"));
    assertTrue(email.textBody().contains("Last heartbeat: 2026-01-01 12:00 UTC."));
  }

  @Test
  void render_shouldEscapeVariablesInHtmlOnly() {
    var email = renderer.render(notification(NotificationType.AGENT_ONLINE, VARIABLES));

    assertTrue(email.htmlBody().contains("Home &lt;lab&gt;"));
    assertFalse(email.htmlBody().contains("Home <lab>"));
    assertTrue(email.textBody().contains("Home <lab>"));
  }

  @ParameterizedTest
  @EnumSource(
      value = NotificationType.class,
      names = {"PASSWORD_RESET", "ADMIN_PASSWORD_RESET"})
  void render_shouldUseResetLinkAsAction(NotificationType type) {
    var email = renderer.render(notification(type, VARIABLES));

    var link = VARIABLES.get("resetLink");
    assertTrue(email.htmlBody().contains("href=\"" + link + "\""));
    assertTrue(email.textBody().contains(link));
  }

  @Test
  void render_shouldSayAdministratorResetPassword_forAdminPasswordReset() {
    var email = renderer.render(notification(NotificationType.ADMIN_PASSWORD_RESET, VARIABLES));

    assertTrue(email.htmlBody().contains("administrator reset the password"));
    assertTrue(email.textBody().contains("administrator reset the password"));
    assertFalse(email.htmlBody().contains("did not make this request"));
  }

  @Test
  void render_shouldLinkToApplication_forWelcome() {
    var email = renderer.render(notification(NotificationType.WELCOME, Map.of()));

    assertTrue(email.htmlBody().contains("href=\"" + FRONTEND_URL + "\""));
    assertTrue(email.textBody().contains(FRONTEND_URL));
  }

  @Test
  void render_shouldSkipOptionalValueOfAlert() {
    var variables = new java.util.HashMap<>(VARIABLES);
    variables.remove("value");

    var email = renderer.render(notification(NotificationType.ALERT_FIRED, variables));

    assertFalse(email.htmlBody().contains("Current value"));
    assertFalse(email.textBody().contains("Current value"));
  }

  @Test
  void render_shouldRenderStoredNotificationWithoutVariables_asGeneric() {
    var email = renderer.render(notification(NotificationType.GENERIC, Map.of()));

    assertTrue(email.htmlBody().contains("Test content"));
    assertTrue(email.textBody().contains("Test content"));
  }

  private static Notification notification(NotificationType type, Map<String, String> variables) {
    return new Notification(
        TestUserFactory.createLocalUser(), type, "Test subject", "Test content", variables);
  }
}
