package ma.enset.banque.chat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpSchema;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.time.Duration;
import java.util.Map;

@Component
class McpBankReader {
    static final String BENEFICIARIES_TOOL = "list_beneficiaries";
    static final String TRANSFERS_TOOL = "list_transfers";

    private final String beneficiaryUrl;
    private final String transferUrl;
    private final ObjectMapper mapper;

    McpBankReader(@Value("${assistant.mcp.beneficiary-url}") String beneficiaryUrl,
                  @Value("${assistant.mcp.transfer-url}") String transferUrl, ObjectMapper mapper) {
        this.beneficiaryUrl = beneficiaryUrl;
        this.transferUrl = transferUrl;
        this.mapper = mapper;
    }

    JsonNode beneficiaries() {
        return call(beneficiaryUrl, BENEFICIARIES_TOOL);
    }

    JsonNode transfers() {
        return call(transferUrl, TRANSFERS_TOOL);
    }

    private JsonNode call(String url, String tool) {
        var transport = HttpClientStreamableHttpTransport.builder(url)
                .endpoint("/mcp")
                .connectTimeout(Duration.ofSeconds(3))
                .build();
        try (var client = McpClient.sync(transport).requestTimeout(Duration.ofSeconds(6))
                .initializationTimeout(Duration.ofSeconds(6)).build()) {
            client.initialize();
            var result = client.callTool(new McpSchema.CallToolRequest(tool, Map.of()));
            if (Boolean.TRUE.equals(result.isError())) {
                throw new IOException("L’outil MCP a renvoyé une erreur.");
            }
            JsonNode payload = readPayload(result);
            JsonNode items = payload.path("items");
            if (!items.isArray()) {
                throw new IOException("La réponse de l’outil ne contient pas de liste.");
            }
            return items;
        } catch (IOException | RuntimeException error) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "La source MCP " + tool + " est indisponible.", error);
        }
    }

    private JsonNode readPayload(McpSchema.CallToolResult result) throws IOException {
        if (result.structuredContent() != null) {
            return mapper.valueToTree(result.structuredContent());
        }
        for (var content : result.content()) {
            if (content instanceof McpSchema.TextContent text) {
                return mapper.readTree(text.text());
            }
        }
        throw new IOException("La réponse de l’outil est vide.");
    }
}
