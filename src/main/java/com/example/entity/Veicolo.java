package com.example.entity;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;

@Entity
public class Veicolo extends PanacheEntity {

    @Column(unique = true, nullable = false)
    public String targa;

    public String nomeProprietario;
    public String cognomeProprietario;
    public String telefonoProprietario;
}
