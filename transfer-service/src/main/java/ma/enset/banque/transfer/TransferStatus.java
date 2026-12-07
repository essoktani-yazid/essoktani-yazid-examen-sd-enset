package ma.enset.banque.transfer;

public enum TransferStatus {
    PENDING,
    EXECUTED,
    REJECTED,
    CANCELED;

    public boolean canTransitionTo(TransferStatus target) {
        return this == PENDING && (target == EXECUTED || target == REJECTED || target == CANCELED);
    }
}
