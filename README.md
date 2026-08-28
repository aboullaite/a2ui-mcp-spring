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

MCP tools return `CallToolResult` with an `EmbeddedResource` containing `application/a2ui+json`:

```java
@McpTool(name = "feedback_form", description = "Returns a rich feedback form UI")
public CallToolResult feedbackForm() {
    // Build A2UI JSON (createSurface + updateComponents)
    return new CallToolResult(List.of(
        new EmbeddedResource(null,
            new TextResourceContents("a2ui://dynamic-ui/feedback-form",
                "application/a2ui+json", a2uiPayload))),
        false, null, null);
}
```

The client receives A2UI JSONL describing the component tree and renders it natively.

## Blog post

This demo accompanies the blog post: [A2UI & Spring Boot MCP: agents that send UIs, not just text!](https://aboullaite.me/)

## License

MIT
