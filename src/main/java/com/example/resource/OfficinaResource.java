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

@Path("/officina")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class OfficinaResource {

    @POST
    @Path("/ingressi")
    @Transactional
    public Response registraIngresso(Veicolo datiVeicolo) {
        if (datiVeicolo == null || datiVeicolo.targa == null || datiVeicolo.targa.isBlank()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("La targa è obbligatoria")
                    .build();
        }

        String targaPulita = datiVeicolo.targa.trim().toUpperCase();

        long giaPresente = IngressoOfficina.count(
                "veicolo.targa = ?1 and stato != ?2", targaPulita, StatoLavorazione.RITIRATO
        );
        if (giaPresente > 0) {
            return Response.status(Response.Status.CONFLICT)
                    .entity("Il veicolo è già presente in officina")
                    .build();
        }

        Veicolo veicolo = Veicolo.find("targa", targaPulita).firstResult();
        if (veicolo == null) {
            datiVeicolo.targa = targaPulita;
            datiVeicolo.persist();
            veicolo = datiVeicolo;
        }

        IngressoOfficina ingresso = new IngressoOfficina();
        ingresso.veicolo = veicolo;
        ingresso.dataIngresso = LocalDateTime.now();
        ingresso.stato = StatoLavorazione.ARRIVATO;
        ingresso.persist();

        return Response.status(Response.Status.CREATED).entity(ingresso).build();
    }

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

        if (nuovoStato == StatoLavorazione.IN_LAVORAZIONE) {
            ingresso.dataInizioLavorazione = adesso;
        } else if (nuovoStato == StatoLavorazione.PRONTO) {
            ingresso.dataFineLavorazione = adesso;
        } else if (nuovoStato == StatoLavorazione.RITIRATO) {
            ingresso.dataRitiro = adesso;
        }

        return Response.ok(ingresso).build();
    }

    @GET
    @Path("/presenti")
    public List<IngressoOfficina> getVeicoliPresenti() {
        return IngressoOfficina.list("stato != ?1", StatoLavorazione.RITIRATO);
    }

    @GET
    @Path("/veicoli/{targa}/storico")
    public List<IngressoOfficina> getStoricoVeicolo(@PathParam("targa") String targa) {
        return IngressoOfficina.list(
                "veicolo.targa = ?1 order by dataIngresso desc",
                targa.trim().toUpperCase()
        );
    }

    @GET
    @Path("/giorno/{data}")
    public Map<String, Object> getVeicoliNelGiorno(@PathParam("data") String dataStr) {
        LocalDate data = LocalDate.parse(dataStr);
        LocalDateTime inizioGiorno = data.atStartOfDay();
        LocalDateTime fineGiorno = data.atTime(23, 59, 59);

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

    @GET
    @Path("/presenti/csv")
    @Produces("text/csv")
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
