package ma.enset.banque.transfer;

import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.eventhandling.ResetHandler;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@ProcessingGroup("transfer-projection")
public class TransferProjection {
    private final TransferRepository repository;

    TransferProjection(TransferRepository repository) {
        this.repository = repository;
    }

    @EventHandler
    public void on(TransferAggregate.TransferCreated event) {
        if (!repository.existsById(event.id())) {
            repository.save(new TransferView(event));
        }
    }

    @EventHandler
    @Transactional
    public void on(TransferAggregate.TransferStatusChanged event) {
        repository.findById(event.id()).orElseThrow().apply(event);
    }

    @ResetHandler
    public void reset() {
        repository.deleteAllInBatch();
    }

    public List<TransferView> list() {
        return repository.findAll(Sort.by(Sort.Order.desc("date"), Sort.Order.asc("id")));
    }

    public Optional<TransferView> get(UUID id) {
        return repository.findById(id);
    }
}
