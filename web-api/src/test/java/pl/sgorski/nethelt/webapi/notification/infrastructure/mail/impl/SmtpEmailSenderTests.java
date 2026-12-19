package pl.sgorski.nethelt.webapi.notification.infrastructure.mail.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.Multipart;
import jakarta.mail.Part;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;
import pl.sgorski.nethelt.webapi.exception.notification.EmailSendingException;
import pl.sgorski.nethelt.webapi.notification.infrastructure.mail.EmailMessage;

@ExtendWith(MockitoExtension.class)
public class SmtpEmailSenderTests {

  @Mock private JavaMailSender mailSender;
  @InjectMocks private SmtpEmailSender emailSender;

  private MimeMessage mimeMessage;

  @Test
  void send_shouldCreateAndSendMimeMessage() throws Exception {
    mimeMessage = new MimeMessage((Session) null);
    when(mailSender.createMimeMessage()).thenReturn(mimeMessage);

    emailSender.send(email("john@example.com"));

    verify(mailSender).createMimeMessage();
    verify(mailSender).send(mimeMessage);
    assertTrue(
        Arrays.stream(mimeMessage.getRecipients(Message.RecipientType.TO))
            .anyMatch(address -> address.toString().equals("john@example.com")));
    assertEquals("Subject", mimeMessage.getSubject());
    var parts = new ArrayList<String>();
    collectContent(mimeMessage, parts);
    assertTrue(parts.contains("Body"));
    assertTrue(parts.contains("<p>Body</p>"));
  }

  @Test
  void send_shouldSetConfiguredSenderAddress() throws Exception {
    mimeMessage = new MimeMessage((Session) null);
    when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
    ReflectionTestUtils.setField(emailSender, "senderAddress", "NetHelt <no-reply@example.com>");

    emailSender.send(email("john@example.com"));

    assertEquals("NetHelt <no-reply@example.com>", mimeMessage.getFrom()[0].toString());
  }

  private static EmailMessage email(String to) {
    return new EmailMessage(to, "Subject", "Body", "<p>Body</p>");
  }

  private static void collectContent(Part part, List<String> parts) throws Exception {
    var content = part.getContent();
    if (content instanceof Multipart multipart) {
      for (var i = 0; i < multipart.getCount(); i++) {
        collectContent(multipart.getBodyPart(i), parts);
      }
    } else if (content instanceof String text) {
      parts.add(text);
    }
  }

  @Test
  void send_shouldThrow_whenMessagingExceptionOccurs() throws Exception {
    mimeMessage = mock(MimeMessage.class);
    when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
    doThrow(MessagingException.class).when(mimeMessage).setContent(any(Multipart.class));

    assertThrows(EmailSendingException.class, () -> emailSender.send(email("not-valid-email")));
    verify(mailSender, never()).send(any(MimeMessage.class));
  }
}
