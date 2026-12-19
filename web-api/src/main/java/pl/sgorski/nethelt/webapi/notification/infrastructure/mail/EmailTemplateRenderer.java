package pl.sgorski.nethelt.webapi.notification.infrastructure.mail;

import java.util.HashMap;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;
import pl.sgorski.nethelt.webapi.notification.config.NotificationEmailProperties;
import pl.sgorski.nethelt.webapi.notification.domain.Notification;

@Component
@RequiredArgsConstructor
public class EmailTemplateRenderer {

  public static final String LOGO_CONTENT_ID = "logo";
  public static final String LOGO_PATH = "templates/email/logo.png";

  private static final String NETWORKS_PATH = "/networks/";
  private static final String PREFERENCES_PATH = "/notifications/preferences";

  private final TemplateEngine emailTemplateEngine;
  private final NotificationEmailProperties properties;

  public EmailMessage render(Notification notification) {
    var context = createContext(notification);
    var template = notification.getType().templateName();
    return new EmailMessage(
        notification.getUser().getEmail(),
        notification.getTitle(),
        emailTemplateEngine.process(template + ".txt", context).strip() + "\n",
        emailTemplateEngine.process(template + ".html", context));
  }

  private Context createContext(Notification notification) {
    var variables = new HashMap<String, Object>(notification.getVariables());
    var frontendUrl = properties.frontendUrl().replaceAll("/+$", "");
    var networkId = notification.getVariables().get("networkId");
    variables.put("subject", notification.getTitle());
    variables.put("content", notification.getContent());
    variables.put("homeUrl", frontendUrl);
    if (networkId != null) {
      variables.put("networkUrl", frontendUrl + NETWORKS_PATH + networkId);
    }
    variables.put("settingsUrl", frontendUrl + PREFERENCES_PATH);
    return new Context(Locale.ENGLISH, variables);
  }
}
