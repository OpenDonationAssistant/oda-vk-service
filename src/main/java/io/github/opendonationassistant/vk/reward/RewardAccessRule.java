package io.github.opendonationassistant.vk.reward;

import io.github.opendonationassistant.vk.subscriber.SubscriberRepository;
import io.github.opendonationassistant.vk.webhook.VkWebhook;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public class RewardAccessRule {

  public static final String MODE_SELECTED = "selected";
  public static final String ROLE_BROADCASTER = "broadcaster";
  public static final String ROLE_SUBSCRIBER = "subscriber";
  public static final String DENIED_BY_EXCLUDED = "excluded";
  public static final String DENIED_BY_ALLOW_RULE = "allow-rule";

  private static final List<String> KNOWN_ROLES = List.of(
    ROLE_BROADCASTER,
    ROLE_SUBSCRIBER
  );

  private final RewardAccessRuleData data;
  private final SubscriberRepository subscribers;

  public RewardAccessRule(
    RewardAccessRuleData data,
    SubscriberRepository subscribers
  ) {
    this.data = data;
    this.subscribers = subscribers;
  }

  public CompletableFuture<Optional<String>> evaluate(
    VkWebhook.User user,
    String recipientId,
    String vkId
  ) {
    if (!MODE_SELECTED.equals(data.mode())) {
      return allowed();
    }
    if (data.excludesUser(user.nick())) {
      return denied(DENIED_BY_EXCLUDED);
    }
    if (data.allowsUser(user.nick())) {
      return allowed();
    }
    var roles = data
      .roleIds()
      .stream()
      .filter(KNOWN_ROLES::contains)
      .toList();
    if (roles.isEmpty()) {
      return denied(DENIED_BY_ALLOW_RULE);
    }
    return holdsAnyRole(roles, user, recipientId, vkId).thenApply(held ->
      held ? Optional.<String>empty() : Optional.of(DENIED_BY_ALLOW_RULE)
    );
  }

  private CompletableFuture<Boolean> holdsAnyRole(
    List<String> roles,
    VkWebhook.User user,
    String recipientId,
    String vkId
  ) {
    if (roles.contains(ROLE_BROADCASTER) && isBroadcaster(user, vkId)) {
      return CompletableFuture.completedFuture(true);
    }
    var vkUserId = user.id();
    if (roles.contains(ROLE_SUBSCRIBER) && vkUserId != null) {
      return subscribers.isActive(recipientId, String.valueOf(vkUserId));
    }
    return CompletableFuture.completedFuture(false);
  }

  private static boolean isBroadcaster(VkWebhook.User user, String vkId) {
    var vkUserId = user.id();
    return vkUserId != null && String.valueOf(vkUserId).equals(vkId);
  }

  private static CompletableFuture<Optional<String>> allowed() {
    return CompletableFuture.completedFuture(Optional.empty());
  }

  private static CompletableFuture<Optional<String>> denied(String reason) {
    return CompletableFuture.completedFuture(Optional.of(reason));
  }
}
