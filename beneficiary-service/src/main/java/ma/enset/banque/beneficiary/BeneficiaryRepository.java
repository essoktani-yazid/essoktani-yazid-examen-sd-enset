package ma.enset.banque.beneficiary;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

interface BeneficiaryRepository extends JpaRepository<BeneficiaryView, UUID> {}
