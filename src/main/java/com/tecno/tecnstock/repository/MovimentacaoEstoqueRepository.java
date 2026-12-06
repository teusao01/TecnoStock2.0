package com.tecno.tecnstock.repository;

import com.tecno.tecnstock.model.MovimentacaoEstoque;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface MovimentacaoEstoqueRepository extends JpaRepository<MovimentacaoEstoque, Integer> {

    List<MovimentacaoEstoque> findByIdProdutoOrderByDataAscIdAsc(Integer idProduto);

    boolean existsByIdProduto(Integer idProduto);

    boolean existsByIdUsuario(Integer idUsuario);

    @Query("select m from MovimentacaoEstoque m where m.data is not null order by m.data desc, m.id desc")
    List<MovimentacaoEstoque> ultimas(Pageable pagina);

    @Query("select m from MovimentacaoEstoque m where m.data >= :inicio and m.data < :fim")
    List<MovimentacaoEstoque> buscarPeriodo(@Param("inicio") LocalDateTime inicio, @Param("fim") LocalDateTime fim);
}
