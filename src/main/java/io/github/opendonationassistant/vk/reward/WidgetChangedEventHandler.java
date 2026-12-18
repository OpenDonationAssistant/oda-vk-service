package io.github.opendonationassistant.vk.reward;

import io.github.opendonationassistant.commons.logging.ODALogger;
import io.github.opendonationassistant.rabbit.Exchange;
import io.github.opendonationassistant.vk.account.VkAccount;
import io.github.opendonationassistant.vk.account.VkAccountRepository;
import io.micronaut.rabbitmq.annotation.Queue;
import io.micronaut.rabbitmq.annotation.RabbitListener;
import io.micronaut.serde.annotation.Serdeable;
import jakarta.inject.Inject;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import org.jspecify.annotations.Nullable;

@RabbitListener
public class WidgetChangedEventHandler {

  public static final String QUEUE_NAME = "vk.config-music";
  public static final io.github.opendonationassistant.rabbit.Queue QUEUE =
    new io.github.opendonationassistant.rabbit.Queue(QUEUE_NAME);
  public static final Exchange BINDING = Exchange.Exchange(
    "changes.widgets",
    Map.of("media", WidgetChangedEventHandler.QUEUE)
  );

  private static final RewardAccessRuleData DEFAULT_ACCESS_RULE =
    new RewardAccessRuleData("all", List.of(), List.of(), List.of());

  private final ODALogger log = new ODALogger(this);

  private final VkAccountRepository accountRepository;

  @Inject
  public WidgetChangedEventHandler(VkAccountRepository accountRepository) {
    this.accountRepository = accountRepository;
  }

  @Queue("vk.config-music")
  public void handle(WidgetChangedEvent event) throws IOException {
    if (!"updated".equals(event.type())) {
      log.debug("Received event is not update");
      return;
    }

    var widget = event.widget();
    if (widget == null) {
      log.debug("Missing widget");
      return;
    }
    if (!"media".equals(widget.type())) {
      log.debug("Wrong type");
      return;
    }

    var config = widget.config();
    if (config == null) {
      log.debug("Missing config");
      return;
    }

    var properties = config.properties();
    if (properties == null) {
      log.debug("Missing properties");
      return;
    }

    var ownerId = widget.ownerId();
    if (ownerId == null) {
      log.debug("Missing ownerId");
      return;
    }

    accountRepository
      .findByRecipientId(ownerId)
      .thenCompose(accounts -> {
        if (accounts.isEmpty()) {
          log.debug("Missing accounts");
          return CompletableFuture.completedFuture(null);
        }
        log.info("Updating reward for account", Map.of("recipientId", ownerId));
        var updates = accounts
          .stream()
          .map(account ->
            processSystem(widget.id(), properties, "vklive", account)
          )
          .toArray(CompletableFuture<?>[]::new);
        return CompletableFuture.allOf(updates);
      })
      .join();
  }

  private CompletableFuture<Void> processSystem(
    String widgetId,
    List<WidgetProperty> properties,
    String system,
    VkAccount account
  ) {
    var enabled = findBoolProperty(
      properties,
      system + "PointsRequestsEnabled"
    );
    log.info("music-" + system + "-request-title: " + enabled);
    if (!enabled) {
      log.debug("System is disabled");
      return CompletableFuture.completedFuture(null);
    }

    var title = findStringProperty(
      properties,
      "music-" + system + "-request-title"
    );
    log.info("music-" + system + "-request-title: " + title);
    if (title == null) {
      log.debug("Missing title");
      return CompletableFuture.completedFuture(null);
    }
    Integer cost = findIntProperty(
      properties,
      "music-" + system + "-request-cost"
    );
    log.info("music-" + system + "-request-cost: " + cost);
    if (cost == null) {
      log.debug("Missing cost");
      return CompletableFuture.completedFuture(null);
    }
    var rule = findAccessRule(properties, system);
    log.debug("Creating reward");
    var recipientId = account.data().recipientId();
    return account
      .getRewardsForWidget(widgetId)
      .thenCompose(rewards ->
        rewards
          .stream()
          .findFirst()
          .map(reward -> reward.update(title, cost, rule))
          .orElseGet(() ->
            account.createReward(widgetId, "music", title, cost, rule)
          )
      )
      .exceptionally(error -> {
        log.error(
          "Failed to sync reward for widget %s and recipient %s".formatted(
              widgetId,
              recipientId
            ),
          error instanceof Exception exception
            ? exception
            : new RuntimeException(error)
        );
        return null;
      });
  }

  private boolean findBoolProperty(
    List<WidgetProperty> properties,
    String name
  ) {
    return properties
      .stream()
      .filter(p -> name.equals(p.name()))
      .findFirst()
      .map(WidgetProperty::value)
      .map(v -> Boolean.TRUE.equals(v))
      .orElse(false);
  }

  private @Nullable String findStringProperty(
    List<WidgetProperty> properties,
    String name
  ) {
    return properties
      .stream()
      .filter(p -> name.equals(p.name()))
      .findFirst()
      .map(WidgetProperty::value)
      .map(Object::toString)
      .orElse(null);
  }

  private RewardAccessRuleData findAccessRule(
    List<WidgetProperty> properties,
    String system
  ) {
    return properties
      .stream()
      .filter(p -> ("music-" + system + "-request-allow").equals(p.name()))
      .findFirst()
      .flatMap(property ->
        RewardAccessRuleData.fromWidgetProperty(property.value())
      )
      .orElse(DEFAULT_ACCESS_RULE);
  }

  private @Nullable Integer findIntProperty(
    List<WidgetProperty> properties,
    String name
  ) {
    return properties
      .stream()
      .filter(p -> name.equals(p.name()))
      .findFirst()
      .map(WidgetProperty::value)
      .filter(v -> v instanceof Number)
      .map(v -> ((Number) v).intValue())
      .orElse(null);
  }

  @Serdeable
  public static record WidgetChangedEvent(
    String type,
    Widget widget,
    String source,
    @Nullable String originId
  ) {}

  @Serdeable
  public static record Widget(
    String id,
    String type,
    Integer sortOrder,
    String name,
    Boolean enabled,
    String ownerId,
    WidgetConfig config
  ) {}

  @Serdeable
  public static record WidgetConfig(List<WidgetProperty> properties) {}

  @Serdeable
  public static record WidgetProperty(
    String name,
    @Nullable String displayName,
    @Nullable String type,
    @Nullable Object value
  ) {}
}
