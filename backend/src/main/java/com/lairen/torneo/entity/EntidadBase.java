package com.lairen.torneo.entity;

import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import org.hibernate.Hibernate;

/**
 * Base de todas las entidades: id autoincremental y equals/hashCode por id,
 * seguros con los proxies lazy de Hibernate.
 */
@MappedSuperclass
@Getter
public abstract class EntidadBase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || Hibernate.getClass(this) != Hibernate.getClass(o)) return false;
        Long otroId = ((EntidadBase) o).getId();
        return getId() != null && getId().equals(otroId);
    }

    @Override
    public int hashCode() {
        // constante por clase: no cambia cuando la entidad recibe su id al guardarse
        return Hibernate.getClass(this).hashCode();
    }

    @Override
    public String toString() {
        return Hibernate.getClass(this).getSimpleName() + "#" + getId();
    }
}
