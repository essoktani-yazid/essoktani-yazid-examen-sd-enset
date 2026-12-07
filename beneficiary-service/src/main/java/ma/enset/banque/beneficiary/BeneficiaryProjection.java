package ma.enset.banque.beneficiary;

import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.eventhandling.ResetHandler;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@ProcessingGroup("beneficiary-projection")
public class BeneficiaryProjection {
    private final BeneficiaryRepository repository;

    BeneficiaryProjection(BeneficiaryRepository repository) {
        this.repository = repository;
    }

    @EventHandler
    public void on(BeneficiaryAggregate.BeneficiaryRegistered event) {
        repository.save(new BeneficiaryView(event));
    }

    @ResetHandler
    public void reset() {
        repository.deleteAllInBatch();
    }

    public List<BeneficiaryView> list() {
        return repository.findAll(Sort.by("lastName", "firstName", "id"));
    }

    public Optional<BeneficiaryView> get(UUID id) {
        return repository.findById(id);
    }
}
