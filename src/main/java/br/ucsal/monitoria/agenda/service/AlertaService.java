package br.ucsal.monitoria.agenda.service;

import br.ucsal.monitoria.agenda.dto.AlertaDto;
import br.ucsal.monitoria.agenda.dto.FrequenciaDto;
import br.ucsal.monitoria.agenda.entity.Atividade;
import br.ucsal.monitoria.agenda.entity.DisciplinaEstudante;
import br.ucsal.monitoria.agenda.entity.StatusAtividade;
import br.ucsal.monitoria.agenda.regras.RegrasAlerta;
import br.ucsal.monitoria.agenda.repository.AtividadeRepository;
import br.ucsal.monitoria.agenda.repository.DisciplinaEstudanteRepository;
import br.ucsal.monitoria.exception.RegraNegocioException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * RF18 / RN08: alertas calculados na hora a partir dos registros atuais, entao sempre refletem a ultima
 * alteracao de frequencia ou de prazo.
 */
@Service
@RequiredArgsConstructor
public class AlertaService {

    public static final int DIAS_ANTECEDENCIA_PADRAO = 3;

    private final AtividadeRepository atividadeRepository;
    private final DisciplinaEstudanteRepository disciplinaRepository;
    private final FrequenciaService frequenciaService;
    private final AgendaContexto contexto;

    @Transactional(readOnly = true)
    public List<AlertaDto> alertas(Integer diasAntecedencia) {
        int dias = diasAntecedencia != null ? diasAntecedencia : DIAS_ANTECEDENCIA_PADRAO;
        if (dias < 0 || dias > 60) {
            throw new RegraNegocioException("diasAntecedencia deve estar entre 0 e 60");
        }
        LocalDate hoje = contexto.hoje();
        List<AlertaDto> alertas = new ArrayList<>();

        for (Atividade a : atividadeRepository.buscar(contexto.usuarioId(), null, StatusAtividade.PENDENTE, null,
                hoje.plusDays(dias))) {
            RegrasAlerta.deAtividade(a.getTitulo(), a.getDataEntrega(), a.getStatus(), hoje, dias)
                    .ifPresent(c -> alertas.add(new AlertaDto(c.tipo(), c.nivel(), c.mensagem(),
                            a.getDisciplina().getId(), a.getDisciplina().getNome(), a.getId(), a.getDataEntrega())));
        }

        // Frequencia: somente disciplinas que ainda estao em andamento
        Map<Long, DisciplinaEstudante> disciplinas = disciplinaRepository.findByUsuarioIdOrderByNomeAsc(contexto.usuarioId())
                .stream().collect(Collectors.toMap(DisciplinaEstudante::getId, Function.identity()));
        for (FrequenciaDto.Resumo r : frequenciaService.resumos()) {
            DisciplinaEstudante d = disciplinas.get(r.disciplinaId());
            if (d == null || d.getDataFim().isBefore(hoje)) {
                continue;
            }
            RegrasAlerta.deFrequencia(r.disciplina(), r.frequencia())
                    .ifPresent(c -> alertas.add(new AlertaDto(c.tipo(), c.nivel(), c.mensagem(), r.disciplinaId(),
                            r.disciplina(), null, null)));
        }

        alertas.sort(Comparator.comparing((AlertaDto a) -> a.nivel().ordinal()).reversed()
                .thenComparing(AlertaDto::data, Comparator.nullsLast(Comparator.naturalOrder())));
        return alertas;
    }
}
