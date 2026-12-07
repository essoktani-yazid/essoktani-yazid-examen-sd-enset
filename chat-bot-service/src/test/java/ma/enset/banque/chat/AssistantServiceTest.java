package ma.enset.banque.chat;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.support.StaticListableBeanFactory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class AssistantServiceTest {
    private final McpBankReader bank = mock(McpBankReader.class);
    private final AssistantService chat = new AssistantService(bank,
            new StaticListableBeanFactory().getBeanProvider(ChatModel.class));

    @Test
    void selectsOnlyTheBeneficiariesTool() throws Exception {
        when(bank.beneficiaries()).thenReturn(new ObjectMapper().readTree("""
                [{"firstName":"Salma","lastName":"Amrani"}]
                """));

        var reply = chat.answer("Liste mes bénéficiaires");

        assertThat(reply.answer()).contains("1 bénéficiaire enregistré.", "Salma Amrani");
        assertThat(reply.sources()).containsExactly("list_beneficiaries");
        verify(bank, never()).transfers();
    }

    @Test
    void filtersTransferStatusesUsingReadModelValues() throws Exception {
        when(bank.transfers()).thenReturn(new ObjectMapper().readTree("""
                [{"amount":240,"status":"PENDING"},{"amount":275,"status":"EXECUTED"}]
                """));

        var reply = chat.answer("Quels sont les virements exécutés ?");

        assertThat(reply.answer()).contains("275,00 DH", "exécuté").doesNotContain("240,00");
        assertThat(reply.sources()).containsExactly("list_transfers");
    }

    @Test
    void offersHelpWithoutCallingAnUnrelatedTool() {
        var reply = chat.answer("Quel est mon numéro de téléphone ?");
        assertThat(reply.mode()).isEqualTo("HELP");
        assertThat(reply.sources()).isEmpty();
        verifyNoInteractions(bank);
    }
}
