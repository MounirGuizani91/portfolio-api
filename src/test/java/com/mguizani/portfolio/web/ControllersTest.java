package com.mguizani.portfolio.web;

import com.mguizani.portfolio.config.AwsConfig.AdminKey;
import com.mguizani.portfolio.domain.Mission;
import com.mguizani.portfolio.service.ContactService;
import com.mguizani.portfolio.service.PortfolioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.net.URI;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {PublicController.class, AdminController.class})
@Import(ControllersTest.Keys.class) // AdminKeyFilter est un Filter : inclus automatiquement par @WebMvcTest
class ControllersTest {

    @TestConfiguration
    static class Keys {
        @Bean
        AdminKey adminKey() {
            return new AdminKey("test-key");
        }
    }

    @Autowired
    MockMvc mvc;

    @MockitoBean
    PortfolioService portfolio;

    @MockitoBean
    ContactService contact;

    private static Mission mission(String slug) {
        return new Mission(slug, "Client", "Banque", "Lead dev", "2024-03", null, "Résumé",
                null, List.of(), List.of(), List.of("java"), List.of(), List.of(), true);
    }

    @Test
    void listeLesMissionsPubliees() throws Exception {
        when(portfolio.publishedMissions()).thenReturn(List.of(mission("banque-x")));

        mvc.perform(get("/missions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].slug").value("banque-x"));
    }

    @Test
    void missionInconnueRenvoie404() throws Exception {
        when(portfolio.mission("inconnue", false)).thenReturn(Optional.empty());

        mvc.perform(get("/missions/inconnue"))
                .andExpect(status().isNotFound());
    }

    @Test
    void adminRefuseSansCle() throws Exception {
        mvc.perform(get("/admin/missions"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adminRefuseMauvaiseCle() throws Exception {
        mvc.perform(get("/admin/missions").header("X-Admin-Key", "mauvaise"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adminAccepteLaBonneCle() throws Exception {
        when(portfolio.allMissions()).thenReturn(List.of(mission("brouillon")));

        mvc.perform(get("/admin/missions").header("X-Admin-Key", "test-key"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].slug").value("brouillon"));
    }

    @Test
    void adminProtegeAussiLesCheminsEncodes() throws Exception {
        // "/%61dmin" est décodé en "/admin" par le routage : le filtre doit le voir aussi
        mvc.perform(get(URI.create("/%61dmin/missions")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void ipDuClientPriseDansLaDerniereValeurDeXForwardedFor() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Forwarded-For", "6.6.6.6, 1.2.3.4");
        assertThat(ContactController.clientIp(request)).isEqualTo("1.2.3.4");
    }
}
