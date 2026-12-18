# Gestione Veicoli Officina - API REST con Quarkus

API REST sviluppata in Java con **Quarkus**, **Hibernate ORM with Panache** e **PostgreSQL** per gestire gli ingressi, lo stato di lavorazione e lo storico dei veicoli in un'officina meccanica.

## Funzionalità principali

- Registrazione ingresso veicolo in officina (con riutilizzo dell'anagrafica veicolo se la targa è già presente a sistema, così da mantenere lo storico completo).
- Avanzamento dello stato di lavorazione (`ARRIVATO`, `ACCETTATO`, `IN_LAVORAZIONE`, `PRONTO`, `RITIRATO`) con salvataggio automatico dei timestamp (`dataInizioLavorazione`, `dataFineLavorazione`, `dataRitiro`).
- Elenco dei veicoli attualmente presenti in officina (non ancora ritirati).
- Storico completo di tutti gli ingressi/uscite di un veicolo filtrato per targa.
- Report di quanti e quali veicoli erano presenti in officina in una specifica data.
- Esportazione in formato CSV (apribile con Excel) dei veicoli presenti oggi.

## Tecnologie utilizzate

- Java 21 & Maven
- Quarkus (REST, REST Jackson, Hibernate ORM with Panache, SmallRye OpenAPI)
- PostgreSQL 16
- Docker & Docker Compose

## Avvio con Docker (Consigliato)

Assicurati di avere **Docker Desktop** avviato ed esegui dalla root del progetto:

```bash
docker compose up --build
