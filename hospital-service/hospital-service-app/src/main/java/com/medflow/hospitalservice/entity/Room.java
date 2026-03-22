package com.medflow.hospitalservice.entity;
import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

import com.medflow.hospitalservice.entity.enums.RoomStatus;
import com.medflow.hospitalservice.entity.enums.RoomType;


@Entity
@Table(name = "rooms")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Room extends BaseEntity {

    @Id
    @GeneratedValue
    private UUID id;

    private String roomNumber;
    private Integer capacity;
    
    @Enumerated(EnumType.STRING)
    private RoomType type;

    @Enumerated(EnumType.STRING)
    private RoomStatus status;

    private UUID departmentId;
    private UUID floorId;
    private UUID hospitalId;
}
