package io.github.opendonationassistant.vk.account;

import io.github.opendonationassistant.events.AbstractMessageHandler;
import io.github.opendonationassistant.events.vk.VKCommand;
import io.micronaut.serde.ObjectMapper;
import io.micronaut.validation.Validated;
import jakarta.inject.Singleton;
import jakarta.validation.Valid;
import java.io.IOException;

@Singleton
@Validated
public class UnlinkAccountCommandHandler
  extends AbstractMessageHandler<VKCommand.UnlinkVkAccount> {

  private final VkAccountRepository repository;

  public UnlinkAccountCommandHandler(
    ObjectMapper mapper,
    VkAccountRepository repository
  ) {
    super(mapper);
    this.repository = repository;
  }

  @Override
  public void handle(@Valid VKCommand.UnlinkVkAccount command) throws IOException {
    repository
      .deleteByRecipientIdAndRefreshTokenId(
        command.recipientId(),
        command.refreshTokenId()
      )
      .join();
  }
}
