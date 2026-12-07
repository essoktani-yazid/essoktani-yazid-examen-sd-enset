package ma.enset.banque.transfer;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "transfers")
public class TransferView {
    @Id
    private UUID id;
    @Column(nullable = false)
    private UUID beneficiaryId;
    @Column(nullable = false, length = 24)
    private String sourceRib;
    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal amount;
    @Column(nullable = false, length = 240)
    private String description;
    @Column(nullable = false)
    private Instant date;
    @Column(nullable = false)
    private Instant updatedAt;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TransferType type;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TransferStatus status;

    protected TransferView() {}

    public TransferView(TransferAggregate.TransferCreated event) {
        id = event.id();
        beneficiaryId = event.beneficiaryId();
        sourceRib = event.sourceRib();
        amount = event.amount();
        description = event.description();
        date = event.date();
        updatedAt = event.date();
        type = event.type();
        status = event.status();
    }

    void apply(TransferAggregate.TransferStatusChanged event) {
        status = event.status();
        updatedAt = event.changedAt();
    }

    public UUID getId() { return id; }
    public UUID getBeneficiaryId() { return beneficiaryId; }
    public String getSourceRib() { return sourceRib; }
    public BigDecimal getAmount() { return amount; }
    public String getDescription() { return description; }
    public Instant getDate() { return date; }
    public Instant getUpdatedAt() { return updatedAt; }
    public TransferType getType() { return type; }
    public TransferStatus getStatus() { return status; }
}
