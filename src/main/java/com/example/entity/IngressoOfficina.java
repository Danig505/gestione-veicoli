package com.example.entity;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import java.time.LocalDateTime;

@Entity
public class IngressoOfficina extends PanacheEntity {

    @ManyToOne
    @JoinColumn(name = "veicolo_id", nullable = false)
    public Veicolo veicolo;

    public LocalDateTime dataIngresso;

    @Enumerated(EnumType.STRING)
    public StatoLavorazione stato;

    public LocalDateTime dataInizioLavorazione;
    public LocalDateTime dataFineLavorazione;
    public LocalDateTime dataRitiro;
}
