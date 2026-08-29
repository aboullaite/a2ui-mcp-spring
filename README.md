# A2UI over MCP — Spring Boot Demo

A Spring Boot MCP server that returns [A2UI](https://a2ui.org/) (Agent-Driven Interfaces) payloads from its tools. Agents describe rich UIs as declarative JSON — the client renders them natively.

## Stack

- **Java 27** (EA/RC)
- **Spring Boot 4.1.1**
- **Spring AI 2.0.0** (`@McpTool` annotations)
- **A2UI v1.0** (basic catalog)

## Tools

| Tool | Description |
|------|-------------|
| `feedback_form` | Returns an A2UI form with ChoicePicker, TextFields, and a submit Button |
| `talk_card` | Returns a rich conference talk Card with speaker info and room details |

## Run

```bash
sdk use java 27.ea.33-open   # or set JAVA_HOME
./mvnw spring-boot:run
```

Open [http://localhost:8080](http://localhost:8080) — the test page shows a two-panel view:
- **Left**: MCP tool call JSON, response with `EmbeddedResource`, and parsed A2UI payload
- **Right**: The A2UI components rendered as native HTML

## How it works

A2UI messages are modeled as Java records and serialized with Jackson:

```java
record A2uiSurface(String version, CreateSurface createSurface) {
    record CreateSurface(String surfaceId, String catalogId) {}
    static A2uiSurface of(String surfaceId) {
        return new A2uiSurface(A2UI_VERSION, new CreateSurface(surfaceId, CATALOG));
    }
}
```

MCP tools return `CallToolResult` with an `EmbeddedResource` containing `application/a2ui+json`:

```java
@McpTool(name = "feedback_form", description = "Returns a rich feedback form UI")
public CallToolResult feedbackForm() {
    var components = List.of(
        Map.of("id", "root", "component", "Column", "children", List.of("title", "submit")),
        Map.of("id", "title", "component", "Text", "text", "Feedback Form"),
        // ... more components
    );
    return a2uiResult("feedback", "a2ui://dynamic-ui/feedback-form", components);
}
```

The `a2uiResult` helper builds the JSONL payload (createSurface + updateComponents) and wraps it in an `EmbeddedResource`:

```java
String payload = MAPPER.writeValueAsString(A2uiSurface.of(surfaceId))
    + "\n" + MAPPER.writeValueAsString(A2uiUpdate.of(surfaceId, components));
return new CallToolResult(List.of(
    EmbeddedResource.builder(
        new TextResourceContents(uri, A2UI_MIME, payload)).build()),
    false, null, null);
```

## Blog post

This demo accompanies the blog post: [A2UI & MCP: agents that send UIs, not just text!](https://aboullaite.me/a2ui-spring-boot-mcp/)

## License

MIT
