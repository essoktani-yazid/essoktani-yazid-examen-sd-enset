package ma.enset.banque.chat;

import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.text.Normalizer;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
class AssistantService {
    private static final Logger LOGGER = LoggerFactory.getLogger(AssistantService.class);
    private static final int DISPLAY_LIMIT = 8;
    private static final Map<String, String> STATUSES = Map.of(
            "PENDING", "en attente", "EXECUTED", "exécuté", "REJECTED", "rejeté", "CANCELED", "annulé");

    private final McpBankReader bank;
    private final ObjectProvider<ChatModel> models;

    AssistantService(McpBankReader bank, ObjectProvider<ChatModel> models) {
        this.bank = bank;
        this.models = models;
    }

    Reply answer(String message) {
        String normalized = normalize(message);
        var topic = matchTopic(normalized);
        var model = models.getIfAvailable();
        boolean usedModel = false;
        if (topic == Topic.UNKNOWN && model != null) {
            topic = classify(model, message);
            usedModel = topic != Topic.UNKNOWN;
        }
        var sources = new ArrayList<String>();
        var sections = new ArrayList<String>();
        if (topic == Topic.BENEFICIARIES || topic == Topic.BOTH) {
            sections.add(formatBeneficiaries(bank.beneficiaries()));
            sources.add(McpBankReader.BENEFICIARIES_TOOL);
        }
        if (topic == Topic.TRANSFERS || topic == Topic.BOTH) {
            sections.add(formatTransfers(bank.transfers(), requestedStatus(normalized)));
            sources.add(McpBankReader.TRANSFERS_TOOL);
        }
        if (sources.isEmpty()) {
            return new Reply("Je peux consulter vos bénéficiaires et vos virements. "
                    + "Essayez « Liste mes bénéficiaires » ou « Quels sont les virements en attente ? ».",
                    List.of(), "HELP");
        }
        return new Reply(String.join("\n\n", sections), List.copyOf(sources), usedModel ? "OLLAMA_MCP" : "MCP");
    }

    private Topic matchTopic(String message) {
        boolean wantsBeneficiaries = message.contains("beneficiaire");
        boolean wantsTransfers = message.contains("virement");
        if (wantsBeneficiaries && wantsTransfers || message.contains("recapitulatif")) {
            return Topic.BOTH;
        }
        if (wantsBeneficiaries) {
            return Topic.BENEFICIARIES;
        }
        if (wantsTransfers) {
            return Topic.TRANSFERS;
        }
        return Topic.UNKNOWN;
    }

    private Topic classify(ChatModel model, String question) {
        try {
            var answer = ChatClient.create(model).prompt()
                    .system("""
                            Classe la demande française dans un seul des motifs suivants :
                            BENEFICIARIES pour les destinataires, TRANSFERS pour les opérations de paiement,
                            BOTH pour un récapitulatif des deux, UNKNOWN pour une autre demande ou une écriture.
                            Retourne exactement le motif, sans explication.
                            """)
                    .user(question).call().content();
            return answer == null ? Topic.UNKNOWN : Topic.valueOf(answer.strip().toUpperCase(Locale.ROOT));
        } catch (RuntimeException error) {
            LOGGER.warn("Classification indisponible ({}).", error.getClass().getSimpleName());
            return Topic.UNKNOWN;
        }
    }

    private String formatBeneficiaries(JsonNode items) {
        if (items.isEmpty()) {
            return "Aucun bénéficiaire enregistré.";
        }
        var lines = new ArrayList<String>();
        lines.add(items.size() + (items.size() == 1 ? " bénéficiaire enregistré." : " bénéficiaires enregistrés."));
        items.valueStream().limit(DISPLAY_LIMIT).forEach(person -> lines.add("• "
                + person.path("firstName").asText() + " " + person.path("lastName").asText()));
        addRemainder(lines, items.size());
        return String.join("\n", lines);
    }

    private String formatTransfers(JsonNode items, String status) {
        var rows = items.valueStream()
                .filter(item -> status.isEmpty() || item.path("status").asText().equals(status)).toList();
        if (rows.isEmpty()) {
            return "Aucun virement trouvé" + (status.isEmpty() ? "." : " pour l’état « " + STATUSES.get(status) + " ».");
        }
        var lines = new ArrayList<String>();
        lines.add(rows.size() + (rows.size() == 1 ? " virement trouvé." : " virements trouvés."));
        var numbers = NumberFormat.getNumberInstance(Locale.FRANCE);
        numbers.setMinimumFractionDigits(2);
        numbers.setMaximumFractionDigits(2);
        rows.stream().limit(DISPLAY_LIMIT).forEach(item -> lines.add("• "
                + numbers.format(item.path("amount").decimalValue()) + " DH · "
                + STATUSES.getOrDefault(item.path("status").asText(), "état inconnu")));
        addRemainder(lines, rows.size());
        return String.join("\n", lines);
    }

    private void addRemainder(List<String> lines, int count) {
        if (count > DISPLAY_LIMIT) {
            lines.add("Autres résultats : " + (count - DISPLAY_LIMIT) + ".");
        }
    }

    private String requestedStatus(String message) {
        if (message.contains("en attente") || message.contains("pending")) {
            return "PENDING";
        }
        if (message.contains("executes") || message.contains("execute") || message.contains("effectue")) {
            return "EXECUTED";
        }
        if (message.contains("refuse") || message.contains("rejete")) {
            return "REJECTED";
        }
        if (message.contains("annule") || message.contains("cancele")) {
            return "CANCELED";
        }
        return "";
    }

    private static String normalize(String text) {
        return Normalizer.normalize(text.toLowerCase(Locale.ROOT), Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
    }

    enum Topic { BENEFICIARIES, TRANSFERS, BOTH, UNKNOWN }

    public record Reply(String answer, List<String> sources, String mode) {}
}
