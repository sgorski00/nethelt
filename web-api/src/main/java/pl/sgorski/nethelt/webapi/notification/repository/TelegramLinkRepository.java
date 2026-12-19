package pl.sgorski.nethelt.webapi.notification.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import pl.sgorski.nethelt.webapi.notification.domain.TelegramLink;

public interface TelegramLinkRepository extends JpaRepository<TelegramLink, Long> {

  Optional<TelegramLink> findByUserId(Long userId);

  Optional<TelegramLink> findByLinkTokenHash(String linkTokenHash);

  Optional<TelegramLink> findByChatId(Long chatId);
}
