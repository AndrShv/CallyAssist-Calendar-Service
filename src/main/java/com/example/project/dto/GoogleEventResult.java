package com.example.project.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public  class GoogleEventResult {
    private String googleEventId;
    private String meetLink;
}