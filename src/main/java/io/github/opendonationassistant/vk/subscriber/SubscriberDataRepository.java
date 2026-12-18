package io.github.opendonationassistant.vk.subscriber;

import io.micronaut.data.annotation.Query;
import io.micronaut.data.jdbc.annotation.JdbcRepository;
import io.micronaut.data.model.query.builder.sql.Dialect;
import io.micronaut.data.repository.async.AsyncCrudRepository;
import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

@JdbcRepository(dialect = Dialect.POSTGRES)
public interface SubscriberDataRepository
  extends AsyncCrudRepository<SubscriberData, String> {
  CompletableFuture<Optional<SubscriberData>> findByRecipientIdAndVkUserIdAndExpiresAtAfter(
    String recipientId,
    String vkUserId,
    Instant moment
  );

  @Query(
    value = "INSERT INTO subscribers" +
    " (id, recipient_id, vk_user_id, nick, expires_at, updated_at)" +
    " VALUES (:id, :recipientId, :vkUserId, :nick, :expiresAt, :updatedAt)" +
    " ON CONFLICT (id) DO UPDATE SET nick = EXCLUDED.nick," +
    " expires_at = EXCLUDED.expires_at, updated_at = EXCLUDED.updated_at",
    nativeQuery = true
  )
  CompletableFuture<Void> upsert(
    String id,
    String recipientId,
    String vkUserId,
    String nick,
    Instant expiresAt,
    Instant updatedAt
  );
}
