package me.aboullaite.a2ui;

import java.util.List;
import java.util.Map;

import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.EmbeddedResource;
import io.modelcontextprotocol.spec.McpSchema.TextResourceContents;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Service;

@Service
public class A2uiTools {

    private static final String A2UI_VERSION = "v1.0";
    private static final String A2UI_MIME = "application/a2ui+json";
    private static final String CATALOG = "https://a2ui.org/specification/v1_0/catalogs/basic/catalog.json";
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static final Map<String, String> SPEAKER_IMAGES = Map.of(
        "Kebbour", "https://scontent-arn2-1.xx.fbcdn.net/v/t39.30808-6/295496189_351886903811767_8267521538592500253_n.jpg?stp=dst-jpg_tt6&_nc_cat=104&ccb=1-7&_nc_sid=6ee11a&_nc_ohc=NOY7F512oiAQ7kNvwHF61Kl&_nc_zt=23&_nc_ht=scontent-arn2-1.xx&oh=00_AQL_BrRR6S82B_KdHcuvxpVRqkB52WaXc0nGiN6oJXE6kw&oe=6A989073",
        "Chaabia", "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcShW2FTgqtb0UqLy844FrxhPIthitGHkHiQcfadEkfPjHx506d9vTEFKGZ5&s=10"
    );

    // ---- A2UI v1.0 message records ----

    record A2uiSurface(String version, CreateSurface createSurface) {
        record CreateSurface(String surfaceId, String catalogId) {}
        static A2uiSurface of(String surfaceId) {
            return new A2uiSurface(A2UI_VERSION, new CreateSurface(surfaceId, CATALOG));
        }
    }

    record A2uiUpdate(String version, UpdateComponents updateComponents) {
        record UpdateComponents(String surfaceId, List<Map<String, Object>> components) {}
        static A2uiUpdate of(String surfaceId, List<Map<String, Object>> components) {
            return new A2uiUpdate(A2UI_VERSION, new UpdateComponents(surfaceId, components));
        }
    }

    // ---- Tools ----

    @McpTool(name = "feedback_form", description = "Returns a rich feedback form UI with topic picker, message field and submit button")
    public CallToolResult feedbackForm() {
        var components = List.<Map<String, Object>>of(
            Map.of("id", "root", "component", "Column",
                   "children", List.of("title", "topic", "name_field", "message_field", "submit")),
            Map.of("id", "title", "component", "Text",
                   "text", "Chaabia Mert Kebbour - Feedback Form"),
            Map.of("id", "topic", "component", "ChoicePicker",
                   "label", "Topic",
                   "options", List.of(
                       Map.of("value", "bug", "label", "Bug Report"),
                       Map.of("value", "feature", "label", "Feature Request"),
                       Map.of("value", "darija", "label", "Darija Translation Issue")),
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
                           "message", Map.of("path", "/feedback/message"))))),
            Map.of("id", "submit_label", "component", "Text",
                   "text", "Send Feedback!"));

        return a2uiResult("feedback", "a2ui://dynamic-ui/feedback-form", components);
    }

    @McpTool(name = "talk_card", description = "Returns a rich conference talk card with speaker info, title, and room details")
    public CallToolResult talkCard(
            @McpToolParam(description = "Speaker name") String speaker,
            @McpToolParam(description = "Talk title") String title,
            @McpToolParam(description = "Room name", required = false) String room) {

        String roomName = (room != null && !room.isBlank()) ? room : "Fero Hero Hall";

        var components = List.<Map<String, Object>>of(
            Map.of("id", "root", "component", "Card",
                   "child", "card_content"),
            Map.of("id", "card_content", "component", "Column",
                   "children", List.of("talk_title", "speaker_row", "room_row", "rate_btn")),
            Map.of("id", "talk_title", "component", "Text",
                   "text", title),
            Map.of("id", "speaker_row", "component", "Row",
                   "children", List.of("speaker_icon", "speaker_name")),
            Map.of("id", "speaker_icon", "component", "Image",
                   "uri", SPEAKER_IMAGES.getOrDefault(speaker, "https://api.dicebear.com/9.x/initials/svg?seed=" + speaker)),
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
                       "context", Map.of("speaker", speaker, "title", title)))),
            Map.of("id", "rate_label", "component", "Text",
                   "text", "Rate this talk!"));

        return a2uiResult("talk-card", "a2ui://dynamic-ui/talk-card", components);
    }

    // ---- Helpers ----

    private CallToolResult a2uiResult(String surfaceId, String uri, List<Map<String, Object>> components) {
        try {
            String payload = MAPPER.writeValueAsString(A2uiSurface.of(surfaceId))
                + "\n" + MAPPER.writeValueAsString(A2uiUpdate.of(surfaceId, components));
            return new CallToolResult(List.of(
                EmbeddedResource.builder(
                    new TextResourceContents(uri, A2UI_MIME, payload)).build()),
                false, null, null);
        } catch (JacksonException e) {
            throw new RuntimeException("Failed to serialize A2UI payload", e);
        }
    }
}
