package ma.ws.jaxrs;

import ma.ws.jaxrs.entities.Compte;
import ma.ws.jaxrs.entities.TypeCompte;
import ma.ws.jaxrs.repositories.CompteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.*;

import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class CompteRestJaxRSAPITest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private CompteRepository compteRepository;

    private String getBaseUrl() {
        return "http://localhost:" + port + "/banque/comptes";
    }

    @BeforeEach
    void setUp() {
        if (compteRepository.count() == 0) {
            compteRepository.save(new Compte(5000.0, new Date(), TypeCompte.EPARGNE));
            compteRepository.save(new Compte(1200.0, new Date(), TypeCompte.COURANT));
        }
    }

    @Test
    void testGetComptesJson() {
        HttpHeaders headers = new HttpHeaders();
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));
        HttpEntity<Void> entity = new HttpEntity<>(headers);

        ResponseEntity<String> response = restTemplate.exchange(
                getBaseUrl(), HttpMethod.GET, entity, String.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().contains("solde"));
    }

    @Test
    void testGetComptesXml() {
        HttpHeaders headers = new HttpHeaders();
        headers.setAccept(List.of(MediaType.APPLICATION_XML));
        HttpEntity<Void> entity = new HttpEntity<>(headers);

        ResponseEntity<String> response = restTemplate.exchange(
                getBaseUrl(), HttpMethod.GET, entity, String.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().contains("<compte") || response.getBody().contains("<comptes>"));
    }

    @Test
    void testGetCompteById() {
        Compte saved = compteRepository.findAll().get(0);

        ResponseEntity<Compte> response = restTemplate.getForEntity(
                getBaseUrl() + "/" + saved.getId(), Compte.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(saved.getId(), response.getBody().getId());
    }

    @Test
    void testAddCompte() {
        Compte nouveau = new Compte(null, 7500.0, new Date(), TypeCompte.COURANT);
        HttpEntity<Compte> request = new HttpEntity<>(nouveau);

        ResponseEntity<Compte> response = restTemplate.postForEntity(
                getBaseUrl(), request, Compte.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertNotNull(response.getBody().getId());
        assertEquals(7500.0, response.getBody().getSolde(), 0.001);
    }

    @Test
    void testUpdateCompte() {
        Compte saved = compteRepository.findAll().get(0);
        saved.setSolde(9999.0);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Compte> request = new HttpEntity<>(saved, headers);

        ResponseEntity<Compte> response = restTemplate.exchange(
                getBaseUrl() + "/" + saved.getId(), HttpMethod.PUT, request, Compte.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(9999.0, response.getBody().getSolde(), 0.001);
    }

    @Test
    void testDeleteCompte() {
        Compte toDelete = compteRepository.save(new Compte(null, 300.0, new Date(), TypeCompte.COURANT));
        Long id = toDelete.getId();

        restTemplate.delete(getBaseUrl() + "/" + id);

        assertFalse(compteRepository.findById(id).isPresent());
    }
}
