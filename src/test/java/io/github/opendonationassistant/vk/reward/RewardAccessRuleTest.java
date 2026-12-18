package io.github.opendonationassistant.vk.reward;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import io.github.opendonationassistant.vk.subscriber.SubscriberRepository;
import io.github.opendonationassistant.vk.webhook.VkWebhook;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;

public class RewardAccessRuleTest {

  private static final String RECIPIENT_ID = "recipient-123";
  private static final String BROADCASTER_VK_ID = "29586153";
  private static final Long VIEWER_VK_ID = 15346984L;

  private final SubscriberRepository subscribers = mock(
    SubscriberRepository.class
  );

  @Test
  public void testAllowsAllMode() {
    assertTrue(denial(rule("all"), viewer()).isEmpty());
    verifyNoInteractions(subscribers);
  }

  @Test
  public void testAllowsAllModeEvenWhenBlacklisted() {
    var rule = new RewardAccessRuleData(
      "all",
      List.of("subscriber"),
      List.of(),
      List.of("viewer")
    );

    assertTrue(denial(rule, viewer()).isEmpty());
    verifyNoInteractions(subscribers);
  }

  @Test
  public void testAllowsLegacyAndUnknownModes() {
    assertTrue(denial(rule("role"), viewer()).isEmpty());
    assertTrue(denial(rule("users"), viewer()).isEmpty());
    assertTrue(denial(rule("everyone"), viewer()).isEmpty());
    verifyNoInteractions(subscribers);
  }

  @Test
  public void testAllowsBroadcasterOfSelectedMode() {
    var rule = selected(List.of("broadcaster"), List.of(), List.of());

    assertTrue(denial(rule, broadcaster()).isEmpty());
    verifyNoInteractions(subscribers);
  }

  @Test
  public void testAllowsActiveSubscriber() {
    var rule = selected(List.of("subscriber"), List.of(), List.of());
    when(subscribers.isActive(RECIPIENT_ID, String.valueOf(VIEWER_VK_ID)))
      .thenReturn(CompletableFuture.completedFuture(true));

    assertTrue(denial(rule, viewer()).isEmpty());
  }

  @Test
  public void testDeniesExpiredSubscriber() {
    var rule = selected(List.of("subscriber"), List.of(), List.of());
    when(subscribers.isActive(RECIPIENT_ID, String.valueOf(VIEWER_VK_ID)))
      .thenReturn(CompletableFuture.completedFuture(false));

    assertEquals(
      Optional.of(RewardAccessRule.DENIED_BY_ALLOW_RULE),
      denial(rule, viewer())
    );
  }

  @Test
  public void testDeniesViewerWithoutVkId() {
    var rule = selected(List.of("broadcaster", "subscriber"), List.of(), List.of());

    assertEquals(
      Optional.of(RewardAccessRule.DENIED_BY_ALLOW_RULE),
      denial(rule, new VkWebhook.User("Viewer", null))
    );
    verifyNoInteractions(subscribers);
  }

  @Test
  public void testAllowsAllowListedNick() {
    var rule = selected(List.of(), List.of("@Viewer"), List.of());

    assertTrue(denial(rule, viewer()).isEmpty());
    verifyNoInteractions(subscribers);
  }

  @Test
  public void testAllowsAllowListedNickIgnoringCase() {
    var rule = selected(List.of("subscriber"), List.of("Viewer"), List.of());

    assertTrue(denial(rule, viewer()).isEmpty());
    verifyNoInteractions(subscribers);
  }

  @Test
  public void testDeniesWhenRolesAndUsersAreEmpty() {
    var rule = selected(List.of(), List.of(), List.of());

    assertEquals(
      Optional.of(RewardAccessRule.DENIED_BY_ALLOW_RULE),
      denial(rule, viewer())
    );
    verifyNoInteractions(subscribers);
  }

  @Test
  public void testDeniesWhenOnlyUnknownRolesAreSelected() {
    var rule = selected(List.of("moderator", "vip"), List.of(), List.of());

    assertEquals(
      Optional.of(RewardAccessRule.DENIED_BY_ALLOW_RULE),
      denial(rule, viewer())
    );
    verifyNoInteractions(subscribers);
  }

  @Test
  public void testDeniesBlacklistedViewerWithActiveSubscription() {
    var rule = selected(
      List.of("broadcaster", "subscriber"),
      List.of("viewer"),
      List.of("@VIEWER")
    );

    assertEquals(
      Optional.of(RewardAccessRule.DENIED_BY_EXCLUDED),
      denial(rule, viewer())
    );
    verifyNoInteractions(subscribers);
  }

  @Test
  public void testDeniesBlacklistedBroadcaster() {
    var rule = selected(List.of("broadcaster"), List.of(), List.of("stcarolas"));

    assertEquals(
      Optional.of(RewardAccessRule.DENIED_BY_EXCLUDED),
      denial(rule, broadcaster())
    );
    verifyNoInteractions(subscribers);
  }

  @Test
  public void testAllowsViewerWhoHoldsOneOfSelectedRoles() {
    var rule = selected(
      List.of("moderator", "broadcaster"),
      List.of(),
      List.of()
    );

    assertTrue(denial(rule, broadcaster()).isEmpty());
  }

  private Optional<String> denial(
    RewardAccessRuleData rule,
    VkWebhook.User user
  ) {
    return new RewardAccessRule(rule, subscribers)
      .evaluate(user, RECIPIENT_ID, BROADCASTER_VK_ID)
      .join();
  }

  private static VkWebhook.User viewer() {
    return new VkWebhook.User("Viewer", VIEWER_VK_ID);
  }

  private static VkWebhook.User broadcaster() {
    return new VkWebhook.User(
      "stCarolas",
      Long.parseLong(BROADCASTER_VK_ID)
    );
  }

  private static RewardAccessRuleData rule(String mode) {
    return new RewardAccessRuleData(mode, List.of(), List.of(), List.of());
  }

  private static RewardAccessRuleData selected(
    List<String> roles,
    List<String> users,
    List<String> excludedUsers
  ) {
    return new RewardAccessRuleData("selected", roles, users, excludedUsers);
  }
}
