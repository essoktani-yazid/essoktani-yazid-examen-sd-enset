package ma.enset.banque.transfer;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import ma.enset.banque.common.CommandReceipt;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/api/transfers")
public class TransferController {
    private final CommandGateway commands;
    private final TransferProjection projection;
    private final BeneficiaryDirectory beneficiaries;

    TransferController(CommandGateway commands, TransferProjection projection, BeneficiaryDirectory beneficiaries) {
        this.commands = commands;
        this.projection = projection;
        this.beneficiaries = beneficiaries;
    }

    @PostMapping
    public CompletableFuture<ResponseEntity<CommandReceipt>> create(@Valid @RequestBody CreateRequest request) {
        beneficiaries.requireBeneficiary(request.beneficiaryId());

        UUID id = UUID.randomUUID();
        var command = new TransferAggregate.CreateTransfer(id, request.beneficiaryId(), request.sourceRib().strip(),
                request.amount(), request.description().strip(), Instant.now(), request.type());
        return commands.send(command).thenApply(result -> accepted(id));
    }

    @PatchMapping("/{id}/status")
    public CompletableFuture<ResponseEntity<CommandReceipt>> changeStatus(
            @PathVariable UUID id, @Valid @RequestBody StatusRequest request) {
        projection.get(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Virement introuvable."));
        var command = new TransferAggregate.ChangeStatus(id, request.status(), Instant.now());
        return commands.send(command).thenApply(result -> accepted(id));
    }

    @GetMapping
    public List<TransferView> list() {
        return projection.list();
    }

    @GetMapping("/{id}")
    public ResponseEntity<TransferView> get(@PathVariable UUID id) {
        return ResponseEntity.of(projection.get(id));
    }

    private ResponseEntity<CommandReceipt> accepted(UUID id) {
        return ResponseEntity.accepted().location(URI.create("/api/transfers/" + id)).body(new CommandReceipt(id));
    }

    public record CreateRequest(@NotNull UUID beneficiaryId,
                                @NotBlank @Size(max = 32) String sourceRib,
                                @NotNull @Digits(integer = 12, fraction = 2) BigDecimal amount,
                                @NotBlank @Size(max = 240) String description,
                                @NotNull TransferType type) {}

    public record StatusRequest(@NotNull TransferStatus status) {}
}
