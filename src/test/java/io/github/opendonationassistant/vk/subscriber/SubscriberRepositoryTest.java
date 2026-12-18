package io.github.opendonationassistant.vk.subscriber;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

public class SubscriberRepositoryTest {

  private static final String RECIPIENT_ID = "recipient-123";
  private static final Long VK_USER_ID = 20694169L;
  private static final String NICK = "nata_tam";
  private static final Instant RENEWED_AT = Instant.ofEpochSecond(1777073477L);

  private final SubscriberDataRepository repository = mock(
    SubscriberDataRepository.class
  );
  private final SubscriberRepository cache = new SubscriberRepository(
    repository
  );

  @BeforeEach
  public void stubUpsert() {
    when(
      repository.upsert(
        anyString(),
        anyString(),
        anyString(),
        anyString(),
        any(Instant.class),
        any(Instant.class)
      )
    ).thenReturn(CompletableFuture.completedFuture(null));
  }

  @Test
  public void testStoresRenewalWithExpiryFromDaysDuration() {
    assertNull(
      cache.renew(RECIPIENT_ID, VK_USER_ID, NICK, RENEWED_AT, 30L).join()
    );

    var expiresAt = expiresAtCaptor();
    assertEquals(RENEWED_AT.plus(30, ChronoUnit.DAYS), expiresAt);
    var updatedAt = updatedAtCaptor();
    assertFalse(updatedAt.isBefore(RENEWED_AT));
  }

  @Test
  public void testStoresRenewalWithNickAndUserId() {
    cache.renew(RECIPIENT_ID, VK_USER_ID, NICK, RENEWED_AT, 60L).join();

    verify(repository).upsert(
      eq("recipient-123:20694169"),
      eq(RECIPIENT_ID),
      eq("20694169"),
      eq(NICK),
      eq(RENEWED_AT.plus(60, ChronoUnit.DAYS)),
      any(Instant.class)
    );
  }

  @Test
  public void testFallsBackToThirtyDaysWithoutDaysDuration() {
    cache.renew(RECIPIENT_ID, VK_USER_ID, NICK, RENEWED_AT, null).join();

    assertEquals(
      RENEWED_AT.plus(30, ChronoUnit.DAYS),
      expiresAtCaptor()
    );
  }

  @Test
  public void testSkipsRenewalWithoutUserId() {
    assertNull(cache.renew(RECIPIENT_ID, null, NICK, RENEWED_AT, 30L).join());

    verifyNoInteractions(repository);
  }

  @Test
  public void testSkipsRenewalWithoutNick() {
    assertNull(cache.renew(RECIPIENT_ID, VK_USER_ID, null, RENEWED_AT, 30L).join());
    assertNull(cache.renew(RECIPIENT_ID, VK_USER_ID, "  ", RENEWED_AT, 30L).join());

    verifyNoInteractions(repository);
  }

  @Test
  public void testSkipsRenewalWithoutRenewalTime() {
    assertNull(cache.renew(RECIPIENT_ID, VK_USER_ID, NICK, null, 30L).join());

    verifyNoInteractions(repository);
  }

  @Test
  public void testDoesNotFailWhenUpsertFails() {
    when(
      repository.upsert(
        anyString(),
        anyString(),
        anyString(),
        anyString(),
        any(Instant.class),
        any(Instant.class)
      )
    ).thenReturn(
      CompletableFuture.failedFuture(
        new CompletionException(new RuntimeException("db down"))
      )
    );

    assertNull(cache.renew(RECIPIENT_ID, VK_USER_ID, NICK, RENEWED_AT, 30L).join());
  }

  @Test
  public void testReportsActiveSubscription() {
    when(
      repository.findByRecipientIdAndVkUserIdAndExpiresAtAfter(
        eq(RECIPIENT_ID),
        eq("20694169"),
        any(Instant.class)
      )
    ).thenReturn(
      CompletableFuture.completedFuture(
        Optional.of(
          new SubscriberData(
            "recipient-123:20694169",
            RECIPIENT_ID,
            "20694169",
            NICK,
            RENEWED_AT.plus(30, ChronoUnit.DAYS),
            RENEWED_AT
          )
        )
      )
    );

    assertTrue(cache.isActive(RECIPIENT_ID, "20694169").join());
  }

  @Test
  public void testReportsExpiredSubscriptionAsInactive() {
    when(
      repository.findByRecipientIdAndVkUserIdAndExpiresAtAfter(
        anyString(),
        anyString(),
        any(Instant.class)
      )
    ).thenReturn(CompletableFuture.completedFuture(Optional.empty()));

    assertFalse(cache.isActive(RECIPIENT_ID, "20694169").join());
  }

  @Test
  public void testReportsInactiveWhenLookupFails() {
    when(
      repository.findByRecipientIdAndVkUserIdAndExpiresAtAfter(
        anyString(),
        anyString(),
        any(Instant.class)
      )
    ).thenReturn(
      CompletableFuture.failedFuture(new RuntimeException("db down"))
    );

    assertFalse(cache.isActive(RECIPIENT_ID, "20694169").join());
  }

  @Test
  public void testLooksUpSubscriptionAsOfNow() {
    when(
      repository.findByRecipientIdAndVkUserIdAndExpiresAtAfter(
        anyString(),
        anyString(),
        any(Instant.class)
      )
    ).thenReturn(CompletableFuture.completedFuture(Optional.empty()));

    var before = Instant.now();
    cache.isActive(RECIPIENT_ID, "20694169").join();

    var momentCaptor = ArgumentCaptor.forClass(Instant.class);
    verify(repository).findByRecipientIdAndVkUserIdAndExpiresAtAfter(
      eq(RECIPIENT_ID),
      eq("20694169"),
      momentCaptor.capture()
    );
    var moment = momentCaptor.getValue();
    assertFalse(moment.isBefore(before));
    assertFalse(moment.isAfter(Instant.now().plus(1, ChronoUnit.MINUTES)));
  }

  private Instant expiresAtCaptor() {
    var captor = ArgumentCaptor.forClass(Instant.class);
    verify(repository).upsert(
      anyString(),
      anyString(),
      anyString(),
      anyString(),
      captor.capture(),
      any(Instant.class)
    );
    return captor.getValue();
  }

  private Instant updatedAtCaptor() {
    var captor = ArgumentCaptor.forClass(Instant.class);
    verify(repository).upsert(
      anyString(),
      anyString(),
      anyString(),
      anyString(),
      any(Instant.class),
      captor.capture()
    );
    return captor.getValue();
  }
}
