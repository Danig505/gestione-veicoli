package com.example.entity;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;

@Entity // Indica a Hibernate che questa classe corrisponde a una tabella SQL ("veicolo")
public class Veicolo extends PanacheEntity {
    // Estendendo PanacheEntity otteniamo automaticamente:
    // 1. Il campo "id" (Long) come chiave primaria autoincrementale
    // 2. Metodi già pronti per il DB come Veicolo.find(...), Veicolo.listAll(), persist()

    @Column(unique = true, nullable = false) // Sul DB la targa non può essere vuota né duplicata
    public String targa;

    public String nomeProprietario;
    public String cognomeProprietario;
    public String telefonoProprietario;
}
