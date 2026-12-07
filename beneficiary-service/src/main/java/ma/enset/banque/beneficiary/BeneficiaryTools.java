package ma.enset.banque.beneficiary;

import org.springaicommunity.mcp.annotation.McpTool;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
public class BeneficiaryTools {
    private final BeneficiaryProjection projection;

    BeneficiaryTools(BeneficiaryProjection projection) {
        this.projection = projection;
    }

    @McpTool(name = "list_beneficiaries", description = "Liste les bénéficiaires enregistrés sans exposer leur RIB.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false,
                    idempotentHint = true, openWorldHint = false), generateOutputSchema = true)
    public Result list() {
        return new Result(projection.list().stream().map(person -> new BeneficiarySummary(
                person.getId(), person.getFirstName(), person.getLastName(), person.getPersonType())).toList());
    }

    public record Result(List<BeneficiarySummary> items) {}

    public record BeneficiarySummary(UUID id, String firstName, String lastName, PersonType personType) {}
}
