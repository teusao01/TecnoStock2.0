package com.tecno.tecnstock.repository;

import com.tecno.tecnstock.model.Produto;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProdutoRepository extends JpaRepository<Produto, Integer> {

    /** SELECT ... FOR UPDATE: duas saídas simultâneas não conseguem usar o mesmo saldo. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Produto p where p.id = :id")
    Optional<Produto> buscarParaAtualizar(@Param("id") Integer id);

    long countByIdFornecedor(Integer idFornecedor);

    List<Produto> findAllByOrderByNomeAsc();
}
