package io.github.opendonationassistant.vk.reward;

import io.micronaut.serde.annotation.Serdeable;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

@Serdeable
public record RewardAccessRuleData(
  @Nullable String mode,
  @Nullable List<String> roles,
  @Nullable List<String> users,
  @Nullable List<String> excludedUsers
) {

  public static Optional<RewardAccessRuleData> fromWidgetProperty(
    @Nullable Object value
  ) {
    if (!(value instanceof Map<?, ?> properties)) {
      return Optional.empty();
    }
    return Optional.of(
      new RewardAccessRuleData(
        normalizedMode(properties.get("mode")),
        strings(properties.get("roles")),
        strings(properties.get("users")),
        strings(properties.get("excludedUsers"))
      )
    );
  }

  public List<String> allowedUserEntries() {
    return normalizedEntries(users);
  }

  public List<String> excludedUserEntries() {
    return normalizedEntries(excludedUsers);
  }

  public List<String> roleIds() {
    return strings(roles)
      .stream()
      .map(role -> role.strip().toLowerCase(Locale.ROOT))
      .filter(role -> !role.isEmpty())
      .distinct()
      .toList();
  }

  public boolean allowsUser(@Nullable String nick) {
    var candidate = normalizedNick(nick);
    return candidate.isPresent() && allowedUserEntries().contains(candidate.get());
  }

  public boolean excludesUser(@Nullable String nick) {
    var candidate = normalizedNick(nick);
    return candidate.isPresent() && excludedUserEntries().contains(candidate.get());
  }

  private static Optional<String> normalizedNick(@Nullable String nick) {
    if (nick == null) {
      return Optional.empty();
    }
    var candidate = nick.strip().toLowerCase(Locale.ROOT);
    return candidate.isEmpty() ? Optional.empty() : Optional.of(candidate);
  }

  private static List<String> normalizedEntries(@Nullable Object value) {
    return strings(value)
      .stream()
      .map(entry -> withoutAt(entry.strip()).toLowerCase(Locale.ROOT))
      .filter(entry -> !entry.isEmpty())
      .distinct()
      .toList();
  }

  private static @Nullable String normalizedMode(@Nullable Object value) {
    if (value == null) {
      return null;
    }
    var mode = value.toString().strip().toLowerCase(Locale.ROOT);
    return mode.isEmpty() ? null : mode;
  }

  private static List<String> strings(@Nullable Object value) {
    if (!(value instanceof List<?> list)) {
      return List.of();
    }
    var entries = new ArrayList<String>();
    for (var element : list) {
      Optional.ofNullable(element).ifPresent(it -> entries.add(it.toString()));
    }
    return entries;
  }

  private static String withoutAt(String value) {
    return value.startsWith("@") ? value.substring(1) : value;
  }
}
