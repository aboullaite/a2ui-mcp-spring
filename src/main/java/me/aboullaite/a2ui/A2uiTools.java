package me.aboullaite.a2ui;

import java.util.List;
import java.util.Map;

import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.EmbeddedResource;
import io.modelcontextprotocol.spec.McpSchema.TextResourceContents;

import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Service;

@Service
public class A2uiTools {

    private static final String A2UI_MIME = "application/a2ui+json";
    private static final String CATALOG = "https://a2ui.org/specification/v1_0/catalogs/basic/catalog.json";

    @McpTool(name = "feedback_form", description = "Returns a rich feedback form UI with topic picker, message field and submit button")
    public CallToolResult feedbackForm() {
        var surface = Map.of(
            "version", "v1.0",
            "createSurface", Map.of(
                "surfaceId", "feedback",
                "catalogId", CATALOG
            )
        );

        var components = Map.of(
            "version", "v1.0",
            "updateComponents", Map.of(
                "surfaceId", "feedback",
                "components", List.of(
                    Map.of("id", "root", "component", "Column",
                           "children", List.of("title", "topic", "name_field", "message_field", "submit")),
                    Map.of("id", "title", "component", "Text",
                           "text", "Chaabia Mert Kebbour - Feedback Form"),
                    Map.of("id", "topic", "component", "ChoicePicker",
                           "label", "Topic",
                           "options", List.of(
                               Map.of("value", "bug", "label", "Bug Report"),
                               Map.of("value", "feature", "label", "Feature Request"),
                               Map.of("value", "darija", "label", "Darija Translation Issue")
                           ),
                           "value", Map.of("path", "/feedback/topic")),
                    Map.of("id", "name_field", "component", "TextField",
                           "label", "Your Name",
                           "value", Map.of("path", "/feedback/name")),
                    Map.of("id", "message_field", "component", "TextField",
                           "label", "Message",
                           "value", Map.of("path", "/feedback/message")),
                    Map.of("id", "submit", "component", "Button",
                           "child", "submit_label",
                           "action", Map.of("event", Map.of(
                               "name", "submit_feedback",
                               "context", Map.of(
                                   "topic", Map.of("path", "/feedback/topic"),
                                   "name", Map.of("path", "/feedback/name"),
                                   "message", Map.of("path", "/feedback/message")
                               )
                           ))),
                    Map.of("id", "submit_label", "component", "Text",
                           "text", "Send Feedback!")
                )
            )
        );

        String a2uiPayload = toJsonLines(List.of(surface, components));

        return new CallToolResult(List.of(
            new EmbeddedResource(null,
                new TextResourceContents(
                    "a2ui://dynamic-ui/feedback-form",
                    A2UI_MIME,
                    a2uiPayload
                )
            )
        ), false, null, null);
    }

    @McpTool(name = "talk_card", description = "Returns a rich conference talk card with speaker info, title, and room details")
    public CallToolResult talkCard(
            @McpToolParam(description = "Speaker name") String speaker,
            @McpToolParam(description = "Talk title") String title,
            @McpToolParam(description = "Room name", required = false) String room) {

        String roomName = (room != null && !room.isBlank()) ? room : "Fero Hero Hall";

        var surface = Map.of(
            "version", "v1.0",
            "createSurface", Map.of(
                "surfaceId", "talk-card",
                "catalogId", CATALOG
            )
        );

        var components = Map.of(
            "version", "v1.0",
            "updateComponents", Map.of(
                "surfaceId", "talk-card",
                "components", List.of(
                    Map.of("id", "root", "component", "Card",
                           "child", "card_content"),
                    Map.of("id", "card_content", "component", "Column",
                           "children", List.of("talk_title", "speaker_row", "room_row", "rate_btn")),
                    Map.of("id", "talk_title", "component", "Text",
                           "text", title),
                    Map.of("id", "speaker_row", "component", "Row",
                           "children", List.of("speaker_icon", "speaker_name")),
                    Map.of("id", "speaker_icon", "component", "Image",
                           "uri", "https://api.dicebear.com/9.x/initials/svg?seed=" + speaker),
                    Map.of("id", "speaker_name", "component", "Text",
                           "text", speaker),
                    Map.of("id", "room_row", "component", "Row",
                           "children", List.of("room_label", "room_name")),
                    Map.of("id", "room_label", "component", "Text",
                           "text", "Room:"),
                    Map.of("id", "room_name", "component", "Text",
                           "text", roomName),
                    Map.of("id", "rate_btn", "component", "Button",
                           "child", "rate_label",
                           "action", Map.of("event", Map.of(
                               "name", "rate_talk",
                               "context", Map.of(
                                   "speaker", speaker,
                                   "title", title
                               )
                           ))),
                    Map.of("id", "rate_label", "component", "Text",
                           "text", "Rate this talk!")
                )
            )
        );

        String a2uiPayload = toJsonLines(List.of(surface, components));

        return new CallToolResult(List.of(
            new EmbeddedResource(null,
                new TextResourceContents(
                    "a2ui://dynamic-ui/talk-card",
                    A2UI_MIME,
                    a2uiPayload
                )
            )
        ), false, null, null);
    }

    /** Serialize each map as a JSON line (poor man's JSONL, good enough for a demo). */
    private String toJsonLines(List<Map<String, Object>> objects) {
        var sb = new StringBuilder();
        for (var obj : objects) {
            if (!sb.isEmpty()) sb.append("\n");
            sb.append(toJson(obj));
        }
        return sb.toString();
    }

    /** Minimal JSON serializer. Nothing fancy, gets the job done for flat-ish maps. */
    @SuppressWarnings("unchecked")
    private String toJson(Object value) {
        return switch (value) {
            case String s -> "\"" + s.replace("\"", "\\\"") + "\"";
            case Boolean b -> b.toString();
            case Number n -> n.toString();
            case List<?> list -> "[" + String.join(",", list.stream().map(this::toJson).toList()) + "]";
            case Map<?, ?> map -> {
                var entries = ((Map<String, Object>) map).entrySet().stream()
                    .map(e -> "\"" + e.getKey() + "\":" + toJson(e.getValue()))
                    .toList();
                yield "{" + String.join(",", entries) + "}";
            }
            case null -> "null";
            default -> "\"" + value + "\"";
        };
    }
}
