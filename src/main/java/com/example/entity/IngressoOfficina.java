package com.example.entity;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import java.time.LocalDateTime;

@Entity // Diventa la tabella SQL "ingressoofficina"
public class IngressoOfficina extends PanacheEntity {

    @ManyToOne // Molti ingressi possono riferirsi allo stesso Veicolo (relazione N:1)
    @JoinColumn(name = "veicolo_id", nullable = false) // Crea la chiave esterna "veicolo_id" nel DB
    public Veicolo veicolo;

    public LocalDateTime dataIngresso;

    @Enumerated(EnumType.STRING) // Salva lo stato come testo ("ARRIVATO") invece che come numero (0)
    public StatoLavorazione stato;

    public LocalDateTime dataInizioLavorazione;
    public LocalDateTime dataFineLavorazione;
    public LocalDateTime dataRitiro;
}
