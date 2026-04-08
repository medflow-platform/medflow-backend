package com.medflow.hospitalservice.entity;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.util.UUID;

import com.medflow.hospitalservice.entity.enums.BedStatus;
import com.medflow.hospitalservice.entity.enums.BedType;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "beds")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Bed extends BaseEntity {

    @Id
    @GeneratedValue
    private UUID id;

    private String label;
    
    // Layout Coordinates
    private Double x;
    private Double y;
    private Double width;
    private Double height;

    @Enumerated(EnumType.STRING)
    private BedStatus status;

    @Enumerated(EnumType.STRING)
    private BedType type;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @ManyToOne
    @JoinColumn(name = "room_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Room room;

    @OneToMany(mappedBy = "bed", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<BedStaff> assignedStaff = new ArrayList<>();
}
