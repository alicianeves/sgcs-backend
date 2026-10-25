package br.com.centrosocial.sgcs.Service;

import br.com.centrosocial.sgcs.DTO.CestaBasica.CestaRequest;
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
import br.com.centrosocial.sgcs.Models.CestaBasica.TamanhoCesta;
import br.com.centrosocial.sgcs.Repository.CestaRepository;
import br.com.centrosocial.sgcs.Repository.ProdutoRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Map;
import java.util.List;
import java.util.Locale;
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
    public List<CestaResumoResponse> listar(String busca, ModalidadeCesta modalidade,
                                             TamanhoCesta tamanho, Boolean status) {
        return cestaRepository.buscar(normalizarOpcional(busca), modalidade, tamanho, status).stream()
                .map(this::toResumo)
                .toList();
    }

    @Transactional(readOnly = true)
    public CestaResponse buscarPorId(Long id) {
        return toResponse(buscar(id));
    }

    @Transactional
    public CestaResponse cadastrar(CestaRequest request) {
        DadosCesta dados = validarENormalizar(request);
        validarIdentificacaoUnica(dados.chaveIdentificacao(), null);

        Cesta cesta = new Cesta();
        aplicar(cesta, dados);
        cesta.setStatus(true);
        cesta.setDataCriacao(LocalDateTime.now());
        cesta.setDataInativacao(null);
        cesta.substituirItens(criarItens(request.itens(), Set.of()));
        return salvar(cesta);
    }

    @Transactional
    public CestaResponse atualizar(Long id, CestaRequest request) {
        Cesta cesta = buscar(id);
        DadosCesta dados = validarENormalizar(request);
        validarIdentificacaoUnica(dados.chaveIdentificacao(), id);
        Set<Long> produtosJaVinculados = cesta.getItens().stream()
                .map(item -> item.getProduto().getId())
                .collect(java.util.stream.Collectors.toSet());
        aplicar(cesta, dados);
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
        cesta.setStatus(true);
        cesta.setDataInativacao(null);
        cestaRepository.save(cesta);
    }

    private DadosCesta validarENormalizar(CestaRequest request) {
        if (request.modalidade() == ModalidadeCesta.MENSAL && request.tamanho() == null) {
            throw new IllegalArgumentException("O tamanho é obrigatório para uma cesta mensal.");
        }
        if (request.modalidade() == ModalidadeCesta.EMERGENCIAL && request.tamanho() != null) {
            throw new IllegalArgumentException("Uma cesta emergencial não deve possuir tamanho.");
        }
        validarProdutosDuplicados(request.itens());
        String identificacao = normalizarTexto(request.identificacao());
        return new DadosCesta(identificacao, identificacao.toLowerCase(Locale.ROOT), request.modalidade(),
                request.tamanho(), normalizarOpcional(request.descricao()), normalizarOpcional(request.observacoes()));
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
            Produto produto = produtoRepository.findById(request.produtoId())
                    .orElseThrow(() -> new ResourceNotFoundException("Produto não encontrado."));
            if (!produto.isStatus() && !produtosJaVinculados.contains(produto.getId())) {
                throw new BusinessException("Um produto inativo não pode ser incluído na composição.");
            }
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
            Produto produto = produtoRepository.findById(request.produtoId())
                    .orElseThrow(() -> new ResourceNotFoundException("Produto não encontrado."));
            if (!produto.isStatus() && !produtosJaVinculados.contains(produto.getId())) {
                throw new BusinessException("Um produto inativo não pode ser incluído na composição.");
            }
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

    private void validarIdentificacaoUnica(String chave, Long idAtual) {
        cestaRepository.findByChaveIdentificacao(chave)
                .filter(cesta -> !cesta.getId().equals(idAtual))
                .ifPresent(cesta -> { throw new ConflictException("Já existe uma cesta com esta identificação."); });
    }

    private CestaResponse salvar(Cesta cesta) {
        try {
            return toResponse(cestaRepository.saveAndFlush(cesta));
        } catch (DataIntegrityViolationException exception) {
            if (cestaRepository.findByChaveIdentificacao(cesta.getChaveIdentificacao()).isPresent()) {
                throw new ConflictException("Já existe uma cesta com esta identificação.");
            }
            throw exception;
        }
    }

    private void aplicar(Cesta cesta, DadosCesta dados) {
        cesta.setIdentificacao(dados.identificacao());
        cesta.setChaveIdentificacao(dados.chaveIdentificacao());
        cesta.setModalidade(dados.modalidade());
        cesta.setTamanho(dados.tamanho());
        cesta.setDescricao(dados.descricao());
        cesta.setObservacoes(dados.observacoes());
    }

    private Cesta buscar(Long id) {
        return cestaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cesta não encontrada."));
    }

    private CestaResumoResponse toResumo(Cesta cesta) {
        return new CestaResumoResponse(cesta.getId(), cesta.getIdentificacao(), cesta.getModalidade(),
                cesta.getTamanho(), total(cesta), cesta.isStatus(), cesta.getDataCriacao(), cesta.getDataInativacao());
    }

    private CestaResponse toResponse(Cesta cesta) {
        List<ItemCestaResponse> itens = cesta.getItens().stream().map(item -> {
            Produto produto = item.getProduto();
            return new ItemCestaResponse(item.getId(), produto.getId(), produto.getNome(), produto.getCategoria(),
                    produto.getTipoEmbalagem(), produto.getEmbalagemOutra(), produto.getQuantidade(),
                    produto.getUnidadeMedida(), produto.isStatus(), item.getQuantidadePrevista(),
                    item.isCondicionadoDisponibilidade());
        }).toList();
        return new CestaResponse(cesta.getId(), cesta.getIdentificacao(), cesta.getModalidade(), cesta.getTamanho(),
                cesta.getDescricao(), cesta.getObservacoes(), total(cesta), cesta.isStatus(), cesta.getDataCriacao(),
                cesta.getDataInativacao(), itens);
    }

    private int total(Cesta cesta) {
        return cesta.getItens().stream().mapToInt(ItemCesta::getQuantidadePrevista).sum();
    }

    private String normalizarTexto(String valor) {
        return valor.trim().replaceAll("\\s+", " ");
    }

    private String normalizarOpcional(String valor) {
        return valor == null || valor.isBlank() ? null : normalizarTexto(valor);
    }

    private record DadosCesta(String identificacao, String chaveIdentificacao, ModalidadeCesta modalidade,
                              TamanhoCesta tamanho, String descricao, String observacoes) { }
}

