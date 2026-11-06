package br.ucsal.monitoria.agenda.service;

import br.ucsal.monitoria.agenda.dto.CalendarioDto;
import br.ucsal.monitoria.agenda.dto.FrequenciaDto;
import br.ucsal.monitoria.agenda.entity.DisciplinaEstudante;
import br.ucsal.monitoria.agenda.entity.HorarioAula;
import br.ucsal.monitoria.agenda.entity.RegistroPresenca;
import br.ucsal.monitoria.agenda.regras.Aula;
import br.ucsal.monitoria.agenda.regras.CalculadoraFrequencia;
import br.ucsal.monitoria.agenda.regras.Cronograma;
import br.ucsal.monitoria.agenda.repository.DisciplinaEstudanteRepository;
import br.ucsal.monitoria.agenda.repository.RegistroPresencaRepository;
import br.ucsal.monitoria.exception.NaoEncontradoException;
import br.ucsal.monitoria.exception.RegraNegocioException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** RF09, RF10, RF11, RF12. */
@Service
@RequiredArgsConstructor
public class FrequenciaService {

    private final DisciplinaEstudanteService disciplinaService;
    private final DisciplinaEstudanteRepository disciplinaRepository;
    private final RegistroPresencaRepository presencaRepository;
    private final CronogramaService cronogramaService;
    private final AgendaContexto contexto;

    @Transactional(readOnly = true)
    public FrequenciaDto.Resumo resumo(Long disciplinaId) {
        DisciplinaEstudante d = disciplinaService.buscarEntidade(disciplinaId);
        return resumo(d, cronogramaService.definicao(d), presencaRepository.findByDisciplinaId(d.getId()));
    }

    @Transactional(readOnly = true)
    public List<FrequenciaDto.Resumo> resumos() {
        List<DisciplinaEstudante> disciplinas = disciplinaRepository.findByUsuarioIdOrderByNomeAsc(contexto.usuarioId());
        Map<Long, Cronograma.Definicao> definicoes = cronogramaService.definicoes(disciplinas);
        Map<Long, List<RegistroPresenca>> registros = disciplinas.isEmpty() ? Map.of()
                : presencaRepository.findByDisciplinaIdIn(disciplinas.stream().map(DisciplinaEstudante::getId).toList())
                .stream().collect(Collectors.groupingBy(r -> r.getDisciplina().getId()));
        return disciplinas.stream()
                .map(d -> resumo(d, definicoes.get(d.getId()), registros.getOrDefault(d.getId(), List.of())))
                .toList();
    }

    FrequenciaDto.Resumo resumo(DisciplinaEstudante d, Cronograma.Definicao def, List<RegistroPresenca> registros) {
        Map<Aula.ChaveAula, Boolean> mapa = registros.stream().collect(Collectors.toMap(
                r -> new Aula.ChaveAula(r.getData(), r.getHoraInicio()), RegistroPresenca::isPresente, (a, b) -> b));
        var resumo = CalculadoraFrequencia.calcular(parametros(d), Cronograma.gerarCompleto(def), mapa, contexto.hoje());
        return new FrequenciaDto.Resumo(d.getId(), d.getNome(), resumo);
    }

    static CalculadoraFrequencia.Parametros parametros(DisciplinaEstudante d) {
        long media = Math.round(d.getHorarios().stream().mapToLong(HorarioAula::duracaoMinutos).average().orElse(0));
        return new CalculadoraFrequencia.Parametros(d.getCargaHoraria(), d.getFrequenciaMinima(),
                d.getContagemFrequencia(), d.getDuracaoHoraAula(), media);
    }

    /** Aulas da disciplina no intervalo, com o registro de presenca de cada uma. */
    @Transactional(readOnly = true)
    public List<CalendarioDto.AulaResponse> aulas(Long disciplinaId, LocalDate inicio, LocalDate fim) {
        DisciplinaEstudante d = disciplinaService.buscarEntidade(disciplinaId);
        Cronograma.Definicao def = cronogramaService.definicao(d);
        LocalDate de = inicio != null ? inicio : d.getDataInicio();
        LocalDate ate = fim != null ? fim : contexto.hoje();
        if (ate.isBefore(de)) {
            throw new RegraNegocioException("O fim do intervalo deve ser igual ou posterior ao inicio");
        }
        Map<Aula.ChaveAula, RegistroPresenca> registros = presencaRepository.findByDisciplinaId(d.getId()).stream()
                .collect(Collectors.toMap(r -> new Aula.ChaveAula(r.getData(), r.getHoraInicio()), Function.identity(),
                        (a, b) -> b));
        return Cronograma.gerar(def, de, ate).stream().map(a -> paraResposta(d, a, registros)).toList();
    }

    static CalendarioDto.AulaResponse paraResposta(DisciplinaEstudante d, Aula a,
                                                   Map<Aula.ChaveAula, RegistroPresenca> registros) {
        RegistroPresenca r = a.contaParaFrequencia() ? registros.get(a.chave()) : null;
        return new CalendarioDto.AulaResponse(d.getId(), d.getNome(), a.data(), a.horaInicio(), a.horaFim(),
                a.situacao(), a.observacao(), r == null ? null : r.isPresente(), r == null ? null : r.getId());
    }

    /** RF09: registra (ou corrige) presenca/falta em uma aula ja realizada. */
    @Transactional
    public FrequenciaDto.PresencaResponse registrar(Long disciplinaId, FrequenciaDto.PresencaRequest req) {
        DisciplinaEstudante d = disciplinaService.buscarEntidade(disciplinaId);
        if (req.data().isAfter(contexto.hoje())) {
            throw new RegraNegocioException("Nao e possivel registrar presenca em uma aula que ainda nao aconteceu");
        }
        Aula aula = localizarAula(cronogramaService.definicao(d), req.data(), req.horaInicio());
        RegistroPresenca r = presencaRepository.findByDisciplinaIdAndDataAndHoraInicio(d.getId(), aula.data(),
                aula.horaInicio()).orElseGet(() -> {
                    RegistroPresenca novo = new RegistroPresenca();
                    novo.setDisciplina(d);
                    novo.setData(aula.data());
                    novo.setHoraInicio(aula.horaInicio());
                    return novo;
                });
        r.setPresente(req.presente());
        r.setDataRegistro(java.time.LocalDateTime.now());
        return FrequenciaDto.PresencaResponse.from(presencaRepository.save(r));
    }

    /** Encontra a aula que conta para a frequencia na data (e horario, se houver mais de uma no dia). */
    static Aula localizarAula(Cronograma.Definicao def, LocalDate data, java.time.LocalTime horaInicio) {
        List<Aula> doDia = Cronograma.gerar(def, data, data);
        List<Aula> validas = doDia.stream().filter(Aula::contaParaFrequencia)
                .filter(a -> horaInicio == null || a.horaInicio().equals(horaInicio)).toList();
        if (validas.size() == 1) {
            return validas.get(0);
        }
        if (validas.size() > 1) {
            throw new RegraNegocioException("Ha mais de uma aula nesta data. Informe a horaInicio: "
                    + validas.stream().map(a -> a.horaInicio().toString()).collect(Collectors.joining(", ")));
        }
        var naoContam = doDia.stream()
                .filter(a -> horaInicio == null || a.horaInicio().equals(horaInicio))
                .filter(a -> !a.contaParaFrequencia()).findFirst();
        if (naoContam.isPresent()) {
            String motivo = naoContam.get().situacao() == Aula.SituacaoAula.CANCELADA ? "foi cancelada" : "cai em dia sem aula";
            throw new RegraNegocioException("A aula desta data " + motivo + " e nao conta para a frequencia");
        }
        throw new RegraNegocioException("Nao ha aula desta disciplina em " + data
                + (horaInicio != null ? " as " + horaInicio : ""));
    }

    @Transactional
    public void excluir(Long registroId) {
        RegistroPresenca r = presencaRepository.findByIdAndDisciplinaUsuarioId(registroId, contexto.usuarioId())
                .orElseThrow(() -> new NaoEncontradoException("Registro de presenca", registroId));
        presencaRepository.delete(r);
    }
}
