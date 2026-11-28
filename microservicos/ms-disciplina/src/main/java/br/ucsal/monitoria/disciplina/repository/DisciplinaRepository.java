package br.ucsal.monitoria.disciplina.repository;

import br.ucsal.monitoria.disciplina.model.Disciplina;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DisciplinaRepository extends JpaRepository<Disciplina, Long> {

    List<Disciplina> findAllByOrderByDescricaoAsc();

    List<Disciplina> findByDocenteLoginOrderByDescricaoAsc(String docenteLogin);

    boolean existsByCursoIdAndSiglaIgnoreCase(Long cursoId, String sigla);

    boolean existsByCursoIdAndSiglaIgnoreCaseAndIdNot(Long cursoId, String sigla, Long id);
}
