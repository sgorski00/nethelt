package pl.sgorski.nethelt.webapi.notification.infrastructure.mail.impl;

import jakarta.mail.MessagingException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import pl.sgorski.nethelt.webapi.exception.notification.EmailSendingException;
import pl.sgorski.nethelt.webapi.notification.infrastructure.mail.EmailMessage;
import pl.sgorski.nethelt.webapi.notification.infrastructure.mail.EmailSender;
import pl.sgorski.nethelt.webapi.notification.infrastructure.mail.EmailTemplateRenderer;

@Slf4j
@Profile("!test")
@Component
@RequiredArgsConstructor
public class SmtpEmailSender implements EmailSender {

  private final JavaMailSender sender;

  @Value("${notification.email.from:}")
  private String senderAddress;

  @Override
  public void send(EmailMessage email) throws EmailSendingException {
    try {
      var message = sender.createMimeMessage();
      var helper =
          new MimeMessageHelper(message, MimeMessageHelper.MULTIPART_MODE_MIXED_RELATED, "UTF-8");
      if (StringUtils.hasText(senderAddress)) {
        helper.setFrom(senderAddress);
      }
      helper.setTo(email.to());
      helper.setSubject(email.subject());
      helper.setText(email.textBody(), email.htmlBody());
      helper.addInline(
          EmailTemplateRenderer.LOGO_CONTENT_ID,
          new ClassPathResource(EmailTemplateRenderer.LOGO_PATH));
      sender.send(message);
    } catch (MessagingException e) {
      log.error(
          "Failed to send email to {} with subject {}: {}",
          email.to(),
          email.subject(),
          e.getMessage(),
          e);
      throw new EmailSendingException(e);
    }
  }
}
