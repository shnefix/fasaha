package app.fasaha.ai

import com.anthropic.client.AnthropicClient
import com.anthropic.client.okhttp.AnthropicOkHttpClient
import com.anthropic.core.JsonValue
import com.anthropic.errors.AnthropicIoException
import com.anthropic.errors.AnthropicServiceException
import com.anthropic.errors.RateLimitException
import com.anthropic.errors.UnauthorizedException
import com.anthropic.models.messages.JsonOutputFormat
import com.anthropic.models.messages.MessageCreateParams
import com.anthropic.models.messages.OutputConfig
import com.anthropic.models.messages.StopReason
import com.fasterxml.jackson.databind.ObjectMapper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.time.Duration
import kotlin.coroutines.coroutineContext

actual fun createAi(apiKey: String): Ai = ClaudeAi(apiKey)

private class ClaudeAi(
    apiKey: String,
) : Ai {
    private val client: AnthropicClient =
        AnthropicOkHttpClient
            .builder()
            .apiKey(apiKey)
            .timeout(Duration.ofSeconds(90))
            .maxRetries(2)
            .build()

    private fun params(
        model: String,
        system: String,
        user: String,
        maxTokens: Long,
        schema: String? = null,
    ): MessageCreateParams =
        MessageCreateParams
            .builder()
            .model(model)
            .maxTokens(maxTokens)
            // Short lookups: little thinking keeps the word sheet quick. Writing gets a bit more.
            .outputConfig(
                OutputConfig
                    .builder()
                    .effort(if (model == Models.WRITER) OutputConfig.Effort.MEDIUM else OutputConfig.Effort.LOW)
                    .apply { if (schema != null) format(jsonFormat(schema)) }
                    .build(),
            ).system(system)
            .addUserMessage(user)
            .build()

    /** Structured output: the answer is always valid JSON in the shape of [schema]. */
    private fun jsonFormat(schema: String): JsonOutputFormat {
        @Suppress("UNCHECKED_CAST")
        val map = ObjectMapper().readValue(schema, Map::class.java) as Map<String, Any?>
        return JsonOutputFormat
            .builder()
            .schema(
                JsonOutputFormat.Schema
                    .builder()
                    .putAllAdditionalProperties(map.mapValues { (_, v) -> JsonValue.from(v) })
                    .build(),
            ).build()
    }

    private inline fun <T> mapped(block: () -> T): T =
        try {
            block()
        } catch (e: UnauthorizedException) {
            throw AiException("The AI key was refused. Check it in Settings.", stopsQueue = true)
        } catch (e: RateLimitException) {
            throw AiException("Too many AI requests right now. Try again in a minute.", stopsQueue = true)
        } catch (e: AnthropicIoException) {
            throw AiException("No internet connection. It will be tried again later.", offline = true)
        } catch (e: AnthropicServiceException) {
            throw AiException(
                "The AI service answered with an error (${e.statusCode()}). Try again later.",
                stopsQueue =
                    e.statusCode() >= 500,
            )
        }

    override suspend fun ask(
        model: String,
        system: String,
        user: String,
        maxTokens: Long,
    ): String = create(params(model, system, user, maxTokens))

    override suspend fun askStructured(
        model: String,
        system: String,
        user: String,
        maxTokens: Long,
        schema: String,
    ): String = create(params(model, system, user, maxTokens, schema))

    private suspend fun create(params: MessageCreateParams): String =
        withContext(Dispatchers.IO) {
            val msg = mapped { client.messages().create(params) }
            when (msg.stopReason().orElse(null)) {
                StopReason.REFUSAL -> throw AiException("The AI declined this request.")
                // A cut-off answer is half a JSON object or half a sentence: never use it.
                StopReason.MAX_TOKENS -> throw AiException("The AI answer was too long and got cut off. Try again.")
                else -> Unit
            }
            msg.content().mapNotNull { it.text().orElse(null)?.text() }.joinToString("")
        }

    override suspend fun checkKey() {
        withContext(Dispatchers.IO) { mapped { client.models().list() } }
    }

    override suspend fun stream(
        model: String,
        system: String,
        user: String,
        maxTokens: Long,
        onText: (String) -> Unit,
    ): String =
        withContext(Dispatchers.IO) {
            val out = StringBuilder()
            var refused = false
            mapped {
                client.messages().createStreaming(params(model, system, user, maxTokens)).use { response ->
                    val events = response.stream().iterator()
                    while (events.hasNext()) {
                        coroutineContext.ensureActive()
                        val event = events.next()
                        event.contentBlockDelta().flatMap { it.delta().text() }.ifPresent { d ->
                            out.append(d.text())
                            onText(d.text())
                        }
                        event.messageDelta().flatMap { it.delta().stopReason() }.ifPresent { r ->
                            if (r == StopReason.REFUSAL) refused = true
                        }
                    }
                }
            }
            if (refused) throw AiException("The AI declined this request.")
            out.toString()
        }
}
