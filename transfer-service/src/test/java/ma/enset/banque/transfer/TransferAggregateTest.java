package ma.enset.banque.transfer;

import ma.enset.banque.common.BankRuleException;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static ma.enset.banque.transfer.TransferStatus.PENDING;

class TransferAggregateTest {
    private static final String SOURCE = "123456789012345678901428";
    private final AggregateTestFixture<TransferAggregate> fixture = new AggregateTestFixture<>(TransferAggregate.class);
    private final UUID id = UUID.randomUUID();
    private final UUID beneficiaryId = UUID.randomUUID();
    private final Instant createdAt = Instant.parse("2026-12-07T09:00:00Z");
    private final Instant changedAt = createdAt.plusSeconds(60);

    @ParameterizedTest
    @CsvSource({"100.01,NORMAL", "5000.00,INSTANT"})
    void createsPendingTransferWhenAmountIsCovered(String amount, TransferType type) {
        fixture.givenNoPriorActivity().when(create(amount, SOURCE, type))
                .expectSuccessfulHandlerExecution()
                .expectEvents(created(amount, type));
    }

    @ParameterizedTest
    @ValueSource(strings = {"99.99", "100.00", "100.001", "-10.00"})
    void rejectsInvalidAmounts(String amount) {
        fixture.givenNoPriorActivity().when(create(amount, SOURCE, TransferType.NORMAL))
                .expectException(BankRuleException.class)
                .expectExceptionDetails("INVALID_AMOUNT").expectNoEvents();
    }

    @ParameterizedTest
    @CsvSource({"5000.01,123456789012345678901428", "200.00,123456789012345678901234"})
    void rejectsInsufficientFunds(String amount, String source) {
        fixture.givenNoPriorActivity().when(create(amount, source, TransferType.NORMAL))
                .expectExceptionDetails("INSUFFICIENT_BALANCE").expectNoEvents();
    }

    @Test
    void rejectsMalformedSourceRib() {
        fixture.givenNoPriorActivity().when(create("200", "123", TransferType.NORMAL))
                .expectExceptionDetails("INVALID_RIB").expectNoEvents();
    }

    @ParameterizedTest
    @EnumSource(value = TransferStatus.class, names = "PENDING", mode = EnumSource.Mode.EXCLUDE)
    void canMovePendingTransferToAnyTerminalStatus(TransferStatus terminal) {
        fixture.given(created("240.00", TransferType.NORMAL))
                .when(new TransferAggregate.ChangeStatus(id, terminal, changedAt))
                .expectEvents(new TransferAggregate.TransferStatusChanged(id, terminal, changedAt));
    }

    @ParameterizedTest
    @CsvSource({"EXECUTED,CANCELED", "REJECTED,EXECUTED", "CANCELED,PENDING", "CANCELED,CANCELED"})
    void replaysHistoryAndRejectsChangesAfterATerminalEvent(TransferStatus before, TransferStatus requested) {
        fixture.given(created("240.00", TransferType.NORMAL),
                        new TransferAggregate.TransferStatusChanged(id, before, changedAt))
                .when(new TransferAggregate.ChangeStatus(id, requested, changedAt.plusSeconds(1)))
                .expectExceptionDetails("INVALID_TRANSITION").expectNoEvents();
    }

    @Test
    void rejectsPendingToPending() {
        fixture.given(created("240.00", TransferType.NORMAL))
                .when(new TransferAggregate.ChangeStatus(id, PENDING, changedAt))
                .expectExceptionDetails("INVALID_TRANSITION").expectNoEvents();
    }

    private TransferAggregate.CreateTransfer create(String amount, String source, TransferType type) {
        return new TransferAggregate.CreateTransfer(id, beneficiaryId, source, new BigDecimal(amount),
                "Commande de test", createdAt, type);
    }

    private TransferAggregate.TransferCreated created(String amount, TransferType type) {
        return new TransferAggregate.TransferCreated(id, beneficiaryId, SOURCE, new BigDecimal(amount),
                "Commande de test", createdAt, type, PENDING);
    }
}
