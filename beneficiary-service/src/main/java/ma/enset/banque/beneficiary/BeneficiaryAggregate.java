package ma.enset.banque.beneficiary;

import ma.enset.banque.common.BankRuleException;
import ma.enset.banque.common.Rib;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.modelling.command.TargetAggregateIdentifier;
import org.axonframework.spring.stereotype.Aggregate;

import java.util.UUID;

import static org.axonframework.modelling.command.AggregateLifecycle.apply;

@Aggregate
public class BeneficiaryAggregate {
    @AggregateIdentifier
    private UUID id;

    protected BeneficiaryAggregate() {}

    @CommandHandler
    public BeneficiaryAggregate(RegisterBeneficiary command) {
        if (!simulateBankRibValidation(command.rib())) {
            throw new BankRuleException("INVALID_RIB", "Clé RIB invalide");
        }
        apply(new BeneficiaryRegistered(command.id(), command.lastName(), command.firstName(),
                command.rib(), command.personType()));
    }

    @EventSourcingHandler
    public void on(BeneficiaryRegistered event) {
        id = event.id();
    }

    private boolean simulateBankRibValidation(String rib) {
        return Rib.isValid(rib);
    }

    public record RegisterBeneficiary(@TargetAggregateIdentifier UUID id, String lastName,
                                      String firstName, String rib, PersonType personType) {}

    public record BeneficiaryRegistered(UUID id, String lastName, String firstName,
                                        String rib, PersonType personType) {}
}
