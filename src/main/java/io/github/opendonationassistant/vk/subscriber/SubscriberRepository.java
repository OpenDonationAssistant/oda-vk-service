package io.github.opendonationassistant.vk.subscriber;

import io.github.opendonationassistant.commons.logging.ODALogger;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import org.jspecify.annotations.Nullable;

@Singleton
public class SubscriberRepository {

  private static final long DEFAULT_SUBSCRIPTION_DAYS = 30;

  private final ODALogger log = new ODALogger(this);
  private final SubscriberDataRepository repository;

  @Inject
  public SubscriberRepository(SubscriberDataRepository repository) {
    this.repository = repository;
  }

  public CompletableFuture<Void> renew(
    String recipientId,
    @Nullable Long vkUserId,
    @Nullable String nick,
    @Nullable Instant renewedAt,
    @Nullable Long daysDuration
  ) {
    if (
      vkUserId == null || nick == null || nick.isBlank() || renewedAt == null
    ) {
      log.debug(
        "Skipping subscriber renewal without vk user id or nick",
        Map.of("recipientId", recipientId)
      );
      return CompletableFuture.completedFuture(null);
    }
    var data = new SubscriberData(
      recipientId + ":" + vkUserId,
      recipientId,
      String.valueOf(vkUserId),
      nick,
      expiresAt(renewedAt, daysDuration),
      Instant.now()
    );
    return repository
      .upsert(
        data.id(),
        data.recipientId(),
        data.vkUserId(),
        data.nick(),
        data.expiresAt(),
        data.updatedAt()
      )
      .exceptionally(error -> {
        log.error(
          "Failed to store subscriber",
          Map.of(
            "id",
            data.id(),
            "recipientId",
            recipientId,
            "vkUserId",
            data.vkUserId(),
            "error",
            Objects.toString(error.getMessage(), "")
          )
        );
        return null;
      });
  }

  public CompletableFuture<Boolean> isActive(
    String recipientId,
    String vkUserId
  ) {
    return repository
      .findByRecipientIdAndVkUserIdAndExpiresAtAfter(
        recipientId,
        vkUserId,
        Instant.now()
      )
      .thenApply(Optional::isPresent)
      .exceptionally(error -> {
        log.error(
          "Failed to read subscriber",
          Map.of(
            "recipientId",
            recipientId,
            "vkUserId",
            vkUserId,
            "error",
            Objects.toString(error.getMessage(), "")
          )
        );
        return false;
      });
  }

  private static Instant expiresAt(
    Instant renewedAt,
    @Nullable Long daysDuration
  ) {
    var days = daysDuration == null || daysDuration <= 0
      ? DEFAULT_SUBSCRIPTION_DAYS
      : daysDuration;
    return renewedAt.plus(days, ChronoUnit.DAYS);
  }
}
