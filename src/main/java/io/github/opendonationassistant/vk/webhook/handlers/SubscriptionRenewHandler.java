package io.github.opendonationassistant.vk.webhook.handlers;

import io.github.opendonationassistant.commons.logging.ODALogger;
import io.github.opendonationassistant.vk.account.VkAccountRepository;
import io.github.opendonationassistant.events.vk.events.VKLiveChannelSubscriptionEvent;
import io.github.opendonationassistant.vk.subscriber.SubscriberRepository;
import io.github.opendonationassistant.vk.webhook.VkEventHandler;
import io.github.opendonationassistant.vk.webhook.VkEventType;
import io.github.opendonationassistant.vk.webhook.VkWebhook.Event;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import org.jspecify.annotations.Nullable;

@Singleton
public class SubscriptionRenewHandler implements VkEventHandler {

  private final ODALogger log = new ODALogger(this);
  private final AccountEventForwarder forwarder;
  private final VkAccountRepository accountRepository;
  private final SubscriberRepository subscribers;

  @Inject
  public SubscriptionRenewHandler(
    AccountEventForwarder forwarder,
    VkAccountRepository accountRepository,
    SubscriberRepository subscribers
  ) {
    this.forwarder = forwarder;
    this.accountRepository = accountRepository;
    this.subscribers = subscribers;
  }

  @Override
  public VkEventType type() {
    return VkEventType.CHANNEL_SUBSCRIPTION_RENEW;
  }

  @Override
  public CompletableFuture<?> handle(Event event) {
    return CompletableFuture.allOf(
      forwarder.forward(event, eventFactory(event)),
      recordSubscriber(event)
    );
  }

  private CompletableFuture<Void> recordSubscriber(Event event) {
    var subscription = event.data().subscription();
    if (subscription == null) {
      return CompletableFuture.completedFuture(null);
    }
    var subscriber = subscription.subscriber();
    var renewedAt = subscription.renewedAt();
    if (subscriber == null || renewedAt == null) {
      return CompletableFuture.completedFuture(null);
    }
    return accountRepository
      .findByVKId(event.userId())
      .thenCompose(accounts ->
        accounts
          .stream()
          .findFirst()
          .map(account ->
            subscribers.renew(
              account.data().recipientId(),
              subscriber.id(),
              subscriber.nick(),
              Instant.ofEpochSecond(renewedAt),
              subscription.daysDuration()
            )
          )
          .orElseGet(() -> CompletableFuture.<Void>completedFuture(null))
      )
      .exceptionally(error -> {
        log.error(
          "Failed to store subscriber of subscription renewal",
          Map.of("type", event.type()),
          error instanceof Exception exception
            ? exception
            : new RuntimeException(error)
        );
        return null;
      });
  }

  private static @Nullable AccountEventFactory eventFactory(Event event) {
    var subscription = event.data().subscription();
    if (subscription == null) {
      return null;
    }
    var subscriber = subscription.subscriber();
    var renewedAt = subscription.renewedAt();
    var level = subscription.level();
    if (subscriber == null || renewedAt == null || level == null) {
      return null;
    }
    return recipientId ->
      new VKLiveChannelSubscriptionEvent(
        event.id(),
        recipientId,
        subscriber.nick(),
        level.name(),
        subscription.amount(),
        Instant.ofEpochSecond(renewedAt)
      );
  }
}
