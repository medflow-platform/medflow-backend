package com.medflow.blogservice.dto;

import com.medflow.blogservice.entity.enums.ReactionType;

import lombok.Data;

@Data
public class ReactionRequestDTO {
     private ReactionType type; 

}
