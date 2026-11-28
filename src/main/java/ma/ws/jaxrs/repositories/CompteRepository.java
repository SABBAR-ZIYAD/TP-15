package ma.ws.jaxrs.repositories;

import ma.ws.jaxrs.entities.Compte;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CompteRepository extends JpaRepository<Compte, Long> {

    @org.springframework.data.jpa.repository.Query("select coalesce(sum(c.solde), 0) from Compte c")
    double sumSoldes();
}
