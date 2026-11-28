package ma.ws.jaxrs.controllers;

import ma.ws.jaxrs.entities.Compte;
import ma.ws.jaxrs.entities.Transaction;
import ma.ws.jaxrs.entities.TypeCompte;
import ma.ws.jaxrs.entities.TypeTransaction;
import ma.ws.jaxrs.repositories.CompteRepository;
import ma.ws.jaxrs.repositories.TransactionRepository;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;
import java.util.Map;

@Controller
public class CompteControllerGraphQL {

    private final CompteRepository compteRepository;
    private final TransactionRepository transactionRepository;

    public CompteControllerGraphQL(CompteRepository compteRepository, TransactionRepository transactionRepository) {
        this.compteRepository = compteRepository;
        this.transactionRepository = transactionRepository;
    }

    @QueryMapping
    public List<Compte> allComptes() {
        return compteRepository.findAll();
    }

    @QueryMapping
    public Compte compteById(@Argument Long id) {
        return compteRepository.findById(id)
                .orElseThrow(() -> new CompteNotFoundException(id));
    }

    @MutationMapping
    public Compte saveCompte(@Argument CompteRequest compte) {
        if (compte == null) {
            throw new IllegalArgumentException("Le compte est obligatoire");
        }

        Date dateCreation = compte.dateCreation() == null
                ? new Date()
                : Date.from(LocalDate.parse(compte.dateCreation())
                        .atStartOfDay(ZoneId.systemDefault()).toInstant());
        return compteRepository.save(new Compte(null, compte.solde(), dateCreation, compte.type()));
    }

    @QueryMapping
    public Map<String, Object> totalSolde() {
        int count = Math.toIntExact(compteRepository.count());
        double sum = compteRepository.sumSoldes();
        return Map.of("count", count, "sum", sum, "average", count == 0 ? 0.0 : sum / count);
    }

    @MutationMapping
    public Transaction addTransaction(@Argument("transaction") TransactionRequest request) {
        if (request == null || request.compteId() == null || request.type() == null) {
            throw new IllegalArgumentException("Le compte et le type de transaction sont obligatoires");
        }
        if (request.montant() <= 0) {
            throw new IllegalArgumentException("Le montant doit être positif");
        }

        Compte compte = compteRepository.findById(request.compteId())
                .orElseThrow(() -> new CompteNotFoundException(request.compteId()));
        compte.setSolde(request.type() == TypeTransaction.DEPOT
                ? compte.getSolde() + request.montant()
                : compte.getSolde() - request.montant());
        compteRepository.save(compte);

        Transaction transaction = new Transaction(
                null,
                request.montant(),
                parseDate(request.date()),
                request.type(),
                compte);
        return transactionRepository.save(transaction);
    }

    @QueryMapping
    public List<Transaction> compteTransactions(@Argument Long id) {
        Compte compte = compteRepository.findById(id)
                .orElseThrow(() -> new CompteNotFoundException(id));
        return transactionRepository.findByCompte(compte);
    }

    @QueryMapping
    public List<Transaction> allTransactions() {
        return transactionRepository.findAll();
    }

    @QueryMapping
    public Map<String, Object> transactionStats() {
        int count = Math.toIntExact(transactionRepository.count());
        return Map.of(
                "count", count,
                "sumDepots", transactionRepository.sumByType(TypeTransaction.DEPOT),
                "sumRetraits", transactionRepository.sumByType(TypeTransaction.RETRAIT));
    }

    @SchemaMapping(typeName = "Compte", field = "dateCreation")
    public String dateCreation(Compte compte) {
        return compte.getDateCreation() == null
                ? null
                : compte.getDateCreation().toInstant()
                        .atZone(ZoneId.systemDefault()).toLocalDate().toString();
    }

    @SchemaMapping(typeName = "Transaction", field = "date")
    public String transactionDate(Transaction transaction) {
        return transaction.getDate() == null
                ? null
                : transaction.getDate().toInstant()
                        .atZone(ZoneId.systemDefault()).toLocalDate().toString();
    }

    private Date parseDate(String value) {
        if (value == null || value.isBlank()) {
            return new Date();
        }
        String normalized = value.replace('/', '-');
        return Date.from(LocalDate.parse(normalized)
                .atStartOfDay(ZoneId.systemDefault()).toInstant());
    }

    public record CompteRequest(double solde, String dateCreation, TypeCompte type) {
    }

    public record TransactionRequest(Long compteId, double montant, String date, TypeTransaction type) {
    }

    public static class CompteNotFoundException extends RuntimeException {
        public CompteNotFoundException(Long id) {
            super("Compte " + id + " not found");
        }
    }
}
