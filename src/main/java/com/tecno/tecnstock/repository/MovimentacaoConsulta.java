package com.tecno.tecnstock.repository;

import com.tecno.tecnstock.dto.FiltroMovimentacao;
import com.tecno.tecnstock.exception.NegocioException;
import com.tecno.tecnstock.model.MovimentacaoEstoque;
import com.tecno.tecnstock.model.TipoMovimentacao;
import com.tecno.tecnstock.util.DataHora;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

/**
 * Consulta dinâmica de movimentações (JPA Criteria): só entram no WHERE os filtros preenchidos.
 * Como o MER guarda apenas os ids de produto e usuário, os filtros por nome/fornecedor/login
 * chegam aqui já convertidos em listas de ids (ver Restricao).
 */
@Repository
public class MovimentacaoConsulta {

    public static final int DIAS_PADRAO = 30;
    public static final int DIAS_MAXIMO = 731;

    /**
     * produtos: ids permitidos (null = todos). usuario: id do usuário (null = todos).
     * produtosBusca: ids cujo nome casa com a pesquisa (usado junto com a observação).
     */
    public record Restricao(Collection<Integer> produtos, Integer usuario, Collection<Integer> produtosBusca) {
        public static final Restricao NENHUMA = new Restricao(null, null, null);
    }

    @PersistenceContext
    private EntityManager em;

    public static LocalDate[] periodo(FiltroMovimentacao f) {
        LocalDate fim = f != null && f.fim() != null ? f.fim() : DataHora.hoje();
        LocalDate inicio = f != null && f.inicio() != null ? f.inicio() : fim.minusDays(DIAS_PADRAO - 1L);
        if (inicio.isAfter(fim)) throw new NegocioException("A data inicial não pode ser maior que a data final.");
        if (ChronoUnit.DAYS.between(inicio, fim) > DIAS_MAXIMO) throw new NegocioException("O período máximo de consulta é de 2 anos.");
        return new LocalDate[]{inicio, fim};
    }

    public static TipoMovimentacao tipo(String tipo) {
        if (tipo == null || tipo.isBlank()) return null;
        try {
            return TipoMovimentacao.valueOf(tipo.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new NegocioException("Tipo de movimentação inválido: " + tipo);
        }
    }

    private List<Predicate> filtros(CriteriaBuilder cb, Root<MovimentacaoEstoque> m, FiltroMovimentacao f, Restricao r) {
        List<Predicate> p = new ArrayList<>();
        LocalDate[] per = periodo(f);
        p.add(cb.greaterThanOrEqualTo(m.<LocalDateTime>get("data"), per[0].atStartOfDay()));
        p.add(cb.lessThan(m.<LocalDateTime>get("data"), per[1].plusDays(1).atStartOfDay()));
        if (f != null) {
            TipoMovimentacao tipo = tipo(f.tipo());
            if (tipo != null) p.add(cb.equal(m.get("tipo"), tipo));
            if (f.idProduto() != null) p.add(cb.equal(m.get("idProduto"), f.idProduto()));
        }
        if (r == null) return p;
        if (r.produtos() != null) {
            p.add(r.produtos().isEmpty() ? cb.disjunction() : m.get("idProduto").in(r.produtos()));
        }
        if (r.usuario() != null) p.add(cb.equal(m.get("idUsuario"), r.usuario()));
        if (f != null && f.busca() != null && !f.busca().isBlank()) {
            String termo = "%" + f.busca().trim().toLowerCase(Locale.ROOT)
                    .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
            Predicate obs = cb.like(cb.lower(m.<String>get("observacao")), termo, '\\');
            if (r.produtosBusca() != null && !r.produtosBusca().isEmpty()) {
                p.add(cb.or(obs, m.get("idProduto").in(r.produtosBusca())));
            } else {
                p.add(obs);
            }
        }
        return p;
    }

    public List<MovimentacaoEstoque> buscar(FiltroMovimentacao f, Restricao r, Integer inicio, Integer limite, boolean crescente) {
        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<MovimentacaoEstoque> q = cb.createQuery(MovimentacaoEstoque.class);
        Root<MovimentacaoEstoque> m = q.from(MovimentacaoEstoque.class);
        q.select(m).where(filtros(cb, m, f, r).toArray(new Predicate[0]));
        if (crescente) q.orderBy(cb.asc(m.get("data")), cb.asc(m.get("id")));
        else q.orderBy(cb.desc(m.get("data")), cb.desc(m.get("id")));
        TypedQuery<MovimentacaoEstoque> query = em.createQuery(q);
        if (inicio != null) query.setFirstResult(inicio);
        if (limite != null) query.setMaxResults(limite);
        return query.getResultList();
    }

    public long contar(FiltroMovimentacao f, Restricao r) {
        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<Long> q = cb.createQuery(Long.class);
        Root<MovimentacaoEstoque> m = q.from(MovimentacaoEstoque.class);
        q.select(cb.count(m)).where(filtros(cb, m, f, r).toArray(new Predicate[0]));
        return em.createQuery(q).getSingleResult();
    }
}
