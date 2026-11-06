package br.ucsal.monitoria.agenda.service;

import br.ucsal.monitoria.agenda.dto.AtividadeDto;
import br.ucsal.monitoria.agenda.dto.NotasDto;
import br.ucsal.monitoria.agenda.entity.Atividade;
import br.ucsal.monitoria.agenda.entity.DisciplinaEstudante;
import br.ucsal.monitoria.agenda.entity.TipoAtividade;
import br.ucsal.monitoria.agenda.regras.CalculadoraNotas;
import br.ucsal.monitoria.agenda.repository.AtividadeRepository;
import br.ucsal.monitoria.agenda.repository.DisciplinaEstudanteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * RF17: notas e resultado por disciplina. Contam como avaliacao as provas, avaliacoes e trabalhos,
 * e tambem qualquer atividade que tenha nota lancada.
 */
@Service
@RequiredArgsConstructor
public class NotasService {

    private final AtividadeRepository atividadeRepository;
    private final DisciplinaEstudanteRepository disciplinaRepository;
    private final DisciplinaEstudanteService disciplinaService;
    private final AgendaContexto contexto;

    @Transactional(readOnly = true)
    public NotasDto.Desempenho desempenho(Long disciplinaId) {
        DisciplinaEstudante d = disciplinaService.buscarEntidade(disciplinaId);
        return desempenho(d, atividadeRepository.findByDisciplinaIdOrderByDataEntregaAsc(d.getId()), contexto.hoje());
    }

    @Transactional(readOnly = true)
    public List<NotasDto.Desempenho> desempenhos() {
        Long usuarioId = contexto.usuarioId();
        Map<Long, List<Atividade>> porDisciplina = atividadeRepository.buscar(usuarioId, null, null, null, null).stream()
                .collect(Collectors.groupingBy(a -> a.getDisciplina().getId()));
        LocalDate hoje = contexto.hoje();
        return disciplinaRepository.findByUsuarioIdOrderByNomeAsc(usuarioId).stream()
                .map(d -> desempenho(d, porDisciplina.getOrDefault(d.getId(), List.of()), hoje))
                .toList();
    }

    static boolean ehAvaliacao(Atividade a) {
        return a.getTipo() != TipoAtividade.ATIVIDADE || a.getNota() != null;
    }

    private static NotasDto.Desempenho desempenho(DisciplinaEstudante d, List<Atividade> atividades, LocalDate hoje) {
        List<Atividade> avaliacoes = atividades.stream().filter(NotasService::ehAvaliacao).toList();
        var resultado = CalculadoraNotas.calcular(d.getNotaMaxima(), d.getMediaAprovacao(),
                avaliacoes.stream().map(a -> new CalculadoraNotas.Item(a.getPeso(), a.getNota())).toList());
        return new NotasDto.Desempenho(d.getId(), d.getNome(), resultado,
                avaliacoes.stream().map(a -> AtividadeDto.Response.from(a, hoje)).toList());
    }
}
