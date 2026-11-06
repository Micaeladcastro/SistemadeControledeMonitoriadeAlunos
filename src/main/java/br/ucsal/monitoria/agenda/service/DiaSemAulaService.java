package br.ucsal.monitoria.agenda.service;

import br.ucsal.monitoria.agenda.dto.CalendarioDto;
import br.ucsal.monitoria.agenda.entity.DiaSemAula;
import br.ucsal.monitoria.agenda.repository.DiaSemAulaRepository;
import br.ucsal.monitoria.exception.NaoEncontradoException;
import br.ucsal.monitoria.exception.RegraNegocioException;
import br.ucsal.monitoria.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/** RF06: feriados, recessos e dias sem aula. Aulas nesses dias deixam de contar para a frequencia (RN02). */
@Service
@RequiredArgsConstructor
public class DiaSemAulaService {

    private final DiaSemAulaRepository repository;
    private final UsuarioRepository usuarioRepository;
    private final AgendaContexto contexto;

    @Transactional(readOnly = true)
    public List<CalendarioDto.DiaSemAulaResponse> listar(LocalDate inicio, LocalDate fim) {
        List<DiaSemAula> lista = inicio == null && fim == null
                ? repository.findByUsuarioIdOrderByDataInicioAsc(contexto.usuarioId())
                : repository.buscarNoIntervalo(contexto.usuarioId(), inicio != null ? inicio : LocalDate.of(1900, 1, 1),
                fim != null ? fim : LocalDate.of(2999, 12, 31));
        return lista.stream().map(CalendarioDto.DiaSemAulaResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public CalendarioDto.DiaSemAulaResponse buscar(Long id) {
        return CalendarioDto.DiaSemAulaResponse.from(buscarEntidade(id));
    }

    private DiaSemAula buscarEntidade(Long id) {
        return repository.findByIdAndUsuarioId(id, contexto.usuarioId())
                .orElseThrow(() -> new NaoEncontradoException("Dia sem aula", id));
    }

    @Transactional
    public CalendarioDto.DiaSemAulaResponse criar(CalendarioDto.DiaSemAulaRequest req) {
        DiaSemAula d = new DiaSemAula();
        d.setUsuario(usuarioRepository.getReferenceById(contexto.usuarioId()));
        preencher(d, req);
        return CalendarioDto.DiaSemAulaResponse.from(repository.save(d));
    }

    @Transactional
    public CalendarioDto.DiaSemAulaResponse atualizar(Long id, CalendarioDto.DiaSemAulaRequest req) {
        DiaSemAula d = buscarEntidade(id);
        preencher(d, req);
        return CalendarioDto.DiaSemAulaResponse.from(d);
    }

    @Transactional
    public void excluir(Long id) {
        repository.delete(buscarEntidade(id));
    }

    private static void preencher(DiaSemAula d, CalendarioDto.DiaSemAulaRequest req) {
        LocalDate fim = req.dataFim() != null ? req.dataFim() : req.dataInicio();
        if (fim.isBefore(req.dataInicio())) {
            throw new RegraNegocioException("A data final deve ser igual ou posterior a data inicial");
        }
        if (ChronoUnit.DAYS.between(req.dataInicio(), fim) > 366) {
            throw new RegraNegocioException("O periodo sem aula nao pode passar de um ano");
        }
        d.setTipo(req.tipo());
        d.setDescricao(req.descricao().trim());
        d.setDataInicio(req.dataInicio());
        d.setDataFim(fim);
    }
}
