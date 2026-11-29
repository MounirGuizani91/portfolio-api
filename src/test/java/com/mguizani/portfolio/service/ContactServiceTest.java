package com.mguizani.portfolio.service;

import com.mguizani.portfolio.domain.ContactMessage;
import com.mguizani.portfolio.repository.MessageRepository;
import com.mguizani.portfolio.web.dto.ContactRequest;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ContactServiceTest {

    private final MessageRepository repository = mock(MessageRepository.class);
    private final ContactService service = new ContactService(repository);

    private static ContactRequest request(String honeypot) {
        return new ContactRequest(" Alice ", "alice@example.com", "Mission", "Bonjour, parlons d'une mission.", honeypot);
    }

    @Test
    void enregistreUnMessageValide() {
        when(repository.incrementDailyQuota(anyString(), anyString())).thenReturn(1L);

        assertThat(service.receive(request(null), "1.2.3.4")).isEqualTo(ContactService.Outcome.ACCEPTED);

        ArgumentCaptor<ContactMessage> saved = ArgumentCaptor.forClass(ContactMessage.class);
        verify(repository).save(saved.capture());
        assertThat(saved.getValue().name()).isEqualTo("Alice");
        assertThat(saved.getValue().status()).isEqualTo(ContactMessage.Status.NEW);
    }

    @Test
    void ignoreLesRobotsSansRienEnregistrer() {
        assertThat(service.receive(request("http://spam.example"), "1.2.3.4"))
                .isEqualTo(ContactService.Outcome.IGNORED);
        verify(repository, never()).save(any());
    }

    @Test
    void bloqueAuDelaDuQuotaJournalier() {
        when(repository.incrementDailyQuota(anyString(), anyString()))
                .thenReturn((long) ContactService.MAX_PER_IP_PER_DAY + 1);

        assertThat(service.receive(request(null), "1.2.3.4")).isEqualTo(ContactService.Outcome.RATE_LIMITED);
        verify(repository, never()).save(any());
    }

    @Test
    void neStockeJamaisLIpEnClair() {
        assertThat(ContactService.hash("1.2.3.4")).doesNotContain("1.2.3.4").hasSize(24);
    }
}
