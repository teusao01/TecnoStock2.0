package com.tecno.tecnstock.repository;

import com.tecno.tecnstock.model.Fornecedor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FornecedorRepository extends JpaRepository<Fornecedor, Integer> {

    Optional<Fornecedor> findFirstByCnpj(String cnpj);

    List<Fornecedor> findAllByOrderByNomeAsc();
}
