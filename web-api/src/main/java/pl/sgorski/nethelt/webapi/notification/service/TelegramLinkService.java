package pl.sgorski.nethelt.webapi.notification.service;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.apache.commons.codec.digest.DigestUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.sgorski.nethelt.webapi.exception.notification.TelegramLinkInvalidException;
import pl.sgorski.nethelt.webapi.features.user.service.UserService;
import pl.sgorski.nethelt.webapi.notification.config.TelegramProperties;
import pl.sgorski.nethelt.webapi.notification.domain.TelegramLink;
import pl.sgorski.nethelt.webapi.notification.repository.TelegramLinkRepository;

@Service
@RequiredArgsConstructor
public class TelegramLinkService {

  private static final int TOKEN_BYTES = 32;

  private final SecureRandom secureRandom = new SecureRandom();
  private final TelegramLinkRepository telegramLinkRepository;
  private final UserService userService;
  private final TelegramProperties properties;

  public Optional<TelegramLink> find(Long userId) {
    return telegramLinkRepository.findByUserId(userId);
  }

  public boolean isLinked(Long userId) {
    return find(userId).map(TelegramLink::isLinked).orElse(false);
  }

  @Transactional
  public String startLinking(Long userId) {
    var link =
        telegramLinkRepository
            .findByUserId(userId)
            .orElseGet(() -> new TelegramLink(userService.getUser(userId)));
    var token = generateToken();
    link.startLinking(hash(token), Instant.now().plus(properties.linkTokenExpiration()));
    telegramLinkRepository.save(link);
    return token;
  }

  @Transactional
  public void completeLinking(String token, long chatId) {
    var link =
        telegramLinkRepository
            .findByLinkTokenHash(hash(token))
            .filter(found -> found.isLinkTokenValid(Instant.now()))
            .orElseThrow(TelegramLinkInvalidException::new);
    telegramLinkRepository
        .findByChatId(chatId)
        .filter(other -> other != link)
        .ifPresent(
            other -> {
              other.unlink();
              telegramLinkRepository.saveAndFlush(other);
            });
    link.completeLinking(chatId);
  }

  @Transactional
  public void unlink(Long userId) {
    telegramLinkRepository.findByUserId(userId).ifPresent(TelegramLink::unlink);
  }

  @Transactional
  public boolean unlinkByChatId(long chatId) {
    return telegramLinkRepository
        .findByChatId(chatId)
        .map(
            link -> {
              link.unlink();
              return true;
            })
        .orElse(false);
  }

  public String buildDeepLink(String token) {
    return "https://t.me/" + properties.botUsername() + "?start=" + token;
  }

  private String generateToken() {
    var bytes = new byte[TOKEN_BYTES];
    secureRandom.nextBytes(bytes);
    return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
  }

  private String hash(String token) {
    return DigestUtils.sha256Hex(token);
  }
}
