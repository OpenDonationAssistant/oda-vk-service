package io.github.opendonationassistant.vk.subscriber;

import io.micronaut.data.annotation.Id;
import io.micronaut.data.annotation.MappedEntity;
import java.time.Instant;

@MappedEntity("subscribers")
public record SubscriberData(
  @Id String id,
  String recipientId,
  String vkUserId,
  String nick,
  Instant expiresAt,
  Instant updatedAt
) {}
