package com.lifesci360.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "lifesci_sequence_counters")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LifesciSequenceCounter {

    @Id
    @Column(name = "sequence_name", length = 50)
    private String sequenceName;

    @Column(name = "next_val", nullable = false)
    private Long nextVal;
}
