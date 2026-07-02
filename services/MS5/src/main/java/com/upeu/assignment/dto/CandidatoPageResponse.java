package com.upeu.assignment.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class CandidatoPageResponse {
    private List<CandidatoDto> content;
    private int page;
    private int size;
    private int totalElements;
    private int totalPages;
}
