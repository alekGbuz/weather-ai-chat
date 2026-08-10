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

