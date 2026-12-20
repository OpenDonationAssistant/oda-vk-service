package io.github.opendonationassistant.integration;

import io.github.opendonationassistant.events.media.MediaRPC.AddMediaRequest;
import io.github.opendonationassistant.events.media.MediaRPC.AddMediaResponse;
import io.micronaut.rabbitmq.annotation.Binding;
import io.micronaut.rabbitmq.annotation.RabbitClient;
import io.micronaut.rabbitmq.annotation.RabbitProperty;
import java.util.concurrent.CompletableFuture;
import org.jspecify.annotations.Nullable;

@RabbitClient("rpc")
@RabbitProperty(name = "replyTo", value = "amq.rabbitmq.reply-to")
public interface MediaRPC {
  @Binding("media.add")
  CompletableFuture<@Nullable AddMediaResponse> add(AddMediaRequest request);
}
