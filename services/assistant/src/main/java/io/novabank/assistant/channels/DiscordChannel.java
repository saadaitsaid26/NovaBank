package io.novabank.assistant.channels;

import com.zgamelogic.discord.annotations.DiscordController;
import com.zgamelogic.discord.annotations.DiscordMapping;
import io.novabank.assistant.ai.BankAssistantAgent;
import lombok.RequiredArgsConstructor;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import org.springframework.ai.chat.prompt.Prompt;

@DiscordController
@RequiredArgsConstructor
public class DiscordChannel {

    private final BankAssistantAgent assistantAgent;

    @DiscordMapping
    private void handleMessage(MessageReceivedEvent event) {
        if (event.getAuthor().isBot()) {
            return;
        }
        String query = event.getMessage().getContentRaw();
        String conversationId = event.getAuthor().getId();
        String response = assistantAgent.chat(new Prompt(query), conversationId);
        event.getChannel().sendMessage(response).queue();
    }
}
