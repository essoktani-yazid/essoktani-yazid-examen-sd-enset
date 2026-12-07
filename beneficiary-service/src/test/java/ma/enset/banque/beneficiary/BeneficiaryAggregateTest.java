package ma.enset.banque.beneficiary;

import ma.enset.banque.common.BankRuleException;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.UUID;

class BeneficiaryAggregateTest {
    private final AggregateTestFixture<BeneficiaryAggregate> fixture =
            new AggregateTestFixture<>(BeneficiaryAggregate.class);
    private final UUID id = UUID.randomUUID();

    @Test
    void registersAnIndividualWithAValidRib() {
        String rib = "123456789012345678901234";
        fixture.givenNoPriorActivity()
                .when(new BeneficiaryAggregate.RegisterBeneficiary(id, "Amrani", "Salma", rib, PersonType.INDIVIDUAL))
                .expectSuccessfulHandlerExecution()
                .expectEvents(new BeneficiaryAggregate.BeneficiaryRegistered(id, "Amrani", "Salma", rib, PersonType.INDIVIDUAL));
    }

    @Test
    void registersALegalEntity() {
        String rib = "123456789012345678901331";
        fixture.givenNoPriorActivity()
                .when(new BeneficiaryAggregate.RegisterBeneficiary(id, "Atlas", "Studio", rib, PersonType.LEGAL_ENTITY))
                .expectSuccessfulHandlerExecution()
                .expectEvents(new BeneficiaryAggregate.BeneficiaryRegistered(id, "Atlas", "Studio", rib, PersonType.LEGAL_ENTITY));
    }

    @ParameterizedTest
    @ValueSource(strings = {"123", "123456789012345678901235", "ABCDEFGHIJ12345678901234", "000000000000000000000000"})
    void rejectsInvalidRibsWithoutPersistingAnEvent(String rib) {
        fixture.givenNoPriorActivity()
                .when(new BeneficiaryAggregate.RegisterBeneficiary(id, "Amrani", "Salma", rib, PersonType.INDIVIDUAL))
                .expectException(BankRuleException.class)
                .expectNoEvents();
    }
}
