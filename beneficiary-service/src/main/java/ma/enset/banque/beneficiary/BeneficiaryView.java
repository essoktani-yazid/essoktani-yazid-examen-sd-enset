package ma.enset.banque.beneficiary;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "beneficiaries")
public class BeneficiaryView {
    @Id
    private UUID id;
    @Column(nullable = false, length = 80)
    private String lastName;
    @Column(nullable = false, length = 80)
    private String firstName;
    @Column(nullable = false, length = 24)
    private String rib;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PersonType personType;

    protected BeneficiaryView() {}

    public BeneficiaryView(BeneficiaryAggregate.BeneficiaryRegistered event) {
        id = event.id();
        lastName = event.lastName();
        firstName = event.firstName();
        rib = event.rib();
        personType = event.personType();
    }

    public UUID getId() { return id; }
    public String getLastName() { return lastName; }
    public String getFirstName() { return firstName; }
    public String getRib() { return rib; }
    public PersonType getPersonType() { return personType; }
}
