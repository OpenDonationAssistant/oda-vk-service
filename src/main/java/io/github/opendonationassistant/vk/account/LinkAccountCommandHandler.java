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
public class LinkAccountCommandHandler
  extends AbstractMessageHandler<VKCommand.LinkVkAccount> {

  private final VkAccountRepository repository;

  public LinkAccountCommandHandler(
    ObjectMapper mapper,
    VkAccountRepository repository
  ) {
    super(mapper);
    this.repository = repository;
  }

  @Override
  public void handle(@Valid VKCommand.LinkVkAccount command) throws IOException {
    repository
      .create(
        command.recipientId(),
        command.refreshTokenId(),
        command.id(),
        command.username(),
        command.channelUrl()
      )
      .join();
  }
}
