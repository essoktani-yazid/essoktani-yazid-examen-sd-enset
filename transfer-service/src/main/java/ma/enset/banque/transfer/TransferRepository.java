package ma.enset.banque.transfer;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

interface TransferRepository extends JpaRepository<TransferView, UUID> {}
