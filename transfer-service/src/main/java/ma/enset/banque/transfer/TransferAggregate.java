package ma.enset.banque.transfer;

import ma.enset.banque.common.BankRuleException;
import ma.enset.banque.common.Rib;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.modelling.command.TargetAggregateIdentifier;
import org.axonframework.spring.stereotype.Aggregate;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.axonframework.modelling.command.AggregateLifecycle.apply;

@Aggregate
public class TransferAggregate {
    private static final BigDecimal MINIMUM_AMOUNT = new BigDecimal("100.00");
    private static final BigDecimal MAXIMUM_AMOUNT = new BigDecimal("999999999999.99");
    private static final String DEMO_SOURCE = "123456789012345678901428";
    private static final BigDecimal DEMO_BALANCE = new BigDecimal("5000.00");

    @AggregateIdentifier
    private UUID id;
    private TransferStatus status;

    protected TransferAggregate() {}

    @CommandHandler
    public TransferAggregate(CreateTransfer command) {
        BigDecimal amount = command.amount();
        if (amount == null || amount.compareTo(MINIMUM_AMOUNT) <= 0
                || amount.compareTo(MAXIMUM_AMOUNT) > 0 || amount.stripTrailingZeros().scale() > 2) {
            throw new BankRuleException("INVALID_AMOUNT", "Montant hors des limites autorisées");
        }
        if (!Rib.isValid(command.sourceRib())) {
            throw new BankRuleException("INVALID_RIB", "RIB du compte débité invalide");
        }
        if (simulateAvailableBalance(command.sourceRib()).compareTo(amount) < 0) {
            throw new BankRuleException("INSUFFICIENT_BALANCE", "Solde insuffisant");
        }

        apply(new TransferCreated(command.id(), command.beneficiaryId(), command.sourceRib(), amount.setScale(2),
                command.description(), command.date(), command.type(), TransferStatus.PENDING));
    }

    @CommandHandler
    public void changeStatus(ChangeStatus command) {
        if (!status.canTransitionTo(command.status())) {
            throw new BankRuleException("INVALID_TRANSITION", "Transition d’état interdite");
        }
        apply(new TransferStatusChanged(id, command.status(), command.changedAt()));
    }

    @EventSourcingHandler
    public void on(TransferCreated event) {
        id = event.id();
        status = event.status();
    }

    @EventSourcingHandler
    public void on(TransferStatusChanged event) {
        status = event.status();
    }

    private BigDecimal simulateAvailableBalance(String sourceRib) {
        return DEMO_SOURCE.equals(sourceRib) ? DEMO_BALANCE : BigDecimal.ZERO;
    }

    public record CreateTransfer(@TargetAggregateIdentifier UUID id, UUID beneficiaryId, String sourceRib,
                                 BigDecimal amount, String description, Instant date, TransferType type) {}

    public record ChangeStatus(@TargetAggregateIdentifier UUID id, TransferStatus status, Instant changedAt) {}

    public record TransferCreated(UUID id, UUID beneficiaryId, String sourceRib, BigDecimal amount,
                                  String description, Instant date, TransferType type, TransferStatus status) {}

    public record TransferStatusChanged(UUID id, TransferStatus status, Instant changedAt) {}
}
