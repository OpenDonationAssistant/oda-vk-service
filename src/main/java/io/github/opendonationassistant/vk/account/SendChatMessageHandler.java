package io.github.opendonationassistant.vk.account;

import io.github.opendonationassistant.commons.logging.ODALogger;
import io.github.opendonationassistant.events.AbstractMessageHandler;
import io.github.opendonationassistant.events.vk.VKCommand;
import io.micronaut.serde.ObjectMapper;
import io.micronaut.validation.Validated;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import jakarta.validation.Valid;
import java.util.Map;

@Singleton
@Validated
public class SendChatMessageHandler
  extends AbstractMessageHandler<VKCommand.SendVKLiveMessageCommand> {

  private final ODALogger log = new ODALogger(this);

  @Inject
  public SendChatMessageHandler(ObjectMapper mapper) {
    super(mapper);
  }

  // TODO(security): AbstractMessageHandler.handle(byte[]) logs the full
  // payload at INFO, which includes senderRefreshTokenId and user-authored
  // message text. Redact in oda-libraries, or drop senderRefreshTokenId
  // here once the token is resolved via TokenRPC from recipientId.
  @Override
  public void handle(@Valid VKCommand.SendVKLiveMessageCommand message) {
    // TODO(chat): resolve the account and forward the message through
    // VkClient#sendChatMessage.
    log.warn(
      "SendVKLiveMessageCommand is wired but not implemented yet",
      Map.of(
        "recipientId",
        message.recipientId(),
        "recipientVkId",
        message.recipientVkId()
      )
    );
  }
}
