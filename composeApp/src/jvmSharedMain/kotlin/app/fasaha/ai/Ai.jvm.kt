package app.fasaha.ai

import com.anthropic.client.okhttp.AnthropicOkHttpClient
import com.anthropic.errors.AnthropicIoException
import com.anthropic.errors.AnthropicServiceException
import com.anthropic.errors.RateLimitException
import com.anthropic.errors.UnauthorizedException
import com.anthropic.models.messages.MessageCreateParams
import com.anthropic.models.messages.OutputConfig
import com.anthropic.models.messages.StopReason
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Duration

actual fun createAi(apiKey: String): Ai {
    val client =
        AnthropicOkHttpClient
            .builder()
            .apiKey(apiKey)
            .timeout(Duration.ofSeconds(90))
            .maxRetries(2)
            .build()
    return Ai { model, system, user, maxTokens ->
        withContext(Dispatchers.IO) {
            val params =
                MessageCreateParams
                    .builder()
                    .model(model)
                    .maxTokens(maxTokens)
                    // Short lookups: little thinking keeps the word sheet quick.
                    .outputConfig(OutputConfig.builder().effort(OutputConfig.Effort.LOW).build())
                    .system(system)
                    .addUserMessage(user)
                    .build()
            val msg =
                try {
                    client.messages().create(params)
                } catch (e: UnauthorizedException) {
                    throw AiException("The AI key was refused. Check it in Settings.")
                } catch (e: RateLimitException) {
                    throw AiException("Too many AI requests right now. Try again in a minute.")
                } catch (e: AnthropicIoException) {
                    throw AiException("No internet connection. It will be tried again later.", offline = true)
                } catch (e: AnthropicServiceException) {
                    throw AiException("The AI service answered with an error (${e.statusCode()}). Try again later.")
                }
            if (msg.stopReason().orElse(null) == StopReason.REFUSAL) throw AiException("The AI declined this request.")
            msg.content().mapNotNull { it.text().orElse(null)?.text() }.joinToString("")
        }
    }
}
