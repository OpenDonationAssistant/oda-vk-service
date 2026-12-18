package io.github.opendonationassistant.vk.reward;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

public class RewardAccessRuleDataTest {

  @Test
  public void testParsesSelectedModeFromWidgetProperty() {
    var rule = RewardAccessRuleData.fromWidgetProperty(selectedProperty())
      .orElseThrow();

    assertEquals("selected", rule.mode());
    assertEquals(List.of("broadcaster", "subscriber"), rule.roleIds());
    assertEquals(List.of("nick1", "nick2"), rule.allowedUserEntries());
    assertEquals(List.of("badnick"), rule.excludedUserEntries());
  }

  @Test
  public void testParsesAllModeAndIgnoresLists() {
    var rule = RewardAccessRuleData.fromWidgetProperty(
      Map.of(
        "mode",
        "all",
        "roles",
        List.of("subscriber"),
        "users",
        List.of("nick1"),
        "excludedUsers",
        List.of("badnick")
      )
    ).orElseThrow();

    assertEquals("all", rule.mode());
    assertEquals(List.of("subscriber"), rule.roleIds());
    assertEquals(List.of("nick1"), rule.allowedUserEntries());
    assertEquals(List.of("badnick"), rule.excludedUserEntries());
  }

  @Test
  public void testIgnoresMissingProperty() {
    assertTrue(RewardAccessRuleData.fromWidgetProperty(null).isEmpty());
  }

  @Test
  public void testIgnoresPropertyThatIsNotAnObject() {
    assertTrue(RewardAccessRuleData.fromWidgetProperty("selected").isEmpty());
    assertTrue(RewardAccessRuleData.fromWidgetProperty(List.of("selected")).isEmpty());
  }

  @Test
  public void testTreatsAbsentAndBlankModeAsAbsent() {
    assertNull(
      RewardAccessRuleData.fromWidgetProperty(Map.of()).orElseThrow().mode()
    );
    assertNull(
      RewardAccessRuleData.fromWidgetProperty(Map.of("mode", "   "))
        .orElseThrow()
        .mode()
    );
  }

  @Test
  public void testKeepsUnknownModeForEvaluationToAllowIt() {
    assertEquals(
      "role",
      RewardAccessRuleData.fromWidgetProperty(Map.of("mode", "role"))
        .orElseThrow()
        .mode()
    );
  }

  @Test
  public void testIgnoresBlankAndDuplicateEntries() {
    var rule = RewardAccessRuleData.fromWidgetProperty(
      Map.of(
        "mode",
        "selected",
        "roles",
        List.of(" ", "Subscriber", "subscriber"),
        "users",
        List.of(" nick1 ", "", "NICK1", "@nick2", "@"),
        "excludedUsers",
        List.of("  ", "@@badnick")
      )
    ).orElseThrow();

    assertEquals(List.of("subscriber"), rule.roleIds());
    assertEquals(List.of("nick1", "nick2"), rule.allowedUserEntries());
    assertEquals(List.of("@badnick"), rule.excludedUserEntries());
  }

  @Test
  public void testMatchesAllowedUserIgnoringCaseAndAt() {
    var rule = reward(List.of(), List.of("@NickOne"), List.of());

    assertTrue(rule.allowsUser("nickone"));
    assertTrue(rule.allowsUser("  NickOne  "));
    assertFalse(rule.allowsUser("other"));
    assertFalse(rule.allowsUser(null));
    assertFalse(rule.allowsUser("   "));
  }

  @Test
  public void testDoesNotDropAtFromViewerNick() {
    var rule = reward(List.of(), List.of("nickone"), List.of());

    assertFalse(rule.allowsUser("@nickone"));
  }

  @Test
  public void testMatchesExcludedUserIgnoringCaseAndAt() {
    var rule = reward(List.of(), List.of(), List.of("@BadNick"));

    assertTrue(rule.excludesUser("badnick"));
    assertTrue(rule.excludesUser("  BADNICK "));
    assertFalse(rule.excludesUser("nickone"));
    assertFalse(rule.excludesUser(null));
  }

  @Test
  public void testEmptyListsMatchNobody() {
    var rule = reward(List.of(), List.of(), List.of());

    assertFalse(rule.allowsUser("nickone"));
    assertFalse(rule.excludesUser("nickone"));
    assertTrue(rule.allowedUserEntries().isEmpty());
    assertTrue(rule.excludedUserEntries().isEmpty());
    assertTrue(rule.roleIds().isEmpty());
  }

  private static RewardAccessRuleData reward(
    List<String> roles,
    List<String> users,
    List<String> excludedUsers
  ) {
    return new RewardAccessRuleData("selected", roles, users, excludedUsers);
  }

  private static Map<String, Object> selectedProperty() {
    return Map.of(
      "mode",
      "selected",
      "roles",
      List.of("broadcaster", "subscriber"),
      "users",
      List.of("nick1", "nick2"),
      "excludedUsers",
      List.of("badnick")
    );
  }
}
