package pl.sgorski.nethelt.webapi.notification.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import org.apache.commons.codec.digest.DigestUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pl.sgorski.nethelt.webapi.exception.notification.TelegramLinkInvalidException;
import pl.sgorski.nethelt.webapi.features.user.service.UserService;
import pl.sgorski.nethelt.webapi.notification.config.TelegramProperties;
import pl.sgorski.nethelt.webapi.notification.domain.TelegramLink;
import pl.sgorski.nethelt.webapi.notification.repository.TelegramLinkRepository;
import pl.sgorski.nethelt.webapi.utils.TestUserFactory;

@ExtendWith(MockitoExtension.class)
public class TelegramLinkServiceTests {

  @Mock private TelegramLinkRepository repository;
  @Mock private UserService userService;

  private TelegramLinkService createService() {
    return new TelegramLinkService(
        repository,
        userService,
        new TelegramProperties("nethelt_bot", "secret", Duration.ofMinutes(15)));
  }

  @Test
  void startLinking_shouldStoreOnlyTokenHash() {
    var user = TestUserFactory.createLocalUser();
    when(repository.findByUserId(1L)).thenReturn(Optional.empty());
    when(userService.getUser(1L)).thenReturn(user);

    var token = createService().startLinking(1L);

    var saved = org.mockito.ArgumentCaptor.forClass(TelegramLink.class);
    verify(repository).save(saved.capture());
    assertEquals(DigestUtils.sha256Hex(token), saved.getValue().getLinkTokenHash());
    assertNotEquals(token, saved.getValue().getLinkTokenHash());
    assertTrue(saved.getValue().isLinkTokenValid(Instant.now()));
  }

  @Test
  void completeLinking_shouldLinkChatAndClearToken() {
    var link = new TelegramLink(TestUserFactory.createLocalUser());
    link.startLinking(DigestUtils.sha256Hex("token"), Instant.now().plusSeconds(60));
    when(repository.findByLinkTokenHash(DigestUtils.sha256Hex("token")))
        .thenReturn(Optional.of(link));
    when(repository.findByChatId(555L)).thenReturn(Optional.empty());

    createService().completeLinking("token", 555L);

    assertTrue(link.isLinked());
    assertEquals(555L, link.getChatId());
    assertNull(link.getLinkTokenHash());
  }

  @Test
  void completeLinking_shouldThrow_whenTokenExpired() {
    var link = new TelegramLink(TestUserFactory.createLocalUser());
    link.startLinking(DigestUtils.sha256Hex("token"), Instant.now().minusSeconds(1));
    when(repository.findByLinkTokenHash(DigestUtils.sha256Hex("token")))
        .thenReturn(Optional.of(link));

    assertThrows(
        TelegramLinkInvalidException.class, () -> createService().completeLinking("token", 555L));
    assertFalse(link.isLinked());
  }

  @Test
  void completeLinking_shouldThrow_whenTokenUnknown() {
    when(repository.findByLinkTokenHash(any())).thenReturn(Optional.empty());

    assertThrows(
        TelegramLinkInvalidException.class, () -> createService().completeLinking("nope", 555L));
  }

  @Test
  void completeLinking_shouldUnlinkChatFromPreviousAccount() {
    var link = new TelegramLink(TestUserFactory.createLocalUser());
    link.startLinking(DigestUtils.sha256Hex("token"), Instant.now().plusSeconds(60));
    var previous = new TelegramLink(TestUserFactory.createLocalUser());
    previous.completeLinking(555L);
    when(repository.findByLinkTokenHash(DigestUtils.sha256Hex("token")))
        .thenReturn(Optional.of(link));
    when(repository.findByChatId(555L)).thenReturn(Optional.of(previous));

    createService().completeLinking("token", 555L);

    assertFalse(previous.isLinked());
    assertTrue(link.isLinked());
  }

  @Test
  void unlink_shouldClearChat() {
    var link = new TelegramLink(TestUserFactory.createLocalUser());
    link.completeLinking(555L);
    when(repository.findByUserId(1L)).thenReturn(Optional.of(link));

    createService().unlink(1L);

    assertFalse(link.isLinked());
  }

  @Test
  void buildDeepLink_shouldContainBotAndToken() {
    assertEquals("https://t.me/nethelt_bot?start=abc", createService().buildDeepLink("abc"));
  }
}
