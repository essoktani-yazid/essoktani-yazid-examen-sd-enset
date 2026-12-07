package ma.enset.banque.transfer;

import org.springaicommunity.mcp.annotation.McpTool;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Component
public class TransferTools {
    private final TransferProjection projection;

    TransferTools(TransferProjection projection) {
        this.projection = projection;
    }

    @McpTool(name = "list_transfers", description = "Liste les virements et leurs états, sans RIB ni motif.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false,
                    idempotentHint = true, openWorldHint = false), generateOutputSchema = true)
    public Result list() {
        return new Result(projection.list().stream().map(item -> new TransferSummary(item.getId(), item.getBeneficiaryId(),
                item.getAmount(), item.getDate(), item.getType(), item.getStatus())).toList());
    }

    public record Result(List<TransferSummary> items) {}

    public record TransferSummary(UUID id, UUID beneficiaryId, BigDecimal amount, Instant date,
                                  TransferType type, TransferStatus status) {}
}
