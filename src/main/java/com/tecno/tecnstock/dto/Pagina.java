package com.tecno.tecnstock.dto;

import java.util.List;

public record Pagina<T>(List<T> itens, int pagina, int tamanho, long totalItens, int totalPaginas) {
}
