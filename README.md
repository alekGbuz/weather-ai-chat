# Getting Started

## Prerequisites

- Java 21+
- [Ollama](https://ollama.com) installed and running locally

## Running the Project

**1. Start Ollama and pull the required model:**

```bash
ollama pull llama3.2:3b
ollama serve
```

Ollama must be running at `http://localhost:11434` before starting the application.

**2. Run the application:**

```bash
./mvnw spring-boot:run
```

**3. Chat in the console:**

```
Chat started. Type 'exit' to quit.
> What is the weather in Madrid?
Assistant: Sunny, 25°C in Madrid.
> exit
Goodbye.
```

The application only answers weather-related questions. All other topics return a fallback message.

## Reference Documentation

* [Official Apache Maven documentation](https://maven.apache.org/guides/index.html)
* [Spring Boot Maven Plugin Reference Guide](https://docs.spring.io/spring-boot/4.1.0/maven-plugin)
* [Ollama](https://docs.spring.io/spring-ai/reference/api/chat/ollama-chat.html)

## Progress Notes

### Key Lessons

**1. Choose a capable model and enforce output format at the API level**
A model must support both tool calling and natural language generation simultaneously. For structured output, enforce `format("json")` in `OllamaChatOptions` — prompt instructions alone are not sufficient for small models to produce consistent JSON. *(Issues 1, 7)*

**2. System prompt is the sole behavioral contract**
Every constraint — topic scope, output format, tool-use rules, routing logic, what not to expose — must be explicit and non-conflicting in the system prompt. Vague or contradictory instructions produce unpredictable model behavior. *(Issues 2, 4, 6, 8)*

**3. Register only relevant tools per client; use simple return types**
Small models pick the wrong tool when given unnecessary choices — each `ChatClient` should expose only the tools it needs. Return pre-formatted `String` from tools instead of complex objects, and annotate parameters with concrete type-and-value examples. *(Issues 3, 9, 10, 12)*

**4. Inject data into context; do not rely on tool call result incorporation**
Small models hallucinate or lose multi-record tool results when asked to relay them. Retrieve data deterministically in application code and inject it via `.system()` override so the model only needs to summarize text already present in its context window. *(Issue 11)*

---

### Issues, Reasons & Fixes

**1. Empty response for weather query (`functiongemma:270m`)**
- **Reason:** `functiongemma:270m` is a function-call router only — it outputs structured JSON tool calls but produces no natural language response. Spring AI expects the model to both call a tool and generate a text reply.
- **Fix:** Switched model to `llama3.2:3b` in `application.properties`.

**2. Unrelated questions triggered weather tool calls**
- **Reason:** Small 3B models have weak tool-selection reasoning and incorrectly pattern-match (e.g., inferring a city name from a non-weather question).
- **Fix:** Added `defaultSystem` prompt in `ClientConfig` instructing the model to only use weather tools when weather is explicitly requested.

**3. `Conversion from JSON to int failed` on `getForecast`**
- **Reason:** The model passed the parameter description string `"number of days to forecast"` as the value for `days` instead of an actual integer — it confused the schema description with the argument value.
- **Fix:** Added `@ToolParam(description = "...")` annotations with explicit examples (e.g., `"e.g. 3"`) so the model schema clearly communicates the expected type and format.

**4. Assistant mentioned tool failures in responses**
- **Reason:** No instruction prevented the model from explaining its internal tool call attempts to the user.
- **Fix:** Extended `defaultSystem` prompt with: *"Never mention tools, tool calls, or tool failures in your responses. Always answer the user's actual question directly."*

**5. `MismatchedInputException: Cannot map null into boolean` on `TopicClassification`**
- **Reason:** The model returned `null` for `weatherRelated`; Jackson cannot deserialize `null` into a primitive `boolean`.
- **Fix:** Changed the record field from `boolean` to `Boolean` (boxed type) and used `Boolean.TRUE.equals(...)` in `isAboutWeather()` to safely handle `null` without NPE on unboxing.

**6. `StreamReadException: Unrecognized token 'NO'` on classifier response**
- **Reason:** The classifier system prompt instructed the model to output "YES or NO" which conflicted with `BeanOutputConverter`'s JSON format instruction — the model obeyed the system prompt and returned plain text instead of JSON.
- **Fix:** Updated the classifier system prompt to explicitly require valid JSON output aligned with the `TopicClassification` schema, removing the "YES or NO" instruction.

**7. Structured output (`WeatherResponse`) returned `null` or caused `MismatchedInputException`**
- **Reason:** Small local models (llama3.2:3b) do not reliably follow JSON schema instructions from `BeanOutputConverter` alone — they produce nested objects, wrong field names, or trailing JSON tokens.
- **Fix:** Use `OllamaChatOptions.builder().format("json").build()` via `.defaultOptions()` in `ClientConfig` to enforce JSON mode at the Ollama API level. This constrains token generation to valid JSON regardless of the prompt, making `.entity(WeatherResponse.class)` reliable.

**8. History questions returned FALLBACK**
- **Reason:** Binary `weatherRelated: boolean` classifier blocked "what cities did I ask?" as off-topic.
- **Fix:** Extended `TopicClassification` to a 3-way `Topic` enum (WEATHER / WEATHER_HISTORY / OTHER) and updated the `classifierClient` system prompt to route accordingly.

**9. `historyClient` called `getForecast` instead of `getPreviousWeatherData`**
- **Reason:** All `WeatherTools` methods (`getCurrentWeather`, `getForecast`, `getPreviousWeatherData`) were registered on `historyClient`; llama3.2:3b picked the wrong one.
- **Fix:** Moved `getPreviousWeatherData` to a dedicated `HistoryTools` component registered only on `historyClient`, so the model has no ambiguous choices.

**10. LLM ignored `List<WeatherResponse>` tool result and hallucinated "no data"**
- **Reason:** Returning a complex JSON array from a tool requires the model to parse and relay structured data — too unreliable for a 3B model.
- **Fix:** Changed `getPreviousWeatherData` return type to `String` with pre-formatted plain-text output so the model only needs to relay text.

**11. LLM still reported only one city when two were stored**
- **Reason:** Even with a formatted string, llama3.2:3b did not reliably incorporate multi-record tool call results into its response.
- **Fix:** Retrieve history directly in `ChatService` and inject it into the `historyClient` prompt via `.system()` override — the LLM summarizes data already in its context window instead of relying on tool call results.

**12. City name missing from stored `WeatherResponse`**
- **Reason:** `WeatherResponse` had no `city` field, so tool-call context (city passed to `getForecast`) was lost before JSON serialization.
- **Fix:** Added `city` to `WeatherResponse` and updated the `weatherClient` system prompt example JSON to include `"city"` so the model always populates it.

