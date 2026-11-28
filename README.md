# TP 15 — Services REST et GraphQL avec JAX-RS (Jersey) et Spring Boot

> **ARCHITECTURE MICROSERVICES LAB**  
> Édition pédagogique : `TP15-GRAPHQL-TRANSACTIONS-2026`

---

Ce projet met en œuvre un service web RESTful bancaire basé sur la spécification **JAX-RS** avec son implémentation de référence **Jersey**, intégré au sein d'une application **Spring Boot 3**. Il démontre la **négociation de contenu** avec le support complet et simultané des formats **JSON (Jackson)** et **XML (JAXB)**, ainsi que la persistance avec **Spring Data JPA** et **H2 Database**.

---

## 📋 Table des matières

1. [Objectifs du TP](#-objectifs-du-tp)
2. [Architecture globale](#-architecture-globale)
3. [Structure du projet](#-structure-du-projet)
4. [Détail des composants implémentés](#-détail-des-composants-implémentés)
   - [1. Entité JPA & JAXB Compte](#1-entité-jpa--jaxb-compte)
   - [2. Énumération TypeCompte](#2-énumération-typecompte)
   - [3. Dépôt JPA CompteRepository](#3-dépôt-jpa-compterepository)
   - [4. Configuration Jersey ResourceConfig](#4-configuration-jersey-resourceconfig)
   - [5. Contrôleur JAX-RS CompteRestJaxRSAPI](#5-contrôleur-jax-rs-compterestjaxrsapi)
   - [6. Initialisation des données au démarrage](#6-initialisation-des-données-au-démarrage)
5. [Négociation de contenu (JSON & XML)](#-négociation-de-contenu-json--xml)
6. [Endpoints REST exposés](#-endpoints-rest-exposés)
7. [Compilation et exécution](#-compilation-et-exécution)
8. [Tests d'intégration automatisés](#-tests-dintégration-automatisés)

---

## 🎯 Objectifs du TP

- Intégrer la spécification JAX-RS (Jersey) dans Spring Boot via `spring-boot-starter-jersey`.
- Définir des ressources RESTful avec les annotations `@Path`, `@GET`, `@POST`, `@PUT`, `@DELETE`, `@Produces`, `@Consumes`.
- Implémenter la négociation de contenu pour servir à la fois du **JSON** et du **XML** selon l'en-tête `Accept`.
- Configurer JAXB avec `@XmlRootElement` pour la sérialisation XML d'entités JPA.
- Initialiser des données de test via `CommandLineRunner` et vérifier les états dans la console web H2.

---

## 📐 Architecture globale

```mermaid
flowchart LR
    Client["Client HTTP\n(SoapUI / cURL / Postman)"]
    Jersey["Jersey Servlet Container\n(ResourceConfig)"]
    API["CompteRestJaxRSAPI\n(@Path /banque)"]
    Repo["CompteRepository\n(JpaRepository)"]
    Database[("Base de Données H2\n(banque in-memory)")]

    Client -->|HTTP GET/POST/PUT/DELETE\nAccept: JSON ou XML| Jersey
    Jersey -->|Routage JAX-RS| API
    API -->|Appels CRUD| Repo
    Repo -->|JPA / Hibernate| Database
    Database -.-> Repo
    Repo -.-> API
    API -.->|Sérialisation JSON (Jackson)\nou XML (JAXB)| Client
```

---

## 📁 Structure du projet

```text
TP 15/
├── pom.xml                                      # Dépendances (Jersey, Spring Data JPA, H2, JAXB, Lombok)
├── README.md                                    # Documentation complète du TP
├── .project / .classpath / .gitignore           # Métadonnées Eclipse et Git
└── src/
    ├── main/
    │   ├── java/
    │   │   └── ma/ws/jaxrs/
    │   │       ├── config/
    │   │       │   └── MyConfig.java            # Configuration ResourceConfig de Jersey
    │   │       ├── controllers/
    │   │       │   └── CompteRestJaxRSAPI.java  # Endpoint JAX-RS (@Path("/banque"))
    │   │       ├── entities/
    │   │       │   ├── Compte.java              # Entité JPA (@Entity) & JAXB (@XmlRootElement)
    │   │       │   └── TypeCompte.java          # Énumération (COURANT, EPARGNE)
    │   │       ├── repositories/
    │   │       │   └── CompteRepository.java   # Interface Spring Data JPA
    │   │       ├── JaxrsApplication.java        # Point d'entrée Spring Boot avec CommandLineRunner
    │   │       └── MsBanqueApplication.java     # Alias d'entrée de l'application
    │   └── resources/
    │       └── application.properties           # Configuration H2, Port 8082, Console H2
    └── test/
        └── java/
            └── ma/ws/jaxrs/
                └── CompteRestJaxRSAPITest.java  # Tests d'intégration REST (JSON & XML)
```

---

## 🛠️ Détail des composants implémentés

### 1. Entité JPA & JAXB Compte
```java
@Entity
@Table(name = "comptes")
@Data
@NoArgsConstructor
@AllArgsConstructor
@XmlRootElement(name = "compte")
@XmlAccessorType(XmlAccessType.FIELD)
public class Compte {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private double solde;

    @Temporal(TemporalType.DATE)
    private Date dateCreation;

    @Enumerated(EnumType.ORDINAL)
    private TypeCompte type;
}
```

### 2. Configuration Jersey ResourceConfig
[`MyConfig.java`](file:///z:/JEE%20architecture%20micro%20service/Architecture%20Microservices/TP%207/src/main/java/ma/ws/jaxrs/config/MyConfig.java) enregistre la classe de ressources JAX-RS auprès du conteneur de servlets Jersey :
```java
@Configuration
public class MyConfig {
    @Bean
    public ResourceConfig resourceConfig() {
        ResourceConfig jerseyServlet = new ResourceConfig();
        jerseyServlet.register(CompteRestJaxRSAPI.class);
        return jerseyServlet;
    }
}
```

---

## 🌐 Endpoints REST exposés (`/banque/comptes`)

| Méthode | Endpoint | Consumes | Produces | Description |
| :--- | :--- | :--- | :--- | :--- |
| **GET** | `/banque/comptes` | - | JSON, XML | Liste tous les comptes bancaires |
| **GET** | `/banque/comptes/{id}` | - | JSON, XML | Récupère un compte par son identifiant |
| **POST** | `/banque/comptes` | JSON, XML | JSON, XML | Crée un nouveau compte |
| **PUT** | `/banque/comptes/{id}` | JSON, XML | JSON, XML | Met à jour un compte existant |
| **DELETE** | `/banque/comptes/{id}` | - | JSON, XML | Supprime un compte par son identifiant |

---

## 🔄 Négociation de contenu (JSON & XML)

### 1. Requête JSON (Défaut ou `Accept: application/json`) :
```bash
curl -X GET "http://localhost:8082/banque/comptes" -H "Accept: application/json"
```
**Réponse :**
```json
[
  {
    "id": 1,
    "solde": 7334.78,
    "dateCreation": "2024-11-06T00:00:00.000+00:00",
    "type": "EPARGNE"
  }
]
```

### 2. Requête XML (`Accept: application/xml`) :
```bash
curl -X GET "http://localhost:8082/banque/comptes" -H "Accept: application/xml"
```
**Réponse :**
```xml
<comptes>
  <compte>
    <id>1</id>
    <solde>7334.78</solde>
    <dateCreation>2024-11-06T00:00:00+01:00</dateCreation>
    <type>EPARGNE</type>
  </compte>
</comptes>
```

---

## 🖥️ Console Web H2

Pour inspecter la base de données intégrée en cours d'exécution :
- **URL :** `http://localhost:8082/h2-console`
- **JDBC URL :** `jdbc:h2:mem:banque`
- **Nom d'utilisateur :** `sa`
- **Mot de passe :** *(vide)*

---

## 🚀 Compilation et exécution

### 1. Exécuter les tests automatisés :
```powershell
mvn clean test
```

### 2. Démarrer le serveur Spring Boot Jersey sur le port 8082 :
```powershell
mvn spring-boot:run
```

---

<div align="center">

`ARCHITECTURE MICROSERVICES LAB · TP15-GRAPHQL-TRANSACTIONS-2026`

*Développement de services web RESTful JAX-RS avec Jersey et Spring Boot.*

</div>
