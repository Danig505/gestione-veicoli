package com.example.resource;

import com.example.entity.IngressoOfficina;
import com.example.entity.StatoLavorazione;
import com.example.entity.Veicolo;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Path("/officina") // Prefisso URL di tutte le chiamate: http://localhost:8080/officina/...
@Produces(MediaType.APPLICATION_JSON) // Converte in automatico gli oggetti Java in JSON nelle risposte
@Consumes(MediaType.APPLICATION_JSON) // Legge in automatico il JSON inviato dal client
public class OfficinaResource {

    // 1. REGISTRA UN NUOVO INGRESSO IN OFFICINA
    @POST
    @Path("/ingressi")
    @Transactional // Obbligatorio per qualsiasi operazione che scrive o modifica dati sul DB
    public Response registraIngresso(Veicolo datiVeicolo) {
        if (datiVeicolo == null || datiVeicolo.targa == null || datiVeicolo.targa.isBlank()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("La targa è obbligatoria")
                    .build();
        }

        // Normalizziamo la targa (es. "ab123cd" -> "AB123CD") per evitare duplicati
        String targaPulita = datiVeicolo.targa.trim().toUpperCase();

        // Controlliamo se il veicolo è già dentro e non ancora ritirato
        long giaPresente = IngressoOfficina.count(
                "veicolo.targa = ?1 and stato != ?2", targaPulita, StatoLavorazione.RITIRATO
        );
        if (giaPresente > 0) {
            return Response.status(Response.Status.CONFLICT)
                    .entity("Il veicolo è già presente in officina")
                    .build();
        }

        // Cerchiamo se il veicolo era già stato in officina in passato
        Veicolo veicolo = Veicolo.find("targa", targaPulita).firstResult();
        if (veicolo == null) {
            // Prima volta in officina: salviamo la nuova anagrafica veicolo
            datiVeicolo.targa = targaPulita;
            datiVeicolo.persist();
            veicolo = datiVeicolo;
        }

        // Creiamo il nuovo ingresso collegato al veicolo
        IngressoOfficina ingresso = new IngressoOfficina();
        ingresso.veicolo = veicolo;
        ingresso.dataIngresso = LocalDateTime.now();
        ingresso.stato = StatoLavorazione.ARRIVATO;
        ingresso.persist();

        return Response.status(Response.Status.CREATED).entity(ingresso).build();
    }

    // 2. CAMBIA STATO DI LAVORAZIONE E AGGIORNA LE DATE IN AUTOMATICO
    // Esempio URL: PUT /officina/ingressi/1/stato?nuovoStato=IN_LAVORAZIONE
    @PUT
    @Path("/ingressi/{id}/stato")
    @Transactional
    public Response aggiornaStato(@PathParam("id") Long id, @QueryParam("nuovoStato") StatoLavorazione nuovoStato) {
        if (nuovoStato == null) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("Parametro nuovoStato mancante")
                    .build();
        }

        IngressoOfficina ingresso = IngressoOfficina.findById(id);
        if (ingresso == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity("Ingresso non trovato")
                    .build();
        }

        ingresso.stato = nuovoStato;
        LocalDateTime adesso = LocalDateTime.now();

        // Impostiamo la data corrispondente allo stato raggiunto
        if (nuovoStato == StatoLavorazione.IN_LAVORAZIONE) {
            ingresso.dataInizioLavorazione = adesso;
        } else if (nuovoStato == StatoLavorazione.PRONTO) {
            ingresso.dataFineLavorazione = adesso;
        } else if (nuovoStato == StatoLavorazione.RITIRATO) {
            ingresso.dataRitiro = adesso;
        }

        return Response.ok(ingresso).build();
    }

    // 3. VEICOLI PRESENTI AL MOMENTO (tutti gli ingressi non ancora ritirati)
    @GET
    @Path("/presenti")
    public List<IngressoOfficina> getVeicoliPresenti() {
        return IngressoOfficina.list("stato != ?1", StatoLavorazione.RITIRATO);
    }

    // 4. STORICO DI UN VEICOLO TRAMITE TARGA (dal più recente al più vecchio)
    @GET
    @Path("/veicoli/{targa}/storico")
    public List<IngressoOfficina> getStoricoVeicolo(@PathParam("targa") String targa) {
        return IngressoOfficina.list(
                "veicolo.targa = ?1 order by dataIngresso desc",
                targa.trim().toUpperCase()
        );
    }

    // 5. QUALI E QUANTI VEICOLI ERANO IN OFFICINA IL GIORNO X (formato data: YYYY-MM-DD)
    @GET
    @Path("/giorno/{data}")
    public Map<String, Object> getVeicoliNelGiorno(@PathParam("data") String dataStr) {
        LocalDate data = LocalDate.parse(dataStr);
        LocalDateTime inizioGiorno = data.atStartOfDay();      // 00:00:00 di quel giorno
        LocalDateTime fineGiorno = data.atTime(23, 59, 59);    // 23:59:59 di quel giorno

        // Un veicolo era in officina quel giorno se:
        // - è entrato entro le 23:59:59 di quel giorno
        // - E non è ancora stato ritirato OPPURE è stato ritirato dalle 00:00:00 di quel giorno in poi
        List<IngressoOfficina> presenti = IngressoOfficina.list(
                "dataIngresso <= ?1 and (dataRitiro is null or dataRitiro >= ?2)",
                fineGiorno, inizioGiorno
        );

        return Map.of(
                "data", dataStr,
                "totale", presenti.size(),
                "veicoli", presenti
        );
    }

    // 6. ESPORTA I VEICOLI PRESENTI OGGI IN FORMATO CSV (apribile con Excel)
    @GET
    @Path("/presenti/csv")
    @Produces("text/csv") // Sovrascrive il JSON di classe: restituisce un file CSV scaricabile
    public Response esportaPresentiCsv() {
        List<IngressoOfficina> presenti = IngressoOfficina.list("stato != ?1", StatoLavorazione.RITIRATO);

        StringBuilder csv = new StringBuilder();
        csv.append("ID,Targa,NomeProprietario,CognomeProprietario,Telefono,DataIngresso,Stato\n");

        for (IngressoOfficina i : presenti) {
            csv.append(i.id).append(",")
                    .append(i.veicolo.targa).append(",")
                    .append(i.veicolo.nomeProprietario != null ? i.veicolo.nomeProprietario : "").append(",")
                    .append(i.veicolo.cognomeProprietario != null ? i.veicolo.cognomeProprietario : "").append(",")
                    .append(i.veicolo.telefonoProprietario != null ? i.veicolo.telefonoProprietario : "").append(",")
                    .append(i.dataIngresso).append(",")
                    .append(i.stato).append("\n");
        }

        return Response.ok(csv.toString())
                .header("Content-Disposition", "attachment; filename=\"veicoli_presenti.csv\"")
                .build();
    }
}
