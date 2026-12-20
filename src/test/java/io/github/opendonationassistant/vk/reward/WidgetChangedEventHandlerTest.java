package io.github.opendonationassistant.vk.reward;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import io.github.opendonationassistant.events.widget.Widget;
import io.github.opendonationassistant.events.widget.Widget.WidgetConfig;
import io.github.opendonationassistant.events.widget.Widget.WidgetProperty;
import io.github.opendonationassistant.events.widget.WidgetChangedEvent;
import io.github.opendonationassistant.vk.account.VkAccount;
import io.github.opendonationassistant.vk.account.VkAccountData;
import io.github.opendonationassistant.vk.account.VkAccountRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

public class WidgetChangedEventHandlerTest {

  private static final String WIDGET_ID = "widget-id";
  private static final String RECIPIENT_ID = "recipient-123";

  private final VkAccountRepository accountRepository = mock(
    VkAccountRepository.class
  );
  private final WidgetChangedEventHandler handler =
    new WidgetChangedEventHandler(accountRepository);

  @Test
  public void testCreatesRewardWithParsedRule() throws Exception {
    var account = knownAccount();
    when(account.getRewardsForWidget(WIDGET_ID)).thenReturn(
      CompletableFuture.completedFuture(List.of())
    );
    when(
      account.createReward(anyString(), anyString(), anyString(), anyInt(), any())
    ).thenReturn(CompletableFuture.completedFuture(null));

    handler.handle(event("updated", "media", properties(selectedRuleProperty())));

    var ruleCaptor = ArgumentCaptor.forClass(RewardAccessRuleData.class);
    verify(account).createReward(
      eq(WIDGET_ID),
      eq("music"),
      eq("Song"),
      eq(100),
      ruleCaptor.capture()
    );
    assertEquals(selectedRule(), ruleCaptor.getValue());
  }

  @Test
  public void testUpdatesExistingRewardWithParsedRule() throws Exception {
    var account = knownAccount();
    var reward = mock(VkReward.class);
    when(account.getRewardsForWidget(WIDGET_ID)).thenReturn(
      CompletableFuture.completedFuture(List.of(reward))
    );
    when(reward.update(anyString(), anyInt(), any())).thenReturn(
      CompletableFuture.completedFuture(null)
    );

    handler.handle(event("updated", "media", properties(selectedRuleProperty())));

    verify(reward).update(eq("Song"), eq(100), eq(selectedRule()));
    verify(account, never()).createReward(
      anyString(),
      anyString(),
      anyString(),
      anyInt(),
      any()
    );
  }

  @Test
  public void testStoresDefaultAllowAllRuleWhenPropertyIsMissing()
    throws Exception {
    var account = knownAccount();
    when(account.getRewardsForWidget(WIDGET_ID)).thenReturn(
      CompletableFuture.completedFuture(List.of())
    );

    handler.handle(event("updated", "media", properties(null)));

    var ruleCaptor = ArgumentCaptor.forClass(RewardAccessRuleData.class);
    verify(account).createReward(
      eq(WIDGET_ID),
      eq("music"),
      eq("Song"),
      eq(100),
      ruleCaptor.capture()
    );
    assertEquals(
      new RewardAccessRuleData("all", List.of(), List.of(), List.of()),
      ruleCaptor.getValue()
    );
  }

  @Test
  public void testIgnoresDisabledSystem() throws Exception {
    var account = knownAccount();

    handler.handle(event("updated", "media", disabledProperties()));

    verify(account, never()).getRewardsForWidget(anyString());
    verify(account, never()).createReward(
      anyString(),
      anyString(),
      anyString(),
      anyInt(),
      any()
    );
  }

  @Test
  public void testIgnoresEventThatIsNotAnUpdate() throws Exception {
    handler.handle(event("created", "media", properties(selectedRuleProperty())));

    verifyNoInteractions(accountRepository);
  }

  @Test
  public void testIgnoresWidgetOfAnotherType() throws Exception {
    handler.handle(
      event("updated", "donationgoal", properties(selectedRuleProperty()))
    );

    verifyNoInteractions(accountRepository);
  }

  @Test
  public void testIgnoresEventWithoutAccounts() throws Exception {
    when(accountRepository.findByRecipientId(RECIPIENT_ID)).thenReturn(
      CompletableFuture.completedFuture(List.of())
    );

    handler.handle(event("updated", "media", properties(selectedRuleProperty())));

    verify(accountRepository).findByRecipientId(RECIPIENT_ID);
  }

  private VkAccount knownAccount() {
    var account = mock(VkAccount.class);
    when(account.data()).thenReturn(
      new VkAccountData(
        "id",
        "29586153",
        "stCarolas",
        "stcarolas",
        RECIPIENT_ID,
        "refresh-token-id"
      )
    );
    when(accountRepository.findByRecipientId(RECIPIENT_ID)).thenReturn(
      CompletableFuture.completedFuture(List.of(account))
    );
    return account;
  }

  private static RewardAccessRuleData selectedRule() {
    return new RewardAccessRuleData(
      "selected",
      List.of("broadcaster", "subscriber"),
      List.of("@nick1"),
      List.of("badnick")
    );
  }

  private static Map<String, Object> selectedRuleProperty() {
    return Map.of(
      "mode",
      "selected",
      "roles",
      List.of("broadcaster", "subscriber"),
      "users",
      List.of("@nick1"),
      "excludedUsers",
      List.of("badnick")
    );
  }

  private static List<WidgetProperty> disabledProperties() {
    var properties = new ArrayList<WidgetProperty>();
    properties.add(property("vklivePointsRequestsEnabled", false));
    return properties;
  }

  private static List<WidgetProperty> properties(
    @Nullable Map<String, Object> rule
  ) {
    var properties = new ArrayList<WidgetProperty>();
    properties.add(property("vklivePointsRequestsEnabled", true));
    properties.add(property("music-vklive-request-title", "Song"));
    properties.add(property("music-vklive-request-cost", 100));
    if (rule != null) {
      properties.add(property("music-vklive-request-allow", rule));
    }
    return properties;
  }

  private static WidgetProperty property(
    String name,
    Object value
  ) {
    return new WidgetProperty(
      name,
      "",
      "string",
      value
    );
  }

  private static WidgetChangedEvent event(
    String type,
    String widgetType,
    List<WidgetProperty> properties
  ) {
    return new WidgetChangedEvent(
      type,
      new Widget(
        WIDGET_ID,
        widgetType,
        1,
        "Music",
        true,
        RECIPIENT_ID,
        false,
        new WidgetConfig(properties)
      ),
      "config",
      "origin-id"
    );
  }
}
