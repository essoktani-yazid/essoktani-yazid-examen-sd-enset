package ma.enset.banque.beneficiary;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import ma.enset.banque.common.CommandReceipt;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/api/beneficiaries")
public class BeneficiaryController {
    private final CommandGateway commands;
    private final BeneficiaryProjection projection;

    public BeneficiaryController(CommandGateway commands, BeneficiaryProjection projection) {
        this.commands = commands;
        this.projection = projection;
    }

    @PostMapping
    public CompletableFuture<ResponseEntity<CommandReceipt>> register(@Valid @RequestBody RegisterRequest request) {
        UUID id = UUID.randomUUID();
        var command = new BeneficiaryAggregate.RegisterBeneficiary(id, request.lastName().strip(),
                request.firstName().strip(), request.rib().strip(), request.personType());
        return commands.send(command).thenApply(result -> ResponseEntity.accepted()
                .location(URI.create("/api/beneficiaries/" + id)).body(new CommandReceipt(id)));
    }

    @GetMapping
    public List<BeneficiaryView> list() {
        return projection.list();
    }

    @GetMapping("/{id}")
    public ResponseEntity<BeneficiaryView> get(@PathVariable UUID id) {
        return ResponseEntity.of(projection.get(id));
    }

    public record RegisterRequest(@NotBlank @Size(max = 80) String lastName,
                                  @NotBlank @Size(max = 80) String firstName,
                                  @NotBlank @Size(max = 32) String rib,
                                  @NotNull PersonType personType) {}
}
