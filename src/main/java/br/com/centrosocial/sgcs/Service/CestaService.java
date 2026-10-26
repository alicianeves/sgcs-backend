package br.com.centrosocial.sgcs.Service;

import br.com.centrosocial.sgcs.DTO.CestaBasica.CestaAtualizacaoRequest;
import br.com.centrosocial.sgcs.DTO.CestaBasica.CestaCadastroRequest;
import br.com.centrosocial.sgcs.DTO.CestaBasica.CestaResponse;
import br.com.centrosocial.sgcs.DTO.CestaBasica.CestaResumoResponse;
import br.com.centrosocial.sgcs.DTO.CestaBasica.ItemCestaRequest;
import br.com.centrosocial.sgcs.DTO.CestaBasica.ItemCestaResponse;
import br.com.centrosocial.sgcs.Exception.BusinessException;
import br.com.centrosocial.sgcs.Exception.ConflictException;
import br.com.centrosocial.sgcs.Exception.ResourceNotFoundException;
import br.com.centrosocial.sgcs.Models.CestaBasica.Cesta;
import br.com.centrosocial.sgcs.Models.CestaBasica.ItemCesta;
import br.com.centrosocial.sgcs.Models.CestaBasica.ModalidadeCesta;
import br.com.centrosocial.sgcs.Models.CestaBasica.Produto;
import br.com.centrosocial.sgcs.Models.CestaBasica.SubtipoCesta;
import br.com.centrosocial.sgcs.Models.CestaBasica.TamanhoCesta;
import br.com.centrosocial.sgcs.Repository.CestaRepository;
import br.com.centrosocial.sgcs.Repository.ProdutoRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class CestaService {
    private final CestaRepository cestaRepository;
    private final ProdutoRepository produtoRepository;

    public CestaService(CestaRepository cestaRepository, ProdutoRepository produtoRepository) {
        this.cestaRepository = cestaRepository;
        this.produtoRepository = produtoRepository;
    }

    @Transactional(readOnly = true)
    public List<CestaResumoResponse> listar(String busca, ModalidadeCesta modalidade, TamanhoCesta tamanho,
                                             SubtipoCesta subtipo, Boolean status) {
        return cestaRepository.buscar(normalizarOpcional(busca), modalidade, tamanho, subtipo, status).stream()
                .map(this::toResumo)
                .toList();
    }

    @Transactional(readOnly = true)
    public CestaResponse buscarPorId(Long id) {
        return toResponse(buscar(id));
    }

    @Transactional
    public CestaResponse cadastrar(CestaCadastroRequest request) {
        ClassificacaoCesta classificacao = validarClassificacao(
                request.modalidade(), request.tamanho(), request.subtipo());
        validarClassificacaoAtivaUnica(classificacao.chave(), null);
        validarProdutosDuplicados(request.itens());

        Cesta cesta = new Cesta();
        cesta.setIdentificacao(classificacao.identificacao());
        cesta.setIdentificacaoAnterior(null);
        cesta.setChaveClassificacao(classificacao.chave());
        cesta.setModalidade(request.modalidade());
        cesta.setTamanho(request.tamanho());
        cesta.setSubtipo(request.subtipo());
        cesta.setDescricao(normalizarOpcional(request.descricao()));
        cesta.setObservacoes(normalizarOpcional(request.observacoes()));
        cesta.setStatus(true);
        cesta.setDataCriacao(LocalDateTime.now());
        cesta.setDataInativacao(null);
        cesta.substituirItens(criarItens(request.itens(), Set.of()));
        return salvar(cesta);
    }

    @Transactional
    public CestaResponse atualizar(Long id, CestaAtualizacaoRequest request) {
        Cesta cesta = buscar(id);
        validarProdutosDuplicados(request.itens());
        Set<Long> produtosJaVinculados = cesta.getItens().stream()
                .map(item -> item.getProduto().getId())
                .collect(Collectors.toSet());
        cesta.setDescricao(normalizarOpcional(request.descricao()));
        cesta.setObservacoes(normalizarOpcional(request.observacoes()));
        atualizarItens(cesta, request.itens(), produtosJaVinculados);
        return salvar(cesta);
    }

    @Transactional
    public void inativar(Long id) {
        Cesta cesta = buscar(id);
        if (!cesta.isStatus()) return;
        cesta.setStatus(false);
        cesta.setDataInativacao(LocalDateTime.now());
        cestaRepository.save(cesta);
    }

    @Transactional
    public void reativar(Long id) {
        Cesta cesta = buscar(id);
        if (cesta.isStatus()) return;
        if (cesta.getItens().isEmpty()) {
            throw new BusinessException("Adicione ao menos um produto antes de reativar a cesta.");
        }
        if (cesta.getItens().stream().anyMatch(item -> !item.getProduto().isStatus())) {
            throw new BusinessException("A composição possui produto inativo. Atualize-a antes de reativar a cesta.");
        }
        validarClassificacaoAtivaUnica(cesta.getChaveClassificacao(), cesta.getId());
        cesta.setStatus(true);
        cesta.setDataInativacao(null);
        salvar(cesta);
    }

    private ClassificacaoCesta validarClassificacao(ModalidadeCesta modalidade, TamanhoCesta tamanho,
                                                     SubtipoCesta subtipo) {
        if (modalidade == ModalidadeCesta.MENSAL) {
            if (tamanho == null) {
                throw new IllegalArgumentException("O tamanho é obrigatório para uma cesta mensal.");
            }
            if (subtipo != null) {
                throw new IllegalArgumentException("Uma cesta mensal não deve possuir subtipo.");
            }
            return new ClassificacaoCesta("Cesta " + tamanho.name(), "MENSAL:" + tamanho.name());
        }
        if (modalidade == ModalidadeCesta.EMERGENCIAL) {
            if (tamanho != null) {
                throw new IllegalArgumentException("Uma cesta emergencial não deve possuir tamanho.");
            }
            if (subtipo == null) {
                throw new IllegalArgumentException("O subtipo é obrigatório para uma cesta emergencial.");
            }
            String identificacao = subtipo == SubtipoCesta.DUAS_PESSOAS
                    ? "Cesta Emergencial 2 Pessoas" : "Cesta Emergencial";
            return new ClassificacaoCesta(identificacao, "EMERGENCIAL:" + subtipo.name());
        }
        throw new IllegalArgumentException("A modalidade é obrigatória.");
    }

    private void validarProdutosDuplicados(List<ItemCestaRequest> itens) {
        Set<Long> ids = new HashSet<>();
        for (ItemCestaRequest item : itens) {
            if (!ids.add(item.produtoId())) {
                throw new IllegalArgumentException("Um produto não pode aparecer mais de uma vez na composição.");
            }
        }
    }

    private List<ItemCesta> criarItens(List<ItemCestaRequest> requests, Set<Long> produtosJaVinculados) {
        return requests.stream().map(request -> {
            Produto produto = buscarProduto(request.produtoId());
            validarProdutoDisponivel(produto, produtosJaVinculados);
            ItemCesta item = new ItemCesta();
            item.setProduto(produto);
            item.setQuantidadePrevista(request.quantidadePrevista());
            item.setCondicionadoDisponibilidade(request.condicionadoDisponibilidade());
            return item;
        }).toList();
    }

    private void atualizarItens(Cesta cesta, List<ItemCestaRequest> requests, Set<Long> produtosJaVinculados) {
        Map<Long, ItemCesta> existentes = cesta.getItens().stream()
                .collect(Collectors.toMap(item -> item.getProduto().getId(), Function.identity()));
        Set<Long> solicitados = requests.stream().map(ItemCestaRequest::produtoId).collect(Collectors.toSet());
        cesta.getItens().removeIf(item -> !solicitados.contains(item.getProduto().getId()));

        for (ItemCestaRequest request : requests) {
            Produto produto = buscarProduto(request.produtoId());
            validarProdutoDisponivel(produto, produtosJaVinculados);
            ItemCesta item = existentes.get(produto.getId());
            if (item == null) {
                item = new ItemCesta();
                item.setCesta(cesta);
                item.setProduto(produto);
                cesta.getItens().add(item);
            }
            item.setQuantidadePrevista(request.quantidadePrevista());
            item.setCondicionadoDisponibilidade(request.condicionadoDisponibilidade());
        }
    }

    private Produto buscarProduto(Long id) {
        return produtoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Produto não encontrado."));
    }

    private void validarProdutoDisponivel(Produto produto, Set<Long> produtosJaVinculados) {
        if (!produto.isStatus() && !produtosJaVinculados.contains(produto.getId())) {
            throw new BusinessException("Um produto inativo não pode ser incluído na composição.");
        }
    }

    private void validarClassificacaoAtivaUnica(String chave, Long idAtual) {
        cestaRepository.findByChaveClassificacaoAndStatusTrue(chave)
                .filter(cesta -> !cesta.getId().equals(idAtual))
                .ifPresent(cesta -> {
                    throw new ConflictException("Já existe um modelo ativo para esta classificação.");
                });
    }

    private CestaResponse salvar(Cesta cesta) {
        try {
            return toResponse(cestaRepository.saveAndFlush(cesta));
        } catch (DataIntegrityViolationException exception) {
            if (cestaRepository.findByChaveClassificacaoAndStatusTrue(cesta.getChaveClassificacao())
                    .filter(encontrada -> !encontrada.getId().equals(cesta.getId())).isPresent()) {
                throw new ConflictException("Já existe um modelo ativo para esta classificação.");
            }
            throw exception;
        }
    }

    private Cesta buscar(Long id) {
        return cestaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cesta não encontrada."));
    }

    private CestaResumoResponse toResumo(Cesta cesta) {
        return new CestaResumoResponse(cesta.getId(), cesta.getIdentificacao(), cesta.getModalidade(),
                cesta.getTamanho(), cesta.getSubtipo(), total(cesta), cesta.isStatus(), cesta.getDataCriacao(),
                cesta.getDataInativacao());
    }

    private CestaResponse toResponse(Cesta cesta) {
        List<ItemCestaResponse> itens = cesta.getItens().stream().map(item -> {
            Produto produto = item.getProduto();
            return new ItemCestaResponse(item.getId(), produto.getId(), produto.getNome(), produto.getCategoria(),
                    produto.getTipoEmbalagem(), produto.getEmbalagemOutra(), produto.getQuantidade(),
                    produto.getUnidadeMedida(), produto.isStatus(), item.getQuantidadePrevista(),
                    item.isCondicionadoDisponibilidade());
        }).toList();
        String identificacaoAnterior = Objects.equals(cesta.getIdentificacao(), cesta.getIdentificacaoAnterior())
                ? null : cesta.getIdentificacaoAnterior();
        return new CestaResponse(cesta.getId(), cesta.getIdentificacao(), identificacaoAnterior,
                cesta.getModalidade(), cesta.getTamanho(), cesta.getSubtipo(), cesta.getDescricao(),
                cesta.getObservacoes(), total(cesta), cesta.isStatus(), cesta.getDataCriacao(),
                cesta.getDataInativacao(), itens);
    }

    private int total(Cesta cesta) {
        return cesta.getItens().stream().mapToInt(ItemCesta::getQuantidadePrevista).sum();
    }

    private String normalizarOpcional(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim().replaceAll("\\s+", " ");
    }

    private record ClassificacaoCesta(String identificacao, String chave) { }
}
