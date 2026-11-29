package monitoria;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping({"/monitorias", "/api/monitorias"})
@RequiredArgsConstructor
@Transactional
public class MonitoriaController {

    /** Regra 8.1: cada encontro de monitoria tem no maximo 50 minutos. */
    private static final long DURACAO_MAXIMA_MINUTOS = 50;

    private final MonitoriaRepository repo;
    private final HistoricoRepository historico;

    public record Request(
            @NotNull @Positive Long docenteId,
            @NotNull @Positive Long discenteId,
            @NotNull @Positive Long disciplinaId,
            @NotEmpty Set<DayOfWeek> diasSemana,
            @NotNull LocalTime horaInicio,
            @NotNull LocalTime horaFim,
            @NotNull LocalDate dataInicio,
            @NotNull LocalDate dataFim) {}

    public record Motivo(@NotBlank String motivo) {}

    /** Filtros opcionais: ?disciplinaId= (usado pelo ms-disciplina na regra de exclusao), ?discenteId= e ?docenteId= */
    @GetMapping
    public List<Monitoria> listar(@RequestParam(required = false) Long disciplinaId,
                                  @RequestParam(required = false) Long discenteId,
                                  @RequestParam(required = false) Long docenteId) {
        return repo.findAll().stream()
                .filter(m -> disciplinaId == null || disciplinaId.equals(m.getDisciplinaId()))
                .filter(m -> discenteId == null || discenteId.equals(m.getDiscenteId()))
                .filter(m -> docenteId == null || docenteId.equals(m.getDocenteId()))
                .toList();
    }

    @GetMapping("/{id}")
    public Monitoria buscar(@PathVariable Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Monitoria nao encontrada"));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Monitoria criar(@Valid @RequestBody Request r) {
        return preencher(new Monitoria(), r);
    }

    @PutMapping("/{id}")
    public Monitoria atualizar(@PathVariable Long id, @Valid @RequestBody Request r) {
        Monitoria m = buscar(id);
        if (m.getStatus() != Status.ATIVO) {
            throw erro("Monitoria cancelada nao pode ser editada. Reative-a antes.");
        }
        return preencher(m, r);
    }

    private Monitoria preencher(Monitoria m, Request r) {
        long minutos = Duration.between(r.horaInicio(), r.horaFim()).toMinutes();
        if (minutos <= 0) {
            throw erro("A hora final deve ser maior que a hora inicial");
        }
        if (minutos > DURACAO_MAXIMA_MINUTOS) {
            throw erro("A monitoria pode ter no maximo " + DURACAO_MAXIMA_MINUTOS
                    + " minutos por dia (informado: " + minutos + " minutos)");
        }

        if (!r.dataFim().isAfter(r.dataInicio())) {
            throw erro("A data de encerramento deve ser posterior a data inicial");
        }
        String semestre = semestre(r.dataInicio());
        if (!semestre.equals(semestre(r.dataFim()))) {
            throw erro("A monitoria deve iniciar e encerrar no mesmo semestre (" + semestre + ")");
        }

        validarDiscenteUnico(r.discenteId(), semestre, m.getId());

        m.setDocenteId(r.docenteId());
        m.setDiscenteId(r.discenteId());
        m.setDisciplinaId(r.disciplinaId());
        m.setDiasSemana(new HashSet<>(r.diasSemana()));
        m.setHoraInicio(r.horaInicio());
        m.setHoraFim(r.horaFim());
        m.setDataInicio(r.dataInicio());
        m.setDataFim(r.dataFim());
        m.setSemestre(semestre);
        return repo.save(m);
    }

    /** Janeiro a junho = AAAA.1; julho a dezembro = AAAA.2 */
    private String semestre(LocalDate d) {
        return d.getYear() + "." + (d.getMonthValue() <= 6 ? 1 : 2);
    }

    private void validarDiscenteUnico(Long discenteId, String semestre, Long monitoriaId) {
        Long idIgnorado = monitoriaId == null ? -1L : monitoriaId;
        if (repo.existsByDiscenteIdAndSemestreAndStatusAndIdNot(discenteId, semestre, Status.ATIVO, idIgnorado)) {
            throw erro("O discente ja possui uma monitoria ativa no semestre " + semestre);
        }
    }

    @PatchMapping("/{id}/ativar")
    public Monitoria ativar(@PathVariable Long id, @Valid @RequestBody Motivo r) {
        return alterarStatus(id, Status.ATIVO, r);
    }

    @PatchMapping("/{id}/inativar")
    public Monitoria inativar(@PathVariable Long id, @Valid @RequestBody Motivo r) {
        return alterarStatus(id, Status.INATIVO, r);
    }

    private Monitoria alterarStatus(Long id, Status novo, Motivo r) {
        Monitoria m = buscar(id);
        if (m.getStatus() == novo) {
            throw erro("A monitoria ja esta " + novo);
        }
        if (novo == Status.ATIVO) {
            validarDiscenteUnico(m.getDiscenteId(), m.getSemestre(), id);
        }
        historico.save(new HistoricoStatus(id, m.getStatus(), novo, r.motivo()));
        m.setStatus(novo);
        return repo.save(m);
    }

    @GetMapping("/{id}/historico")
    public List<HistoricoStatus> historico(@PathVariable Long id) {
        buscar(id);
        return historico.findByEntidadeIdOrderByDataHoraDesc(id);
    }

    /** Regra de negocio violada: 422 (mesmo codigo do monolito). */
    private ResponseStatusException erro(String mensagem) {
        return new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, mensagem);
    }
}
